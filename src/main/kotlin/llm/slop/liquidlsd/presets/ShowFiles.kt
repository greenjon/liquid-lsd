package llm.slop.liquidlsd.presets

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import llm.slop.liquidlsd.rendering.Mixer
import llm.slop.liquidlsd.ui.FileSystemManager
import llm.slop.liquidlsd.ui.ToastOverlay
import llm.slop.liquidlsd.utils.AtomicFile
import mu.KotlinLogging
import java.io.File
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * Sets and Styles on disk (`library/sets/`, `library/styles/`): listing, loading, saving, and which one is loaded. Files are read and
 * written on the preset IO thread; what changes the app is queued and applied by [drainOnGlThread]. Call the requests from Thread 0.
 */
object ShowFiles {
    private val logger = KotlinLogging.logger {}
    /** Defaults are written too (`version` among them), so a later change of one doesn't change old files. */
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
    private val pending = ConcurrentLinkedQueue<(Mixer) -> Unit>()

    private class Slot(val kind: ShowKind) {
        @Volatile var names: List<String> = emptyList()
        /** The loaded item and the file's content, which the live state is compared with. Thread 0. */
        @Volatile var loaded: String? = null
        var baseline: Any? = null
        /**
         * The last item asked for, so quick repeated steps count from it and not from the one still loading. One that couldn't be
         * read stays, so the next step goes past it. IO thread.
         */
        var lastRequested: String? = null
        var dirty = false
        var dirtyCheckedAt = 0L
    }

    private val slots = ShowKind.entries.map(::Slot)
    private fun slot(kind: ShowKind) = slots[kind.ordinal]

    /** Takes the undo step of a recall (wired by the UI). */
    var undoSink: ((restore: () -> Unit) -> Unit)? = null

    /** For tests: where the two kinds live. */
    internal var rootFor: (ShowKind) -> File = { if (it == ShowKind.SET) FileSystemManager.getSetsRoot() else FileSystemManager.getStylesRoot() }

    internal fun fileFor(kind: ShowKind, name: String) = File(rootFor(kind), "$name.${kind.extension}")

    /** Names as last listed ([refresh]), in alphabetical order. */
    fun names(kind: ShowKind): List<String> = slot(kind).names

    /** The loaded item's name, or null. */
    fun loaded(kind: ShowKind): String? = slot(kind).loaded

    /** Whether the live state differs from the loaded file. Re-checked at most twice a second, so a label can ask every frame. */
    fun isDirty(kind: ShowKind, mixer: Mixer, nowMs: Long = llm.slop.liquidlsd.utils.TimeSource.getEpochMillis()): Boolean {
        val s = slot(kind)
        if (s.loaded == null) return false
        if (nowMs - s.dirtyCheckedAt !in 0 until DIRTY_CHECK_MS) {
            s.dirtyCheckedAt = nowMs
            s.dirty = when (val saved = s.baseline) {
                is SetDto -> ShowSets.comparable(saved) != ShowSets.comparableLive()
                else -> saved != ShowStyles.capture(mixer)
            }
        }
        return s.dirty
    }

    private fun setLoaded(kind: ShowKind, name: String?, baseline: Any?) {
        val s = slot(kind)
        s.loaded = name
        s.baseline = baseline
        s.dirty = false
        s.dirtyCheckedAt = 0L
    }

    private fun listNow(kind: ShowKind): List<String> {
        val names = rootFor(kind).listFiles { f -> f.isFile && f.extension.equals(kind.extension, ignoreCase = true) }
            ?.map { it.nameWithoutExtension }?.sortedWith(String.CASE_INSENSITIVE_ORDER) ?: emptyList()
        slot(kind).names = names
        return names
    }

    internal fun decode(kind: ShowKind, text: String): Any =
        if (kind == ShowKind.SET) json.decodeFromString<SetDto>(text) else ShowStyles.normalized(json.decodeFromString<StyleDto>(text))

    internal fun encode(content: Any): String = when (content) {
        is SetDto -> json.encodeToString(content)
        is StyleDto -> json.encodeToString(content)
        else -> error("not a show file: $content")
    }

