package llm.slop.liquidlsd.presets

import io.mockk.every
import io.mockk.mockk
import llm.slop.liquidlsd.parameters.CvModulator
import llm.slop.liquidlsd.parameters.ModulatableParameter
import llm.slop.liquidlsd.rendering.Deck
import llm.slop.liquidlsd.rendering.DeckMorphController
import llm.slop.liquidlsd.rendering.Mixer
import llm.slop.liquidlsd.ui.FileSystemManager
import java.io.File
import java.nio.file.Files
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShowFilesTest {
    private val dir: File = Files.createTempDirectory("lsd-show").toFile()
    private val realRoot = ShowFiles.rootFor

    private fun preset(name: String) = File(dir, "$name.lsd").apply { writeText("{}") }
    private fun trigger() = ModulatableParameter(0f, minClamp = 0f, maxClamp = 1f, isRandomizeDisabled = true)
    private fun lfo(beats: Float) = CvModulator(sourceId = "lfo", depth = 0.5f, dcOffset = 0.5f, subdivision = beats)
    private fun flushIo() = PresetManager.presetIoExecutor.submit {}.get()

    private val mixer: Mixer = mockk<Mixer>(relaxed = true).also { m ->
        val params = List(15) { trigger() }
        every { m.randDeckA } returns params[0]; every { m.randDeckB } returns params[1]; every { m.randDeckBG } returns params[2]
        every { m.randDeckPV } returns params[3]; every { m.randAll } returns params[4]
        every { m.queuePrev } returns params[5]; every { m.queueNext } returns params[6]
        every { m.bgQueuePrev } returns params[7]; every { m.bgQueueNext } returns params[8]
        every { m.transQueuePrev } returns params[9]; every { m.transQueueNext } returns params[10]
        every { m.fxQueuePrev } returns params[11]; every { m.fxQueueNext } returns params[12]
        every { m.fxBgQueuePrev } returns params[13]; every { m.fxBgQueueNext } returns params[14]
        val fade = ModulatableParameter(5f, minClamp = 0.1f, maxClamp = 30f)
        every { m.xfadeSpeed } returns fade
        val deck = mockk<Deck>(relaxed = true)
        val morph = DeckMorphController { emptyList() }
        every { deck.morphController } returns morph
        every { m.deckA } returns deck; every { m.deckB } returns deck; every { m.deckBG } returns deck; every { m.deckPV } returns deck
        every { m.morphControllerAll } returns morph
    }

    private fun clearQueues() {
        ShowSets.recall(SetDto()) { false }
        PlayQueueManager.isAutoVJEnabled = false
        BgQueueManager.isAutoBGEnabled = false
        TransitionQueueManager.isAutoAdvanceEnabled = true
        FXQueueManager.isAutoEnabled = false
        FXBgQueueManager.isAutoEnabled = false
    }

    @BeforeTest
    fun setUp() {
        ShowFiles.rootFor = { File(dir, it.name.lowercase()).apply { mkdirs() } }
        clearQueues()
    }

    @AfterTest
    fun tearDown() {
        flushIo()
        ShowFiles.restoreLoaded(null, null)
        flushIo()
        ShowFiles.drainOnGlThread(mixer)
        ShowFiles.undoSink = null
        ShowFiles.rootFor = realRoot
        clearQueues()
        dir.deleteRecursively()
    }

    private fun fillQueues() {
        PlayQueueManager.restoreSnapshot(listOf(preset("a1"), preset("a2")), 1, setOf(1), listOf(0))
        BgQueueManager.restoreSnapshot(listOf(preset("b1")), 0, emptySet(), emptyList())
        FXQueueManager.restoreSaved(listOf(preset("f1")), 0, repeat = true, shuffle = false)
        FXBgQueueManager.restoreSaved(listOf(preset("g1")), 0, repeat = false, shuffle = true)
        TransitionQueueManager.restoreSaved(listOf(File("film_burn")), 0, repeat = true, shuffle = false)
    }

    private fun names() = listOf(PlayQueueManager.queue, FXQueueManager.queue, BgQueueManager.queue, FXBgQueueManager.queue, TransitionQueueManager.queue)
        .map { q -> q.map { it.nameWithoutExtension } }

    @Test
    fun aSetBringsBackAllFiveQueuesNotStarted() {
        fillQueues()
        val before = names()
        val dto = ShowFiles.decode(ShowKind.SET, ShowFiles.encode(ShowSets.capture())) as SetDto
        clearQueues()
        assertTrue(ShowSets.recall(dto) { it == "film_burn" }.isEmpty())
        assertEquals(before, names())
        assertEquals(listOf(-1, -1, -1, -1, -1), listOf(PlayQueueManager.activeIndex, BgQueueManager.activeIndex, FXQueueManager.activeIndex,
            FXBgQueueManager.activeIndex, TransitionQueueManager.activeIndex))
        assertTrue(FXQueueManager.isRepeatEnabled && FXBgQueueManager.isShuffleEnabled && TransitionQueueManager.isRepeatEnabled)
        assertEquals(dto, ShowSets.capture())
    }

    @Test
    fun aSetKeepsAStagedDeckAndAutoAndReportsMissingFiles() {
        PlayQueueManager.isAutoVJEnabled = true
        PlayQueueManager.stagedDeckA = true
        try {
            val gone = File(dir, "gone.lsd").absolutePath
            assertEquals(listOf(gone), ShowSets.recall(SetDto(ab = SetQueueDto(listOf(gone)))) { false })
            assertTrue(PlayQueueManager.queue.isEmpty())
            assertTrue(PlayQueueManager.stagedDeckA && PlayQueueManager.isAutoVJEnabled)
        } finally {
            PlayQueueManager.stagedDeckA = false
        }
    }

    @Test
    fun undoOfASetPutsTheOldQueuesBackWhereTheyWere() {
        fillQueues()
        val before = names()
        var undo: (() -> Unit)? = null
        ShowFiles.undoSink = { undo = it }
        ShowFiles.fileFor(ShowKind.SET, "empty").writeText(ShowFiles.encode(SetDto()))
        ShowFiles.load(ShowKind.SET, "empty"); flushIo()
        assertEquals(before, names(), "nothing changes until Thread 0 applies it")
        ShowFiles.drainOnGlThread(mixer)
        assertEquals("empty", ShowFiles.loaded(ShowKind.SET))
        assertTrue(names().all { it.isEmpty() })
        undo!!()
        assertEquals(before, names())
        assertEquals(1, PlayQueueManager.activeIndex)
        assertEquals(setOf(1), PlayQueueManager.playedIndices.toSet())
        assertNull(ShowFiles.loaded(ShowKind.SET))
    }

    @Test
    fun aStyleCarriesTriggersAutoAndFadeButNothingMidi() {
        mixer.randDeckA.modulators.add(lfo(16f))
        mixer.randDeckA.modulators.add(CvModulator(sourceId = "midi_cc_0_20"))
        mixer.randDeckA.mappedMidiId = "cc1"
        mixer.randDeckB.baseValue = 0.7f // a hand-held position, not a Style
        mixer.xfadeSpeed.baseValue = 12f
        PlayQueueManager.isAutoVJEnabled = true
        val dto = ShowStyles.capture(mixer)
        assertEquals(setOf("randDeckA"), dto.triggers.keys)
        assertEquals(listOf("lfo"), dto.triggers.getValue("randDeckA").modulators.map { it.sourceId })
        assertEquals(dto, ShowFiles.decode(ShowKind.STYLE, ShowFiles.encode(dto)))

        // Another Style: its modulation replaces ours, the learned control and its modulator stay.
        ShowStyles.recall(mixer, StyleDto(crossfadeTime = StyleTriggerDto(0.1f)))
        assertEquals(listOf("midi_cc_0_20"), mixer.randDeckA.modulators.map { it.sourceId })
        assertEquals("cc1", mixer.randDeckA.mappedMidiId)
        assertEquals(0.1f, mixer.xfadeSpeed.baseValue)
        assertFalse(PlayQueueManager.isAutoVJEnabled)

        ShowStyles.recall(mixer, dto)
        assertEquals(listOf("lfo", "midi_cc_0_20"), mixer.randDeckA.modulators.map { it.sourceId })
        assertEquals(dto, ShowStyles.capture(mixer))
    }

    @Test
    fun aRecalledMorphHoldsThePictureUntilItsWaveReachesAnEnd() {
        val zoom = ModulatableParameter(0.5f, minClamp = 0f, maxClamp = 1f).apply { randomizeBase = true; baseMin = 0f; baseMax = 1f }
        val morph = DeckMorphController { listOf(zoom) }
        val random = trigger().apply { modulators.add(lfo(16f)) }
        for (i in 0..60) morph.update(abs((i / 20f) % 2f - 1f)) // old ends from an earlier look
        zoom.baseValue = 0.31f // the picture now
        ShowStyles.holdUntilNextWave(morph, random)
        // Recalled mid-wave: up to the end, nothing moves ...
        for (i in 0..20) { morph.update(0.5f + i * 0.025f); assertEquals(0.31f, zoom.baseValue, 1e-5f) }
        // ... then it glides to a new target without a jump.
        var last = zoom.baseValue
        var moved = false
        for (i in 1..40) {
            morph.update(1f - i * 0.025f)
            assertTrue(abs(zoom.baseValue - last) < 0.05f)
            if (zoom.baseValue != 0.31f) moved = true
            last = zoom.baseValue
        }
        assertTrue(moved)
    }

    @Test
    fun savingMakesItTheLoadedOneAndAChangeMarksIt() {
        fillQueues()
        ShowFiles.save(ShowKind.SET, "Friday", mixer); flushIo(); ShowFiles.drainOnGlThread(mixer)
        assertEquals("Friday", ShowFiles.loaded(ShowKind.SET))
        assertEquals(listOf("Friday"), ShowFiles.names(ShowKind.SET))
        assertFalse(ShowFiles.isDirty(ShowKind.SET, mixer, nowMs = 10_000))
        PlayQueueManager.restoreSnapshot(emptyList(), -1, emptySet(), emptyList())
        assertFalse(ShowFiles.isDirty(ShowKind.SET, mixer, nowMs = 10_100), "checked twice a second at most")
        assertTrue(ShowFiles.isDirty(ShowKind.SET, mixer, nowMs = 10_600))
    }

    @Test
    fun renamedAndDeletedPresetsAreFollowedInEverySet() {
        val old = preset("old"); val other = preset("other")
        val file = ShowFiles.fileFor(ShowKind.SET, "s")
        file.writeText(ShowFiles.encode(SetDto(ab = SetQueueDto(listOf(old, other).map(SessionSerializer::serializeSessionPath)))))
        assertEquals(listOf("s"), ShowFiles.setsUsing(setOf(old.absolutePath)))
        val new = File(dir, "new.lsd")
        ShowFiles.relocateItems(mapOf(old.absolutePath to new.absolutePath)); flushIo()
        assertTrue(ShowFiles.setsUsing(setOf(old.absolutePath)).isEmpty())
        assertEquals(listOf("s"), ShowFiles.setsUsing(setOf(new.absolutePath)))
        ShowFiles.forgetItems(setOf(new.absolutePath)); flushIo()
        assertEquals(1, (ShowFiles.decode(ShowKind.SET, file.readText()) as SetDto).ab.items.size)
    }

    @Test
    fun stepsWrapAndQuickOnesAddUp() {
        assertNull(ShowFiles.stepTarget(emptyList(), null, 1))
        assertEquals("a", ShowFiles.stepTarget(listOf("a", "b", "c"), null, 1))
        assertEquals("c", ShowFiles.stepTarget(listOf("a", "b", "c"), "a", -1))
        for (n in listOf("a", "b", "c")) ShowFiles.fileFor(ShowKind.SET, n).writeText(ShowFiles.encode(SetDto()))
        ShowFiles.step(ShowKind.SET, 1); ShowFiles.step(ShowKind.SET, 1); flushIo(); ShowFiles.drainOnGlThread(mixer)
        assertEquals("b", ShowFiles.loaded(ShowKind.SET))
    }

    @Test
    fun anUnreadableFileChangesNothing() {
        fillQueues()
        val before = names()
        ShowFiles.fileFor(ShowKind.SET, "bad").writeText("not json")
        ShowFiles.load(ShowKind.SET, "bad"); flushIo(); ShowFiles.drainOnGlThread(mixer)
        assertEquals(before, names())
        assertNull(ShowFiles.loaded(ShowKind.SET))
    }

    @Test
    fun factoryStylesLoadAndMatchWhatTheyApply() {
        val files = File("defaults/styles").listFiles()!!
        assertEquals(setOf("Hard Cuts", "4-Bar Morphs", "Slow Drift", "Hands On"), files.map { it.nameWithoutExtension }.toSet())
        val known = ShowStyles.triggers(mixer).map { it.first }.toSet()
        for (f in files) {
            val dto = ShowFiles.decode(ShowKind.STYLE, f.readText()) as StyleDto
            assertTrue(known.containsAll(dto.triggers.keys), f.name)
            ShowStyles.recall(mixer, dto)
            assertEquals(dto, ShowStyles.capture(mixer), "${f.name} would show as changed right after loading")
        }
        assertTrue(FileSystemManager.isManagedAssetPath(File("library/styles/x.lsdstyle")))
    }
}
