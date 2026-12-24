package llm.slop.liquidlsd.presets

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import llm.slop.liquidlsd.utils.AtomicFile
import mu.KotlinLogging
import java.io.File
import java.math.BigDecimal
import java.nio.file.Files
import java.security.MessageDigest

/**
 * Keeps the factory presets, FX chains, transitions, playlists and Styles in a library up to date. At startup a file nobody
 * edited becomes the current version, a new factory file is added, and one we no longer ship moves to `.retired/` when nothing
 * uses it. A file the user edited or deleted is left alone.
 *
 * "Nobody edited it" means its content is a version we shipped before, from `shipped_content_hashes.txt`
 * (scripts/shipped_content_hashes.py). Run this before anything loads a preset: [PresetMigrator] rewrites files as they load.
 */
class FactoryContent(
    private val library: File,
    private val bundle: Bundle = Bundle.fromClasspath(),
    private val shipped: Shipped = Shipped.fromClasspath()
) {
    /** The factory files of this build: paths relative to the library, and their bytes. */
    class Bundle(val paths: List<String>, val read: (String) -> ByteArray?) {
        companion object {
            private val FOLDERS = mapOf(
                "presets" to "default_presets", "playlists" to "default_playlists", "fx_chains" to "default_fx_chains",
                "transitions" to "default_transition_presets", "transition_playlists" to "default_transition_playlists", "styles" to "default_styles"
            )

            fun fromClasspath(): Bundle {
                val loader = FactoryContent::class.java.classLoader
                val paths = FOLDERS.flatMap { (folder, resources) ->
                    loader.getResourceAsStream("$resources/manifest.txt")?.bufferedReader()?.useLines { lines ->
                        lines.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.map { "$folder/$it" }.toList()
                    } ?: emptyList()
                }
                return Bundle(paths) { path ->
                    loader.getResourceAsStream("${FOLDERS[path.substringBefore('/')]}/${path.substringAfter('/')}")?.use { it.readBytes() }
                }
            }
        }
    }

    /** Every version shipped so far. [looks] and [fulls] hold `<path> <hash>`; [firstShipped] is in epoch seconds. */
    class Shipped(val looks: Set<String>, val fulls: Set<String>, val firstShipped: Map<String, Long>) {
        companion object {
            fun parse(lines: Sequence<String>): Shipped {
                val looks = HashSet<String>()
                val fulls = HashSet<String>()
                val first = HashMap<String, Long>()
                for (line in lines) {
                    if (line.isBlank() || line.startsWith("#")) continue
                    val (a, b, path) = line.split('\t', limit = 3)
                    if (a == "first") first[path] = b.toLong() else { looks += "$path $a"; fulls += "$path $b" }
                }
                return Shipped(looks, fulls, first)
            }

            fun fromClasspath(): Shipped =
                FactoryContent::class.java.classLoader.getResourceAsStream("shipped_content_hashes.txt")?.bufferedReader()?.useLines { parse(it) }
                    ?: Shipped(emptySet(), emptySet(), emptyMap())
        }
    }

    /** Paths (relative to the library) each run changed, and how many missing files couldn't be written. */
    data class Result(
        val added: List<String> = emptyList(), val updated: List<String> = emptyList(), val retired: List<String> = emptyList(),
        val failed: Int = 0
    ) {
        fun addedIn(folder: String) = added.count { it.startsWith("$folder/") && !it.endsWith(".png") }

        /** What to tell the user after a startup update, or null when nothing they would notice changed. */
        fun notice(): String? {
            fun count(paths: List<String>) = paths.count { !it.endsWith(".png") }
            val parts = listOfNotNull(
                count(updated).takeIf { it > 0 }?.let { "$it updated" },
                count(added).takeIf { it > 0 }?.let { "$it new" },
                count(retired).takeIf { it > 0 }?.let { "$it old unused moved to library/$RETIRED_DIR" }
            )
            return if (parts.isEmpty()) null else "Factory files: ${parts.joinToString(", ")}"
        }
    }

    /** [seen]: factory files this library has had, so a missing one was deleted. [retired]: moved out once, so one put back stays. */
    @Serializable
    private data class State(val seen: Set<String> = emptySet(), val retired: Set<String> = emptySet())

    private val stateFile = File(library, STATE_FILE)

    /** Puts back every missing factory file and changes nothing else (File > Restore Factory Presets, and a first run). */
    fun restore(): Result {
        val added = mutableListOf<String>()
        val failed = HashSet<String>()
        for (path in bundle.paths) {
            if (File(library, path).exists()) continue
            if (attempt("add", path) { write(path, bundle.read(path)!!) }) added += path else failed += path
        }
        val state = readState() ?: State()
        // A file that couldn't be written is not one the user deleted: the next start tries it again.
        writeState(state.copy(seen = state.seen + bundle.paths - failed))
        return Result(added = added, failed = failed.size)
    }

    /**
     * The startup update. [installedAt] (epoch milliseconds) is when a library from before [STATE_FILE] was last filled: only factory
     * files first shipped after it are new to that library, the other missing ones were deleted.
     */
    fun update(installedAt: Long): Result {
        val old = readState()
        val hadStyles = File(library, "styles").exists()
        val seen = old?.seen ?: bundle.paths.filterTo(HashSet()) {
            (shipped.firstShipped[it] ?: 0L) * 1000 <= installedAt && (hadStyles || !it.startsWith("styles/"))
        }
        val added = mutableListOf<String>()
        val updated = mutableListOf<String>()
        val failed = HashSet<String>()
        for (path in bundle.paths) {
            val file = File(library, path)
            if (!file.exists()) {
                if (path in seen) continue
                if (attempt("add", path) { write(path, bundle.read(path)!!) }) added += path else failed += path
            } else {
                attempt("update", path) { if (refresh(path, file)) updated += path }
            }
        }
        val retired = retire(old?.retired ?: emptySet())
        val state = State(seen + (bundle.paths - failed), (old?.retired ?: emptySet()) + retired)
        if (state != old) writeState(state)
        for ((what, paths) in listOf("Added" to added, "Updated" to updated, "Retired" to retired)) {
            if (paths.isNotEmpty()) logger.info { "$what factory files: ${paths.joinToString()}" }
        }
        return Result(added, updated, retired, failed.size)
    }

    /** Replaces [file] with the current version if it is an older shipped one. True when it changed. */
    private fun refresh(path: String, file: File): Boolean {
        val now = bundle.read(path) ?: return false
        val mine = file.readBytes()
        if (mine.contentEquals(now)) return false
        val (look, full) = hashes(path, mine) ?: return false
        val (nowLook, nowFull) = hashes(path, now) ?: return false
        if (full == nowFull) return false
        if ("$path $full" in shipped.fulls) {
            write(path, now)
            return true
        }
        if (look == nowLook) return false // the current look under the user's own name or tags
        if ("$path $look" !in shipped.looks) {
            logger.debug { "Keeping the edited $path" }
            return false
        }
        // Only the name or tags are the user's: they stay, the rest becomes current.
        val own = json.parseToJsonElement(mine.decodeToString()) as JsonObject
        val merged = LinkedHashMap(json.parseToJsonElement(now.decodeToString()) as JsonObject)
        for (key in USER_KEYS) own[key]?.let { merged[key] = it } ?: merged.remove(key)
        write(path, json.encodeToString(JsonElement.serializer(), JsonObject(merged)).toByteArray())
        return true
    }

    private fun retire(before: Set<String>): List<String> {
        val current = bundle.paths.toSet()
        // The Garden flames ship only in flame builds; a build without them says nothing about whether they are retired.
        val hasGarden = current.any { it.startsWith(GARDEN) }
        val candidates = shipped.firstShipped.keys.filter { path ->
            path !in current && path !in before && (hasGarden || !path.startsWith(GARDEN)) && File(library, path).let { file ->
                file.isFile && runCatching { hashes(path, file.readBytes()) }.getOrNull()?.let { "$path ${it.second}" in shipped.fulls } == true
            }
        }.sortedBy { it.endsWith(".png") } // a thumbnail goes after its preset, and only if that went
        if (candidates.isEmpty()) return emptyList()
        val uses = Uses.read(library)
        if (uses == null) {
            logger.warn { "Couldn't read what uses the old factory files; leaving them where they are" }
            return emptyList()
        }
        return candidates.filter { path ->
            if (path.endsWith(".png")) { if (File(library, path.removeSuffix(".png") + ".lsd").exists()) return@filter false }
            else if (uses.names(path)) return@filter false
            attempt("retire", path) {
                var target = File(library, "$RETIRED_DIR/$path")
                if (target.exists()) target = File(target.parentFile, "${target.nameWithoutExtension}-${System.currentTimeMillis()}.${target.extension}")
                target.parentFile.mkdirs()
                Files.move(File(library, path).toPath(), target.toPath())
            }
        }
    }

    /** The file names a library's playlists, Sets, last session and favourites mention. Read from disk: nothing is loaded yet at startup. */
    private class Uses(private val fileNames: Set<String>, private val bareNames: Set<String>) {
        fun names(path: String): Boolean = path.substringAfterLast('/').let { it in fileNames || it.substringBeforeLast('.') in bareNames }

        companion object {
            /** Playlists may name a file without its extension. */
            private val LISTS = listOf("playlists", "fx_playlists", "transition_playlists", "sets")

            /** Null when a file couldn't be read, so its references are unknown. */
            fun read(library: File): Uses? = try {
                fun last(token: String) = token.replace('\\', '/').substringAfterLast('/')
                val root = library.listFiles { f -> f.isFile && f.extension == "json" && !f.name.startsWith(".") && !f.name.endsWith("_recent.json") } ?: emptyArray()
                val lists = LISTS.flatMap { dir -> File(library, dir).walkTopDown().filter { it.isFile }.toList() }
                val listed = lists.flatMapTo(HashSet()) { f -> tokens(f.readText()).map(::last) }
                Uses(root.flatMapTo(HashSet(listed)) { f -> tokens(f.readText()).map(::last) }, listed)
            } catch (e: java.io.IOException) {
                logger.warn(e) { "Couldn't read the library's references" }
                null
            }

            /** Every string in a JSON file, or every line of anything else (a broken JSON file gives its quoted strings). */
            private fun tokens(text: String): List<String> {
                val out = ArrayList<String>()
                fun walk(e: JsonElement) {
                    when (e) {
                        is JsonObject -> for ((k, v) in e) { out += k; walk(v) }
                        is JsonArray -> e.forEach(::walk)
                        is JsonPrimitive -> if (e.isString) out += e.content
                    }
                }
                if (!text.trimStart().startsWith("{") && !text.trimStart().startsWith("[")) return text.lines().map { it.trim() }
                runCatching { walk(json.parseToJsonElement(text)) }.onFailure { out += text.split('"', '\n').map { it.trim() } }
                return out
            }
        }
    }

    private fun write(path: String, bytes: ByteArray) {
        val file = File(library, path)
        if (path.endsWith(".png")) {
            file.parentFile.mkdirs()
            file.writeBytes(bytes)
        } else AtomicFile.write(file, bytes.decodeToString())
    }

    /** One file that can't be written (read-only, held open) doesn't stop the others. */
    private fun attempt(what: String, path: String, block: () -> Unit): Boolean = try {
        block()
        true
    } catch (e: Exception) {
        logger.warn(e) { "Couldn't $what the factory file $path" }
        false
    }

    private fun readState(): State? = if (!stateFile.isFile) null
        else runCatching { json.decodeFromString<State>(stateFile.readText()) }.onFailure { logger.warn(it) { "Unreadable $stateFile" } }.getOrNull()

    private fun writeState(state: State) {
        attempt("record", STATE_FILE) {
            AtomicFile.write(stateFile, json.encodeToString(State.serializer(), State(state.seen.toSortedSet(), state.retired.toSortedSet())))
        }
    }

    companion object {
        private val logger = KotlinLogging.logger {}
        private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
        const val STATE_FILE = ".factory_content.json"
        const val RETIRED_DIR = ".retired"
        private const val GARDEN = "presets/garden/"
        private val USER_KEYS = listOf("name", "tags")

        /**
         * The look hash (without name and tags, which starring, tagging and renaming change) and the full hash of a file's content, or
         * null when it can't be parsed. Formatting doesn't count. The same rules are in scripts/shipped_content_hashes.py.
         */
        internal fun hashes(path: String, bytes: ByteArray): Pair<String, String>? = when (path.substringAfterLast('.')) {
            "png" -> short(bytes).let { it to it }
            "lsdplay" -> short(
                bytes.decodeToString().lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.joinToString("\n").toByteArray()
            ).let { it to it }
            else -> (runCatching { json.parseToJsonElement(bytes.decodeToString()) }.getOrNull() as? JsonObject)?.let { root ->
                val look = JsonObject(root.filterKeys { it !in USER_KEYS })
                short(canonical(look).toByteArray()) to short(canonical(root).toByteArray())
            }
        }

        private fun short(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes).take(8).joinToString("") { "%02x".format(it) }

        private fun canonical(e: JsonElement): String = when (e) {
            is JsonNull -> "null"
            is JsonPrimitive -> if (e.isString) text(e.content) else e.content.toBigDecimalOrNull()?.let(::number) ?: e.content
            is JsonArray -> e.joinToString(",", "[", "]") { canonical(it) }
            is JsonObject -> e.keys.sorted().joinToString(",", "{", "}") { text(it) + "=" + canonical(e.getValue(it)) }
        }

        private fun text(s: String) = "s${s.toByteArray().size}:$s"
        private fun number(n: BigDecimal) = if (n.signum() == 0) "0" else n.stripTrailingZeros().toPlainString()
    }
}