    private fun io(what: String, work: () -> Unit) = PresetManager.presetIoExecutor.execute { report(what, work) }

    private fun report(what: String, work: () -> Unit) {
        try {
            work()
        } catch (e: Exception) {
            logger.warn(e) { "Could not $what" }
            ToastOverlay.show("Couldn't $what: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    /** Re-reads the folder listing. */
    fun refresh(kind: ShowKind) = io("list the ${kind.label}s") { listNow(kind) }

    fun load(kind: ShowKind, name: String) = io("load the ${kind.label} '$name'") { loadNow(kind, name) }

    /** Loads the item [delta] places from the loaded one in the list, wrapping round; with none loaded, the first (or last). */
    fun step(kind: ShowKind, delta: Int) {
        if (delta == 0) return
        val current = loaded(kind)
        io("step to another ${kind.label}") {
            val names = listNow(kind)
            val target = stepTarget(names, slot(kind).lastRequested ?: current, delta)
            if (target == null) ToastOverlay.show("No ${kind.label}s saved yet")
            else report("load the ${kind.label} '$target'") { loadNow(kind, target) }
        }
    }

    internal fun stepTarget(names: List<String>, from: String?, delta: Int): String? {
        if (names.isEmpty()) return null
        val at = names.indexOf(from)
        return if (at < 0) (if (delta > 0) names.first() else names.last()) else names[Math.floorMod(at + delta, names.size)]
    }

    private fun loadNow(kind: ShowKind, name: String) {
        val s = slot(kind)
        s.lastRequested = name
        val content = try {
            decode(kind, fileFor(kind, name).readText())
        } catch (e: Exception) {
            // The parser's message is for the log, not for a toast on stage.
            throw if (e is kotlinx.serialization.SerializationException) java.io.IOException("the file is damaged", e) else e
        }
        val found = (content as? SetDto)?.let { ShowSets.find(it) }
        pending.add { mixer -> apply(kind, name, content, found, mixer) }
    }

    private fun apply(kind: ShowKind, name: String, content: Any, found: ShowSets.Found?, mixer: Mixer) {
        val s = slot(kind)
        val wasLoaded = s.loaded
        val wasBaseline = s.baseline
        if (found != null) {
            val restore = ShowSets.snapshot()
            val missing = ShowSets.recall(found)
            undoSink?.invoke { restore(); setLoaded(kind, wasLoaded, wasBaseline); forgetRequest(kind) }
            ToastOverlay.show(
                if (missing.isEmpty()) "Set '$name' is in the queues: it starts at the next advance (Ctrl+Z)"
                else "Set '$name' is in the queues, without ${missing.size} missing ${if (missing.size == 1) "file" else "files"} (Ctrl+Z)"
            )
            if (missing.isNotEmpty()) logger.warn { "Set '$name': missing ${missing.joinToString()}" }
        } else {
            val restore = ShowStyles.snapshot(mixer)
            ShowStyles.recall(mixer, content as StyleDto)
            undoSink?.invoke { restore(); setLoaded(kind, wasLoaded, wasBaseline); forgetRequest(kind) }
            ToastOverlay.show("Style '$name' (Ctrl+Z)")
        }
        setLoaded(kind, name, content)
        forgetRequest(kind, name)
    }

    /** Stepping counts from the loaded item again; with [only], only if nothing else has been asked for since it. */
    private fun forgetRequest(kind: ShowKind, only: String? = null) = PresetManager.presetIoExecutor.execute {
        val s = slot(kind)
        if (pending.isEmpty() && (only == null || s.lastRequested == only)) s.lastRequested = null
    }

    /** Saves the live state as [name], replacing a file of that name, and makes it the loaded one. */
    fun save(kind: ShowKind, name: String, mixer: Mixer) {
        val queued = if (kind == ShowKind.SET) ShowSets.queued() else null
        val style = if (kind == ShowKind.STYLE) ShowStyles.capture(mixer) else null
        io("save the ${kind.label} '$name'") {
            val content: Any = queued?.toDto() ?: style!!
            slot(kind).lastRequested = null
            AtomicFile.write(fileFor(kind, name), encode(content))
            listNow(kind)
            pending.add { setLoaded(kind, name, content) }
            ToastOverlay.show("Saved the ${kind.label} '$name'")
        }
    }

    fun rename(kind: ShowKind, from: String, to: String) = io("rename the ${kind.label} '$from'") {
        FileSystemManager.renameFile(fileFor(kind, from).path, to).getOrThrow()
        slot(kind).lastRequested = null
        listNow(kind)
        pending.add { slot(kind).let { s -> if (s.loaded == from) s.loaded = to } }
    }

    /** Deletes the file (to the trash where there is one). The queues and triggers stay as they are. */
    fun delete(kind: ShowKind, name: String) = io("delete the ${kind.label} '$name'") {
        FileSystemManager.deleteFile(fileFor(kind, name).path).getOrThrow()
        slot(kind).lastRequested = null
        listNow(kind)
        pending.add { if (slot(kind).loaded == name) setLoaded(kind, null, null) }
    }

    /** Applies what has been read. Thread 0, once a frame beside the other drains. */
    fun drainOnGlThread(mixer: Mixer) {
        while (true) {
            val op = pending.poll() ?: return
            try {
                op(mixer)
            } catch (e: Exception) {
                logger.error(e) { "Show file change failed" }
                ToastOverlay.show("Couldn't apply it: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    /** At startup, after the session is restored: which Set and Style it was using. Their files are only compared with, not applied. */
    fun restoreLoaded(set: String?, style: String?) {
        for ((kind, name) in listOf(ShowKind.SET to set, ShowKind.STYLE to style)) {
            val content = name?.let { n -> runCatching { decode(kind, fileFor(kind, n).readText()) }.getOrNull() }
            setLoaded(kind, name.takeIf { content != null }, content)
            io("list the ${kind.label}s") { slot(kind).lastRequested = null }
            refresh(kind)
        }
    }

    /** Points every Set's entries at files that were renamed or moved ([moves]: old absolute path to new). */
    fun relocateItems(moves: Map<String, String>) {
        val paths = moves.entries.associate { SessionSerializer.serializeSessionPath(File(it.key)) to SessionSerializer.serializeSessionPath(File(it.value)) }
        rewriteItems { items -> items.map { paths[it] ?: it } }
    }

    /** Takes deleted files (absolute paths) out of every Set. */
    fun forgetItems(deleted: Set<String>) {
        val paths = deleted.mapTo(HashSet()) { SessionSerializer.serializeSessionPath(File(it)) }
        rewriteItems { items -> items.filter { it !in paths } }
    }

    private fun rewriteItems(change: (List<String>) -> List<String>) {
        slot(ShowKind.SET).let { s -> (s.baseline as? SetDto)?.let { s.baseline = it.mapItems(change) } }
        io("update the Sets") {
            for (name in listNow(ShowKind.SET)) {
                val file = fileFor(ShowKind.SET, name)
                // An unreadable Set is left alone; loading it reports it.
                val dto = runCatching { json.decodeFromString<SetDto>(file.readText()) }.getOrNull() ?: continue
                // Writing a newer build's Set would drop what this one doesn't know.
                if (dto.version > SetDto.VERSION) continue
                val changed = dto.mapItems(change)
                if (changed != dto) AtomicFile.write(file, encode(changed))
            }
        }
    }

    /** Names of the Sets that list any of [paths] (absolute). Reads the files: for the delete prompt, not for every frame. */
    fun setsUsing(paths: Set<String>): List<String> {
        val entries = paths.mapTo(HashSet()) { SessionSerializer.serializeSessionPath(File(it)) }
        val files = rootFor(ShowKind.SET).listFiles { f -> f.extension == ShowKind.SET.extension } ?: return emptyList()
        return files.filter { f ->
            runCatching { json.decodeFromString<SetDto>(f.readText()) }.getOrNull()?.queues?.any { q -> q.items.any { it in entries } } == true
        }.map { it.nameWithoutExtension }.sortedWith(String.CASE_INSENSITIVE_ORDER)
    }

    private const val DIRTY_CHECK_MS = 500L
}
