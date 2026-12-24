package llm.slop.liquidlsd.architecture

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Architecture guard: ui depends on midi/ and control/ through interfaces, never the reverse; midi/ may not grow
 * new control/ or rendering/ dependencies. macro/ may not reference ui/ either.
 */
class LayerDependencyTest {
    private val root = File("src/main/kotlin/llm/slop/liquidlsd")

    /** File name -> reason, for any intentional import of ui/. Currently none. */
    private val allowed = emptyMap<String, String>()

    private fun violations(dir: String): List<String> =
        File(root, dir).walkTopDown().filter { it.isFile && it.extension == "kt" }
            .filter { it.name !in allowed }
            .filter { f -> f.readLines().any { it.trim().startsWith("import llm.slop.liquidlsd.ui") || "llm.slop.liquidlsd.ui." in it } }
            .map { it.path }.toList()

    @Test
    fun midiDoesNotDependOnUi() {
        val v = violations("midi")
        assertTrue(v.isEmpty(), "midi/ must not reference ui/: $v")
    }

    @Test
    fun controlDoesNotDependOnUi() {
        val v = violations("control")
        assertTrue(v.isEmpty(), "control/ must not reference ui/: $v")
    }

    @Test
    fun macroDoesNotDependOnUi() {
        val v = violations("macro")
        assertTrue(v.isEmpty(), "macro/ must not reference ui/: $v")
    }

    /** tour/ (scripted renders and test hooks) imports ui/; only Main, cli/ and ui/ may use it. */
    @Test
    fun nothingBelowUiDependsOnTour() {
        val v = root.walkTopDown().filter { it.isFile && it.extension == "kt" }
            .filter { f -> f.relativeTo(root).path.let { it != "Main.kt" && it.substringBefore(File.separatorChar) !in setOf("cli", "ui", "tour") } }
            .filter { "llm.slop.liquidlsd.tour" in it.readText() }.map { it.path }.toList()
        assertTrue(v.isEmpty(), "only Main, cli/ and ui/ may reference tour/: $v")
    }

    /**
     * Files that write to disk without [llm.slop.liquidlsd.utils.AtomicFile], each reviewed: a user's file must never be left half written.
     * A new entry needs a reason (an image, a log, an export the user named, or something extracted again at the next start).
     */
    private val directWriters = setOf(
        "Main.kt", "TourRunner.kt", "FileSystemManager.kt", "AppPreferencesStore.kt", "DocManager.kt", "MidiPreferencesPanel.kt",
        "VisualSourceRegistry.kt", "FactoryContent.kt", "NativeLibraryLoader.kt", "AtomicFile.kt"
    )

    @Test
    fun userFilesAreWrittenThroughAtomicFile() {
        val direct = Regex("""\.writeText\(|\.writeBytes\(|\.outputStream\(\)|FileOutputStream\(""")
        val v = root.walkTopDown().filter { it.isFile && it.extension == "kt" && it.name !in directWriters }
            .filter { direct.containsMatchIn(it.readText()) }.map { it.path }.toList()
        assertTrue(v.isEmpty(), "write through AtomicFile, or add the file to directWriters with a reason: $v")
    }

    /**
     * File name -> reason, for the existing midi -> control references. These are the dispatch plumbing
     * (command registry, controller runtime, knob/nav surfaces) that `MidiMappingManager` hosts and the
     * output-port sink; control -> midi also exists, so a full split means moving them. New files may not add to it.
     */
    private val midiControlAllowed = mapOf(
        "MidiMappingManager.kt" to "hosts CommandRegistry/ControllerManager and builds CommandContext",
        "MidiOutputPorts.kt" to "implements control.MidiSink and uses CcQueue"
    )

    @Test
    fun midiControlDependenciesAreOnlyTheKnownOnes() {
        val v = File(root, "midi").walkTopDown().filter { it.isFile && it.extension == "kt" }
            .filter { it.name !in midiControlAllowed }
            .filter { f -> f.readLines().any { it.trim().startsWith("import llm.slop.liquidlsd.control") || "llm.slop.liquidlsd.control." in it } }
            .map { it.path }.toList()
        assertTrue(v.isEmpty(), "midi/ must not reference control/ outside $midiControlAllowed: $v")
    }

    @Test
    fun midiDoesNotUseControllerProfileStorage() {
        val storage = listOf("ControllerProfileStore", "ProfileBindingEdit", "ControllerProfile\\b", "UserJson").map { Regex(it) }
        val v = File(root, "midi").walkTopDown().filter { it.isFile && it.extension == "kt" }
            .filter { f -> f.readLines().any { line -> storage.any { it.containsMatchIn(line) } } }
            .map { it.path }.toList()
        assertTrue(v.isEmpty(), "midi/ must reach controller profiles through ProfileLearner, not the store: $v")
    }

    /**
     * File name -> reason, for midi/ references to rendering/. `MidiMappingManager` resolves learned-binding
     * paths through `ParameterResolver.findParameterByPath(Mixer, ...)` and takes the `Mixer` from Main;
     * cutting it needs a parameter-lookup seam on Mixer. New files may not add to it.
     */
    private val midiRenderingAllowed = mapOf(
        "MidiMappingManager.kt" to "takes rendering.Mixer to resolve learned parameter paths"
    )

    @Test
    fun midiDoesNotDependOnRendering() {
        val v = File(root, "midi").walkTopDown().filter { it.isFile && it.extension == "kt" }
            .filter { it.name !in midiRenderingAllowed }
            .filter { f -> f.readLines().any { "llm.slop.liquidlsd.rendering" in it } }
            .map { it.path }.toList()
        assertTrue(v.isEmpty(), "midi/ must not reference rendering/ outside $midiRenderingAllowed: $v")
    }

    @Test
    fun midiRenderingReferencesAreOnlyTheMixer() {
        val refs = File(root, "midi/MidiMappingManager.kt").readLines()
            .flatMap { Regex("""llm\.slop\.liquidlsd\.rendering\.[\w.]+""").findAll(it).map { m -> m.value }.toList() }
            .toSet()
        assertEquals(setOf("llm.slop.liquidlsd.rendering.Mixer"), refs, "MidiMappingManager may reference only rendering.Mixer")
    }

    @Test
    fun controlDoesNotDependOnRendering() {
        val v = File(root, "control").walkTopDown().filter { it.isFile && it.extension == "kt" }
            .filter { f -> f.readLines().any { "llm.slop.liquidlsd.rendering" in it } }
            .map { it.path }.toList()
        assertTrue(v.isEmpty(), "control/ must reach the mixer through CrossfadeControl, not rendering/: $v")
    }
}
