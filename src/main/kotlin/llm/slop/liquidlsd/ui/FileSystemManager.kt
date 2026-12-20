package llm.slop.liquidlsd.ui

import kotlinx.serialization.json.Json
import llm.slop.liquidlsd.models.DeckPresetDto
import llm.slop.liquidlsd.models.FXChainDto
import llm.slop.liquidlsd.models.FXPlaylistDto
import llm.slop.liquidlsd.models.FXPresetDto
import llm.slop.liquidlsd.models.TransitionPlaylistDto
import llm.slop.liquidlsd.models.TransitionPresetDto
import llm.slop.liquidlsd.presets.PlaylistParser
import mu.KotlinLogging
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/**
 * Manages file system operations for presets and playlists.
 * All operations are non-destructive by default and return success/failure status.
 */
object FileSystemManager {
    private val logger = KotlinLogging.logger {}
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }
    
    private const val PRESETS_ROOT = "library/presets"
    private const val PLAYLISTS_ROOT = "library/playlists"
    private const val FX_ROOT = "library/fx"
    private const val FX_CHAINS_ROOT = "library/fx_chains"
    private const val FX_PLAYLISTS_ROOT = "library/fx_playlists"
    private const val TRANSITIONS_ROOT = "library/transitions"
    private const val TRANSITION_PLAYLISTS_ROOT = "library/transition_playlists"
    private const val SETS_ROOT = "library/sets"
    private const val STYLES_ROOT = "library/styles"
    private const val GENERATOR_DEFAULTS_ROOT = "library/generator_defaults"
    private const val ISF_OVERRIDES_ROOT = "library/isf_overrides"
    private const val SCAN_CACHE_TTL_MS = 2_000L

    /** A scanned listing, the directory signature it was built from, and when it was stored. */
    private data class ScanCacheEntry(
        val signature: String,
        val cachedAtMs: Long,
        val items: List<AssetItem>
    )
    private val scanCache = ConcurrentHashMap<String, ScanCacheEntry>()
    private data class PresetMeta(
        val lastMod: Long,
        val tags: List<String>,
        val dependencies: llm.slop.liquidlsd.presets.PresetDependencies,
        val sourceId: String? = null
    )
    private val presetMetaCache = ConcurrentHashMap<String, PresetMeta>()
    private val executor = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "FileSystemScanner").apply { isDaemon = true }
    }
    private val pendingScanFutures = ConcurrentHashMap<String, ScheduledFuture<*>>()

    /**
     * Drops every cached listing; called after any successful mutation. The per-file meta cache stays: each entry is
     * checked against the file's modification time, and re-reading thousands of presets after every save would stall.
     */
    internal fun clearScanCache() {
        // Bumped before clearing, so a background scan that started earlier can't store its listing afterwards.
        scanGeneration.incrementAndGet()
        scanCache.clear()
    }

    /**
     * Drops only the playlist listings (Sources, FX, Transitions), after the app wrote a playlist: the presets listing, the
     * costly one to rebuild, is still right.
     */
    internal fun clearPlaylistScanCache() {
        scanCache.keys.removeIf { it.startsWith("ALL_PLAYLISTS_ROOT_") || it.startsWith("ALL_FX_PLAYLISTS_ROOT_") || it.startsWith("ALL_TRANSITION_PLAYLISTS_ROOT_") }
    }

    /** Counts [clearScanCache] calls; a background scan stores its result only if none happened while it ran. */
    private val scanGeneration = java.util.concurrent.atomic.AtomicLong()

    private fun storeIfCurrent(cacheKey: String, generation: Long, entry: ScanCacheEntry) {
        scanCache.compute(cacheKey) { _, current -> if (scanGeneration.get() == generation) entry else current }
    }

    internal fun getPresetMeta(file: File): Pair<List<String>, llm.slop.liquidlsd.presets.PresetDependencies> {
        if (!file.exists() || !file.isFile) return emptyList<String>() to llm.slop.liquidlsd.presets.PresetDependencies()
        val lastMod = file.lastModified()
        val path = file.canonicalPath
        val cached = presetMetaCache[path]
        if (cached != null && cached.lastMod == lastMod) {
            return cached.tags to cached.dependencies
        }
        val meta = try {
            val dto = json.decodeFromString<DeckPresetDto>(file.readText())
            val d = llm.slop.liquidlsd.presets.PresetDependencyAnalyzer.analyze(dto)
            PresetMeta(lastMod, dto.tags, d, dto.visualSourceType.takeUnless { dto.isEmpty })
        } catch (e: Exception) {
            PresetMeta(lastMod, emptyList(), llm.slop.liquidlsd.presets.PresetDependencies())
        }
        presetMetaCache[path] = meta
        return meta.tags to meta.dependencies
    }

    /** The source id a deck preset plays (cached with its tags), or null for an empty or unreadable preset. */
    internal fun getPresetSourceId(file: File): String? {
        getPresetMeta(file)
        return presetMetaCache[file.canonicalPath]?.sourceId
    }
    internal fun getPresetTags(file: File): List<String> = getPresetMeta(file).first
    internal fun getPresetDependencies(file: File): llm.slop.liquidlsd.presets.PresetDependencies = getPresetMeta(file).second

    internal fun getDirectorySignature(directory: File): String {
        if (!directory.exists() || !directory.isDirectory) return ""
        val childrenSig = directory.listFiles()
            ?.sortedBy { it.name }
            ?.joinToString("|") { child ->
                "${child.name}:${child.isDirectory}:${child.length()}:${child.lastModified()}"
            } ?: ""
        return "${directory.lastModified()}:$childrenSig"
    }

    internal fun getRecursiveDirectorySignature(directory: File): String {
        if (!directory.exists() || !directory.isDirectory) return ""
        val files = directory.walkTopDown().filter { it.isFile }.sortedBy { it.path }.toList()
        return files.joinToString("|") { "${it.name}:${it.length()}:${it.lastModified()}" }
    }

    private fun directorySignature(directory: File): String = getDirectorySignature(directory)

    private fun managedRootPaths(): List<Path> {
        return listOf(
            getPresetsRoot(), getPlaylistsRoot(),
            getFxPresetsRoot(), getFxChainsRoot(), getFxPlaylistsRoot(),
            getTransitionsRoot(), getTransitionPlaylistsRoot(),
            getSetsRoot(), getStylesRoot()
        ).map { it.canonicalFile.toPath() }
    }

    /** True when [file], with symlinks and `..` resolved, is a managed root or lies beneath one. */
    internal fun isManagedAssetPath(file: File): Boolean {
        val target = file.canonicalFile.toPath()
        return managedRootPaths().any { target.startsWith(it) }
    }

    private fun managedPathViolation(file: File): IllegalArgumentException? =
        if (isManagedAssetPath(file)) null
        else IllegalArgumentException("Path is outside the managed asset roots: ${file.path}")
    fun scanAllPresets(): List<AssetItem> {
        val root = getPresetsRoot()
        if (!root.exists() || !root.isDirectory) return emptyList()

        val cacheKey = "ALL_PRESETS_ROOT_${root.canonicalPath}"
        val cached = scanCache[cacheKey]
        // The Library asks for this every frame. Walking the folder to see whether anything changed costs about 30 ms
        // per frame at 10,000 presets, so a listing in hand is returned as is and re-checked in the background every
        // few seconds. Changes the app makes clear the cache ([clearScanCache]) and show at once.
        if (cached != null && !synchronousScans) {
            if (System.currentTimeMillis() - cached.cachedAtMs > SCAN_CACHE_TTL_MS) revalidateAllPresets(root, cacheKey)
            return cached.items
        }
        val signature = getRecursiveDirectorySignature(root)
        if (cached != null && cached.signature == signature) return cached.items
        return buildAllPresets(root, cacheKey, signature)
    }

    private val revalidating = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    /** Re-checks the presets folder off the render thread; rescans there if it changed. One check at a time. */
    private fun revalidateAllPresets(root: File, cacheKey: String) {
        if (!revalidating.add(cacheKey)) return
        executor.execute {
            try {
                // Taken before the walk: if the app changes the folder (and clears the cache) while this runs, what this
                // finds may already be out of date, so it isn't stored over the listing the render thread rebuilt.
                val generation = scanGeneration.get()
                val signature = getRecursiveDirectorySignature(root)
                val current = scanCache[cacheKey]
                if (current != null && current.signature == signature) {
                    scanCache.computeIfPresent(cacheKey) { _, now -> if (now === current) current.copy(cachedAtMs = System.currentTimeMillis()) else now }
                } else buildAllPresets(root, cacheKey, signature, generation)
            } catch (e: Exception) {
                logger.warn(e) { "Background preset scan failed" }
            } finally {
                revalidating.remove(cacheKey)
            }
        }
    }

    /** [generation] is the [scanGeneration] a background scan started at; null on the render thread, which always stores. */
    private fun buildAllPresets(root: File, cacheKey: String, signature: String, generation: Long? = null): List<AssetItem> {
        val now = System.currentTimeMillis()
        val items = root.walkTopDown()
            .filter { it.isFile }
            .filter { file ->
                val ext = file.extension.lowercase()
                ext == "lsd" || ext == "patch" || ext == "json"
            }
            .map { file ->
                val (tags, deps) = getPresetMeta(file)
                AssetItem(
                    path = file.absolutePath,
                    name = file.nameWithoutExtension,
                    type = AssetType.PRESET,
                    isValid = validatePresetFile(file),
                    tags = tags,
                    dependencies = deps,
                    sourceId = getPresetSourceId(file)
                )
            }
            .sortedBy { it.name.lowercase() }
            .toList()

        val entry = ScanCacheEntry(signature, now, items)
        if (generation == null) scanCache[cacheKey] = entry else storeIfCurrent(cacheKey, generation, entry)
        return items
    }

    fun scanAllPlaylists(): List<AssetItem> {
        val root = getPlaylistsRoot()
        if (!root.exists() || !root.isDirectory) return emptyList()

        val cacheKey = "ALL_PLAYLISTS_ROOT_${root.canonicalPath}"
        val signature = getRecursiveDirectorySignature(root)
        val now = System.currentTimeMillis()
        val cached = scanCache[cacheKey]
        if (cached != null && cached.signature == signature) {
            return cached.items
        }

        val items = root.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() == "lsdplay" }
            .map { file ->
                val validation = validatePlaylistFile(file)
                AssetItem(
                    path = file.absolutePath,
                    name = file.nameWithoutExtension,
                    type = AssetType.PLAYLIST,
                    isValid = validation.first,
                    errorMessage = validation.second
                )
            }
            .sortedBy { it.name.lowercase() }
            .toList()

        scanCache[cacheKey] = ScanCacheEntry(signature, now, items)
        return items
    }

    internal fun getFxPresetTags(file: File): List<String> {
        if (!file.exists() || !file.isFile) return emptyList()
        return try {
            val dto = json.decodeFromString<FXPresetDto>(file.readText())
            dto.tags
        } catch (e: Exception) {
            emptyList()
        }
    }

    internal fun getFxChainTags(file: File): List<String> {
        if (!file.exists() || !file.isFile) return emptyList()
        return try {
            val dto = json.decodeFromString<FXChainDto>(file.readText())
            dto.tags
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun scanAllFxPresets(): List<AssetItem> {
        val root = getFxPresetsRoot()
        if (!root.exists() || !root.isDirectory) return emptyList()

        val cacheKey = "ALL_FX_PRESETS_ROOT_${root.canonicalPath}"
        val signature = getRecursiveDirectorySignature(root)
        val now = System.currentTimeMillis()
        val cached = scanCache[cacheKey]
        if (cached != null && cached.signature == signature) {
            return cached.items
        }

        val items = root.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() == "lsdfx" }
            .map { file ->
                val tags = getFxPresetTags(file)
                AssetItem(
                    path = file.absolutePath,
                    name = file.nameWithoutExtension,
                    type = AssetType.FX_PRESET,
                    isValid = validatePresetFile(file),
                    tags = tags
                )
            }
            .sortedBy { it.name.lowercase() }
            .toList()

        scanCache[cacheKey] = ScanCacheEntry(signature, now, items)
        return items
    }

    fun scanAllFxChains(): List<AssetItem> {
        val root = getFxChainsRoot()
        if (!root.exists() || !root.isDirectory) return emptyList()

        val cacheKey = "ALL_FX_CHAINS_ROOT_${root.canonicalPath}"
        val signature = getRecursiveDirectorySignature(root)
        val now = System.currentTimeMillis()
        val cached = scanCache[cacheKey]
        if (cached != null && cached.signature == signature) {
            return cached.items
        }

        val items = root.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() == "lsdfxchain" }
            .map { file ->
                val tags = getFxChainTags(file)
                AssetItem(
                    path = file.absolutePath,
                    name = file.nameWithoutExtension,
                    type = AssetType.FX_CHAIN,
                    isValid = validatePresetFile(file),
                    tags = tags
                )
            }
            .sortedBy { it.name.lowercase() }
            .toList()

        scanCache[cacheKey] = ScanCacheEntry(signature, now, items)
        return items
    }

    internal fun getFxPlaylistTags(file: File): List<String> {
        if (!file.exists() || !file.isFile) return emptyList()
        return try {
            val dto = json.decodeFromString<FXPlaylistDto>(file.readText())
            dto.tags
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun scanAllFxPlaylists(): List<AssetItem> {
        val root = getFxPlaylistsRoot()
        if (!root.exists() || !root.isDirectory) return emptyList()

        val cacheKey = "ALL_FX_PLAYLISTS_ROOT_${root.canonicalPath}"
        val signature = getRecursiveDirectorySignature(root)
        val now = System.currentTimeMillis()
        val cached = scanCache[cacheKey]
        if (cached != null && cached.signature == signature) {
            return cached.items
        }

        val items = root.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() == "lsdfxplay" }
            .map { file ->
                val tags = getFxPlaylistTags(file)
                val validation = validateFxPlaylistFile(file)
                AssetItem(
                    path = file.absolutePath,
                    name = file.nameWithoutExtension,
                    type = AssetType.FX_PLAYLIST,
                    isValid = validation.first,
                    errorMessage = validation.second,
                    tags = tags
                )
            }
            .sortedBy { it.name.lowercase() }
            .toList()

        scanCache[cacheKey] = ScanCacheEntry(signature, now, items)
        return items
    }

    internal fun getTransitionPresetTags(file: File): List<String> {
        if (!file.exists() || !file.isFile) return emptyList()
        return try {
            val dto = json.decodeFromString<TransitionPresetDto>(file.readText())
            dto.tags
        } catch (e: Exception) {
            emptyList()
        }
    }

    internal fun getTransitionPlaylistTags(file: File): List<String> {
        if (!file.exists() || !file.isFile) return emptyList()
        return try {
            val dto = json.decodeFromString<TransitionPlaylistDto>(file.readText())
            dto.tags
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun scanAllTransitionPresets(): List<AssetItem> {
        val root = getTransitionsRoot()
        if (!root.exists() || !root.isDirectory) return emptyList()

        val cacheKey = "ALL_TRANSITION_PRESETS_ROOT_${root.canonicalPath}"
        val signature = getRecursiveDirectorySignature(root)
        val now = System.currentTimeMillis()
        val cached = scanCache[cacheKey]
        if (cached != null && cached.signature == signature) {
            return cached.items
        }

        val items = root.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() == "lsdtrans" }
            .map { file ->
                val tags = getTransitionPresetTags(file)
                AssetItem(
                    path = file.absolutePath,
                    name = file.nameWithoutExtension,
                    type = AssetType.TRANSITION_PRESET,
                    isValid = validatePresetFile(file),
                    tags = tags
                )
            }
            .sortedBy { it.name.lowercase() }
            .toList()

        scanCache[cacheKey] = ScanCacheEntry(signature, now, items)
        return items
    }

    fun scanAllTransitionPlaylists(): List<AssetItem> {
        val root = getTransitionPlaylistsRoot()
        if (!root.exists() || !root.isDirectory) return emptyList()

        val cacheKey = "ALL_TRANSITION_PLAYLISTS_ROOT_${root.canonicalPath}"
        val signature = getRecursiveDirectorySignature(root)
        val now = System.currentTimeMillis()
        val cached = scanCache[cacheKey]
        if (cached != null && cached.signature == signature) {
            return cached.items
        }

        val items = root.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() == "lsdtransplay" }
            .map { file ->
                val tags = getTransitionPlaylistTags(file)
                AssetItem(
                    path = file.absolutePath,
                    name = file.nameWithoutExtension,
                    type = AssetType.TRANSITION_PLAYLIST,
                    isValid = validatePresetFile(file),
                    tags = tags
                )
            }
            .sortedBy { it.name.lowercase() }
            .toList()

        scanCache[cacheKey] = ScanCacheEntry(signature, now, items)
        return items
    }

    fun scanDirectory(directory: File): List<AssetItem> {
        if (!directory.exists() || !directory.isDirectory) {
            return emptyList()
        }

        val cacheKey = "DIR_${directory.canonicalPath}"
        val signature = getDirectorySignature(directory)
        val now = System.currentTimeMillis()
        val cached = scanCache[cacheKey]
        if (cached != null && cached.signature == signature) {
            if (synchronousScans || now - cached.cachedAtMs <= SCAN_CACHE_TTL_MS) {
                return cached.items
            }
            triggerAsyncScan(directory, cacheKey)
            return cached.items
        }
        
        // Fast path for initial load or when directory contents change
        val fastItems = performFastScan(directory)
        scanCache[cacheKey] = ScanCacheEntry(signature, now, fastItems)
        triggerAsyncScan(directory, cacheKey)
        return fastItems
    }
    
    private fun performFastScan(directory: File): List<AssetItem> {
        val items = mutableListOf<AssetItem>()
        directory.listFiles()?.forEach { file ->
            val ext = file.extension.lowercase()
            when {
                file.isDirectory -> {
                    items.add(AssetItem(path = file.absolutePath, name = file.name, type = AssetType.FOLDER))
                }
                ext == "lsd" || ext == "patch" || ext == "json" -> {
                    val (tags, deps) = getPresetMeta(file)
                    items.add(AssetItem(
                        path = file.absolutePath, name = file.nameWithoutExtension, type = AssetType.PRESET,
                        isValid = true, // Assume valid for fast scan
                        tags = tags,
                        dependencies = deps,
                        sourceId = getPresetSourceId(file)
                    ))
                }
                ext == "lsdplay" -> {
                    items.add(AssetItem(
                        path = file.absolutePath, name = file.nameWithoutExtension, type = AssetType.PLAYLIST,
                        isValid = true, // Assume valid for fast scan
                        errorMessage = "Validating..."
                    ))
                }
                ext == "lsdfx" -> {
                    val tags = getFxPresetTags(file)
                    items.add(AssetItem(
                        path = file.absolutePath, name = file.nameWithoutExtension, type = AssetType.FX_PRESET,
                        isValid = true,
                        tags = tags
                    ))
                }
                ext == "lsdfxchain" -> {
                    val tags = getFxChainTags(file)
                    items.add(AssetItem(
                        path = file.absolutePath, name = file.nameWithoutExtension, type = AssetType.FX_CHAIN,
                        isValid = true,
                        tags = tags
                    ))
                }
                ext == "lsdtrans" -> {
                    val tags = getTransitionPresetTags(file)
                    items.add(AssetItem(
                        path = file.absolutePath, name = file.nameWithoutExtension, type = AssetType.TRANSITION_PRESET,
                        isValid = true,
                        tags = tags
                    ))
                }
                ext == "lsdtransplay" -> {
                    val tags = getTransitionPlaylistTags(file)
                    items.add(AssetItem(
                        path = file.absolutePath, name = file.nameWithoutExtension, type = AssetType.TRANSITION_PLAYLIST,
                        isValid = true,
                        tags = tags
                    ))
                }
            }
        }
        return items.sortedWith(compareBy({ it.type != AssetType.FOLDER }, { it.name }))
    }
    /** Tour renders run the follow-up scan inline so listings are complete on the frame that asked (no background timing). */
    @Volatile var synchronousScans = false

    private fun triggerAsyncScan(directory: File, cacheKey: String) {
        pendingScanFutures[cacheKey]?.cancel(false)
        val task = Runnable {
            try {
                val generation = scanGeneration.get()
                if (!directory.exists() || !directory.isDirectory) return@Runnable
                
                val currentSignature = directorySignature(directory)
                val items = mutableListOf<AssetItem>()
                
                directory.listFiles()?.forEach { file ->
                    val ext = file.extension.lowercase()
                    when {
                        file.isDirectory -> {
                            items.add(AssetItem(
                                path = file.absolutePath,
                                name = file.name,
                                type = AssetType.FOLDER
                            ))
                        }
                        ext == "lsd" || ext == "patch" || ext == "json" -> {
                            val (tags, deps) = getPresetMeta(file)
                            items.add(AssetItem(
                                path = file.absolutePath,
                                name = file.nameWithoutExtension,
                                type = AssetType.PRESET,
                                isValid = validatePresetFile(file),
                                tags = tags,
                                dependencies = deps,
                                sourceId = getPresetSourceId(file)
                            ))
                        }
                        ext == "lsdplay" -> {
                            val validation = validatePlaylistFile(file)
                            items.add(AssetItem(
                                path = file.absolutePath,
                                name = file.nameWithoutExtension,
                                type = AssetType.PLAYLIST,
                                isValid = validation.first,
                                errorMessage = validation.second
                            ))
                        }
                        ext == "lsdfx" -> {
                            val tags = getFxPresetTags(file)
                            items.add(AssetItem(
                                path = file.absolutePath,
                                name = file.nameWithoutExtension,
                                type = AssetType.FX_PRESET,
                                isValid = validatePresetFile(file),
                                tags = tags
                            ))
                        }
                        ext == "lsdfxchain" -> {
                            val tags = getFxChainTags(file)
                            items.add(AssetItem(
                                path = file.absolutePath,
                                name = file.nameWithoutExtension,
                                type = AssetType.FX_CHAIN,
                                isValid = validatePresetFile(file),
                                tags = tags
                            ))
                        }
                        ext == "lsdtrans" -> {
                            val tags = getTransitionPresetTags(file)
                            items.add(AssetItem(
                                path = file.absolutePath,
                                name = file.nameWithoutExtension,
                                type = AssetType.TRANSITION_PRESET,
                                isValid = validatePresetFile(file),
                                tags = tags
                            ))
                        }
                        ext == "lsdtransplay" -> {
                            val tags = getTransitionPlaylistTags(file)
                            items.add(AssetItem(
                                path = file.absolutePath,
                                name = file.nameWithoutExtension,
                                type = AssetType.TRANSITION_PLAYLIST,
                                isValid = validatePresetFile(file),
                                tags = tags
                            ))
                        }
                    }
                }
                val sortedItems = items.sortedWith(compareBy({ it.type != AssetType.FOLDER }, { it.name }))
                storeIfCurrent(cacheKey, generation, ScanCacheEntry(currentSignature, System.currentTimeMillis(), sortedItems))
            } catch (e: Exception) {
                logger.error(e) { "Error during async scan of $directory" }
            } finally {
                pendingScanFutures.remove(cacheKey)
            }
        }
        if (synchronousScans) { task.run(); return }
        pendingScanFutures[cacheKey] = executor.schedule(task, 100, TimeUnit.MILLISECONDS)
    }
    
    /**
     * Validates that a preset file exists and is readable.
     */
    private fun validatePresetFile(file: File): Boolean {
        return file.exists() && file.canRead() && file.length() > 0
    }
    
    /**
     * Validates a playlist file and checks if all referenced presets exist.
     * Returns (isValid, errorMessage).
     */
    private fun validatePlaylistFile(file: File): Pair<Boolean, String?> {
        if (!file.exists() || !file.canRead()) {
            return false to "File not readable"
        }
        
        try {
            val presets = PlaylistParser.parseFile(file)
            
            val missingPresets = presets.filter { path ->
                PlaylistParser.resolveItem(path, listOf(getPresetsRoot())) == null
            }
            
            if (missingPresets.isNotEmpty()) {
                return false to "Missing ${missingPresets.size} preset(s)"
            }
            
            return true to null
        } catch (e: Exception) {
            logger.error(e) { "Failed to validate playlist: ${file.name}" }
            return false to "Parse error"
        }
    }

    /**
     * Validates an FX playlist file and checks if all referenced `.lsdfx`/`.lsdfxchain`
     * items exist, mirroring [validatePlaylistFile] for `.lsdfxplay`.
     * Returns (isValid, errorMessage).
     */
    private fun validateFxPlaylistFile(file: File): Pair<Boolean, String?> {
        if (!file.exists() || !file.canRead()) {
            return false to "File not readable"
        }

        try {
            val items = PlaylistParser.parseFile(file)
            val roots = listOfNotNull(file.parentFile, getFxPresetsRoot(), getFxChainsRoot())

            val missingItems = items.filter { item ->
                PlaylistParser.resolveItem(item, roots) == null
            }

            if (missingItems.isNotEmpty()) {
                return false to "Missing ${missingItems.size} item(s)"
            }

            return true to null
        } catch (e: Exception) {
            logger.error(e) { "Failed to validate FX playlist: ${file.name}" }
            return false to "Parse error"
        }
    }

    /**
     * Renames a file on disk.
     */
    fun renameFile(oldPath: String, newName: String): Result<String> {
        return try {
            val oldFile = File(oldPath)
            if (!oldFile.exists()) {
                return Result.failure(IllegalArgumentException("File does not exist: $oldPath"))
            }
            managedPathViolation(oldFile)?.let { return Result.failure(it) }
            
            val newFile = File(oldFile.parent, "$newName.${oldFile.extension}")
            managedPathViolation(newFile)?.let { return Result.failure(it) }
            if (newFile.exists()) {
                return Result.failure(IllegalArgumentException("File already exists: ${newFile.name}"))
            }
            
            if (oldFile.renameTo(newFile)) {
                clearScanCache()
                logger.info { "Renamed ${oldFile.name} to ${newFile.name}" }
                Result.success(newFile.absolutePath)
            } else {
                Result.failure(IllegalStateException("Failed to rename file"))
            }
        } catch (e: Exception) {
            logger.error(e) { "Error renaming file: $oldPath" }
            Result.failure(e)
        }
    }
    
    /**
     * Clones a file with a _copy suffix.
     */
    fun cloneFile(sourcePath: String): Result<String> {
        return try {
            val sourceFile = File(sourcePath)
            if (!sourceFile.exists()) {
                return Result.failure(IllegalArgumentException("Source file does not exist"))
            }
            managedPathViolation(sourceFile)?.let { return Result.failure(it) }
            
            val baseName = sourceFile.nameWithoutExtension
            val extension = sourceFile.extension
            var copyIndex = 1
            var targetFile: File
            
            do {
                val copyName = if (copyIndex == 1) {
                    "${baseName}_copy.$extension"
                } else {
                    "${baseName}_copy$copyIndex.$extension"
                }
                targetFile = File(sourceFile.parent, copyName)
                copyIndex++
            } while (targetFile.exists())
            managedPathViolation(targetFile)?.let { return Result.failure(it) }
            
            Files.copy(sourceFile.toPath(), targetFile.toPath(), StandardCopyOption.COPY_ATTRIBUTES)
            clearScanCache()
            logger.info { "Cloned ${sourceFile.name} to ${targetFile.name}" }
            Result.success(targetFile.absolutePath)
        } catch (e: Exception) {
            logger.error(e) { "Error cloning file: $sourcePath" }
            Result.failure(e)
        }
    }
    
    /**
     * Moves a file to a target directory.
     */
    fun moveFile(sourcePath: String, targetDirectory: String): Result<String> {
        return try {
            val sourceFile = File(sourcePath)
            val targetDir = File(targetDirectory)
            
            if (!sourceFile.exists()) {
                return Result.failure(IllegalArgumentException("Source file does not exist"))
            }
            managedPathViolation(sourceFile)?.let { return Result.failure(it) }
            
            if (!targetDir.exists() || !targetDir.isDirectory) {
                return Result.failure(IllegalArgumentException("Target directory does not exist"))
            }
            managedPathViolation(targetDir)?.let { return Result.failure(it) }
            
            val targetFile = File(targetDir, sourceFile.name)
            managedPathViolation(targetFile)?.let { return Result.failure(it) }
            if (targetFile.exists()) {
                return Result.failure(IllegalArgumentException("File already exists in target directory"))
            }
            
            Files.move(sourceFile.toPath(), targetFile.toPath(), StandardCopyOption.ATOMIC_MOVE)
            clearScanCache()
            logger.info { "Moved ${sourceFile.name} to ${targetDir.name}" }
            Result.success(targetFile.absolutePath)
        } catch (e: Exception) {
            logger.error(e) { "Error moving file: $sourcePath" }
            Result.failure(e)
        }
    }
    
    /** False keeps deletes out of the user's real trash; the Gradle test tasks set `-Dlsd.noTrash=true`. */
    internal var useTrash = System.getProperty("lsd.noTrash") != "true"

    private val gio: String? by lazy {
        System.getenv("PATH").orEmpty().split(File.pathSeparatorChar).map { File(it, "gio") }.firstOrNull { it.canExecute() }?.path
    }

    private fun desktopTrash(): Boolean = try {
        java.awt.Desktop.isDesktopSupported() && java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.MOVE_TO_TRASH)
    } catch (e: Throwable) {
        false
    }

    /**
     * Whether deleting moves things to the system trash (so it can be undone there) rather than removing them for good: Java's own
     * trash on macOS and Windows, `gio trash` on Linux desktops (Java has no trash there).
     */
    fun trashSupported(): Boolean = useTrash && (desktopTrash() || gio != null)

    /** Moves [file] (or a whole folder) to the system trash; false when there is no trash or it failed, so the caller deletes instead. */
    fun moveToTrash(file: File): Boolean {
        if (!useTrash) return false
        return try {
            when {
                desktopTrash() -> java.awt.Desktop.getDesktop().moveToTrash(file)
                gio != null -> ProcessBuilder(gio, "trash", "--", file.absolutePath).redirectErrorStream(true).start().let { p ->
                    p.inputStream.readAllBytes()
                    p.waitFor() == 0 && !file.exists()
                }
                else -> false
            }
        } catch (e: Exception) {
            logger.warn(e) { "Could not move ${file.name} to the trash; deleting it instead" }
            false
        }
    }

    /** The delete dialog promised the trash, but this drive refused it (some mounts have no trash): say what really happened. */
    fun warnDeletedForGood(name: String) {
        if (trashSupported()) ToastOverlay.show("$name could not go to the trash on this drive, so it was deleted permanently.", 10_000L)
    }

    /**
     * Deletes a file from disk: to the system trash when there is one ([trashSupported]), for good otherwise.
     */
    fun deleteFile(path: String, warnIfPermanent: Boolean = true): Result<Unit> {
        return try {
            val file = File(path)
            if (!file.exists()) {
                return Result.failure(IllegalArgumentException("File does not exist"))
            }
            managedPathViolation(file)?.let { return Result.failure(it) }
            
            val trashed = moveToTrash(file)
            if (trashed || file.delete()) {
                if (!trashed && warnIfPermanent) warnDeletedForGood(file.name)
                clearScanCache()
                logger.info { "Deleted ${file.name}" }
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Failed to delete file"))
            }
        } catch (e: Exception) {
            logger.error(e) { "Error deleting file: $path" }
            Result.failure(e)
        }
    }
    
    /**
     * Creates a new directory.
     */
    fun createDirectory(parentPath: String, name: String): Result<String> {
        return try {
            val parentDir = File(parentPath)
            if (!parentDir.exists() || !parentDir.isDirectory) {
                return Result.failure(IllegalArgumentException("Parent directory does not exist"))
            }
            managedPathViolation(parentDir)?.let { return Result.failure(it) }
            
            val newDir = File(parentDir, name)
            managedPathViolation(newDir)?.let { return Result.failure(it) }
            if (newDir.exists()) {
                return Result.failure(IllegalArgumentException("Directory already exists"))
            }
            
            if (newDir.mkdir()) {
                clearScanCache()
                logger.info { "Created directory: $name" }
                Result.success(newDir.absolutePath)
            } else {
                Result.failure(IllegalStateException("Failed to create directory"))
            }
        } catch (e: Exception) {
            logger.error(e) { "Error creating directory: $name" }
            Result.failure(e)
        }
    }
    
    /**
     * Gets the root directory for presets.
     */
    fun getPresetsRoot(): File {
        val root = File(PRESETS_ROOT)
        if (!root.exists()) {
            root.mkdirs()
        }
        return root
    }

    /**
     * Gets the root directory for playlists.
     */
    fun getPlaylistsRoot(): File {
        val root = File(PLAYLISTS_ROOT)
        if (!root.exists()) {
            root.mkdirs()
        }
        return root
    }

    /**
     * Gets the root directory for FX presets (.lsdfx).
     */
    fun getFxPresetsRoot(): File {
        val root = File(FX_ROOT)
        if (!root.exists()) {
            root.mkdirs()
        }
        return root
    }

    /**
     * Gets the root directory for FX chain presets (.lsdfxchain).
     */
    fun getFxChainsRoot(): File {
        val root = File(FX_CHAINS_ROOT)
        if (!root.exists()) {
            root.mkdirs()
        }
        return root
    }

    /**
     * Gets the root directory for FX playlists (.lsdfxplay).
     */
    fun getFxPlaylistsRoot(): File {
        val root = File(FX_PLAYLISTS_ROOT)
        if (!root.exists()) {
            root.mkdirs()
        }
        return root
    }

    /**
     * Gets the root directory for transition presets (.lsdtrans).
     */
    fun getTransitionsRoot(): File {
        val root = File(TRANSITIONS_ROOT)
        if (!root.exists()) {
            root.mkdirs()
        }
        return root
    }

    /**
     * Gets the root directory for transition playlists (.lsdtransplay).
     */
    fun getTransitionPlaylistsRoot(): File {
        val root = File(TRANSITION_PLAYLISTS_ROOT)
        if (!root.exists()) {
            root.mkdirs()
        }
        return root
    }

    /** The folder of saved Sets (.lsdset). */
    fun getSetsRoot(): File {
        val root = File(SETS_ROOT)
        if (!root.exists()) {
            root.mkdirs()
        }
        return root
    }

    /** The folder of saved Styles (.lsdstyle). */
    fun getStylesRoot(): File {
        val root = File(STYLES_ROOT)
        if (!root.exists()) {
            root.mkdirs()
        }
        return root
    }

    /**
     * Gets the root directory for visual generator defaults.
     */
    fun getGeneratorDefaultsRoot(): File {
        val root = File(GENERATOR_DEFAULTS_ROOT)
        if (!root.exists()) {
            root.mkdirs()
        }
        return root
    }

    /**
     * Gets the root directory for ISF Metaknob/parameter overrides.
     */
    fun getIsfOverridesRoot(): File {
        val root = File(ISF_OVERRIDES_ROOT)
        if (!root.exists()) {
            root.mkdirs()
        }
        return root
    }

    data class LibrarySeedResult(
        val presetsExtracted: Int,
        val playlistsExtracted: Int,
        val fxChainsExtracted: Int = 0,
        val transitionsExtracted: Int = 0,
        val transitionPlaylistsExtracted: Int = 0,
        val stylesExtracted: Int = 0,
        val wasAlreadyInstalled: Boolean
    )

    private const val DEFAULTS_MARKER_FILE = "library/.defaults_installed"

    /**
     * Seeds default presets, playlists, FX chains, transitions, and transition playlists into library/ if not already initialized.
     * If [forceRestore] is true, missing factory files will be re-extracted without overwriting existing files.
     */
    fun ensureDefaultLibrary(forceRestore: Boolean = false): LibrarySeedResult {
        // Styles came after the marker file: a library from before them gets the factory ones once, when the folder first appears.
        val stylesCount = if (forceRestore || !File(STYLES_ROOT).exists()) extractBundledAssets("default_styles", getStylesRoot()) else 0
        val markerFile = File(DEFAULTS_MARKER_FILE)
        if (markerFile.exists() && !forceRestore) {
            return LibrarySeedResult(0, 0, 0, 0, 0, stylesCount, wasAlreadyInstalled = true)
        }

        val presetsRoot = getPresetsRoot()
        val playlistsRoot = getPlaylistsRoot()
        val fxChainsRoot = getFxChainsRoot()
        val transitionsRoot = getTransitionsRoot()
        val transitionPlaylistsRoot = getTransitionPlaylistsRoot()
        var presetsCount = 0
        var playlistsCount = 0
        var fxChainsCount = 0
        var transitionsCount = 0
        var transPlaylistsCount = 0

        // Extract bundled presets
        presetsCount += extractBundledAssets("default_presets", presetsRoot)

        // Extract bundled playlists
        playlistsCount += extractBundledAssets("default_playlists", playlistsRoot)

        // Extract bundled FX chains
        fxChainsCount += extractBundledAssets("default_fx_chains", fxChainsRoot)

        // Extract bundled transition presets
        transitionsCount += extractBundledAssets("default_transition_presets", transitionsRoot)

        // Extract bundled transition playlists
        transPlaylistsCount += extractBundledAssets("default_transition_playlists", transitionPlaylistsRoot)

        try {
            val parent = markerFile.parentFile
            if (parent != null && !parent.exists()) parent.mkdirs()
            markerFile.writeText("installed_at=${System.currentTimeMillis()}\npresets=$presetsCount\nplaylists=$playlistsCount\nfxChains=$fxChainsCount\ntransitions=$transitionsCount\ntransitionPlaylists=$transPlaylistsCount\n")
        } catch (e: Exception) {
            logger.warn(e) { "Failed to write defaults marker file" }
        }

        if (presetsCount > 0 || playlistsCount > 0 || fxChainsCount > 0 || transitionsCount > 0 || transPlaylistsCount > 0) {
            clearScanCache()
            logger.info { "Seeded library defaults: $presetsCount preset(s), $playlistsCount playlist(s), $fxChainsCount fx chain(s), $transitionsCount transition(s), $transPlaylistsCount transition playlist(s)" }
        }

        return LibrarySeedResult(presetsCount, playlistsCount, fxChainsCount, transitionsCount, transPlaylistsCount, stylesCount, wasAlreadyInstalled = false)
    }

    private fun extractBundledAssets(resourceFolder: String, targetDir: File): Int {
        val classLoader = FileSystemManager::class.java.classLoader
        val manifestStream = classLoader.getResourceAsStream("$resourceFolder/manifest.txt")
            ?: return 0
        val filenames = manifestStream.bufferedReader().useLines { lines ->
            lines.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.toList()
        }

        var count = 0
        for (filename in filenames) {
            val targetFile = File(targetDir, filename)
            if (targetFile.exists()) {
                // Never overwrite user-modified or existing files
                continue
            }
            val assetStream = classLoader.getResourceAsStream("$resourceFolder/$filename")
                ?: continue
            try {
                val parent = targetFile.parentFile
                if (parent != null && !parent.exists()) parent.mkdirs()
                assetStream.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                count++
            } catch (e: Exception) {
                logger.error(e) { "Failed to extract default asset: $filename" }
            }
        }
        return count
    }

    /**
     * Re-extracts any missing factory presets and playlists without overwriting existing files.
     */
    fun restoreFactoryPresets(): LibrarySeedResult {
        return ensureDefaultLibrary(forceRestore = true)
    }
}

