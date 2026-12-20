package llm.slop.liquidlsd.presets

import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.verify
import kotlinx.serialization.json.Json
import llm.slop.liquidlsd.models.DeckPresetDto
import llm.slop.liquidlsd.models.ParameterDto
import llm.slop.liquidlsd.models.applyDto
import llm.slop.liquidlsd.models.toDto
import llm.slop.liquidlsd.parameters.ModulatableParameter
import llm.slop.liquidlsd.rendering.Deck
import llm.slop.liquidlsd.rendering.DynamicVisualSource
import llm.slop.liquidlsd.rendering.Mandala
import llm.slop.liquidlsd.rendering.Mixer
import llm.slop.liquidlsd.rendering.VisualSource
import llm.slop.liquidlsd.rendering.VisualSourceRegistry
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PresetDirtyLoadingTest {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    /** Tracked fixture in src/test/resources, so tests don't depend on the user's local library/presets. */
    private fun testPresetText(): String =
        checkNotNull(javaClass.getResourceAsStream("/presets/test_preset_a.lsd")) { "missing test fixture" }
            .bufferedReader().use { it.readText() }

    @BeforeTest
    fun setup() {
        mockkStatic("llm.slop.liquidlsd.models.PresetModelsKt")
        DeckSlot.values().forEach { PresetManager.clearActive(it) }
        VisualSourceRegistry.availableSources.clear()
    }

    @AfterTest
    fun tearDown() {
        VisualSourceRegistry.availableSources.clear()
    }

    // --- Preset Decoding & Sanitization Tests ---

    @Test
    fun testAllPresetFilesDecodeSuccessfully() {
        // The shipped presets: library/presets is the user's own folder and is absent in a clean checkout.
        val presetsDir = File("defaults/presets/garden/curated")
        val files = presetsDir.listFiles { f -> f.extension == "lsd" } ?: emptyArray()
        assertTrue(files.isNotEmpty(), "Preset library should not be empty")

        for (file in files) {
            val content = file.readText()
            val dto = json.decodeFromString<DeckPresetDto>(content)
            assertTrue(dto.visualSourceType.isNotBlank(), "Preset ${file.name} must have a valid visualSourceType")
        }
    }

    @Test
    fun testSanitizePresetDtoFillsMissingAndStripsLegacy() {
        val rawLegacyDto = DeckPresetDto(
            name = "legacy_test",
            visualSourceType = "mandala",
            parameters = mapOf(
                "Thickness" to ParameterDto(0.5f, 0.0f, 1.0f, false, emptyList()),
                "ObsoleteKey" to ParameterDto(1.0f, 0.0f, 1.0f, false, emptyList())
            ),
            globalAlpha = null
        )

        val (sanitized, wasMigrated) = PresetMigrator.sanitizePresetDto(rawLegacyDto)
        assertTrue(wasMigrated, "Legacy preset must be flagged as migrated")
        assertFalse(sanitized.parameters.containsKey("ObsoleteKey"), "Obsolete keys must be removed")
        assertTrue(sanitized.parameters.containsKey("L1"), "Missing L1 parameter must be populated")
        assertTrue(sanitized.parameters.containsKey("L2"), "Missing L2 parameter must be populated")
        assertEquals(0.5f, sanitized.parameters["Thickness"]?.baseValue, "Existing parameter values must be preserved")
        assertEquals(1.0f, sanitized.globalAlpha?.baseValue, "Default globalAlpha must be populated")
    }

    @Test
    fun testSanitizePresetDtoDoesNotModifyCleanPreset() {
        val rawDto = json.decodeFromString<DeckPresetDto>(testPresetText())
        val (cleanDto, _) = PresetMigrator.sanitizePresetDto(rawDto)
        val (_, wasMigrated) = PresetMigrator.sanitizePresetDto(cleanDto)
        assertFalse(wasMigrated, "Clean preset should not trigger migration")
    }

    @Test
    fun testViewParametersSerializationBackwardCompatibility() {
        val jsonStr = """
            {
                "version": 1,
                "name": "Legacy Preset",
                "visualSourceType": "chladni",
                "parameters": {},
                "feedbackParameters": {}
            }
        """.trimIndent()

        val dto = json.decodeFromString<DeckPresetDto>(jsonStr)
        assertEquals(0, dto.viewParameters.size, "viewParameters must default to emptyMap when not present in JSON")
    }

    // --- Dirty State & Modification Tracking Tests ---

    @Test
    fun testApplyPresetSetsCleanCachedDto() {
        val mixer = mockk<Mixer>(relaxed = true)
        val deckA = mockk<Deck>(relaxed = true)
        every { mixer.deckA } returns deckA

        val morphParam = ModulatableParameter(0.0f)
        val globalAlphaParam = ModulatableParameter(1.0f)

        val dynSource = mockk<DynamicVisualSource>(relaxed = true)
        val sourceParams = linkedMapOf("Petals" to morphParam)
        every { dynSource.id } returns "mandala"
        every { dynSource.parameters } returns sourceParams
        every { dynSource.globalAlpha } returns globalAlphaParam

        every { deckA.source } returns dynSource
        VisualSourceRegistry.availableSources.add(dynSource)

        val presetDto = json.decodeFromString<DeckPresetDto>(testPresetText())

        // Load preset through queue
        DeckOps.postLoaded(DeckSlot.A, presetDto)
        DeckOps.drainOnGlThread(mixer)

        // Ensure active preset and cached DTO are updated cleanly
        assertEquals("test_preset_a", PresetManager.activePresetA)
        assertFalse(PresetManager.isDeckDirty(deckA, mixer), "Deck should NOT be dirty immediately after applying test_preset_a preset")
    }

    @Test
    fun testModifyingParameterTripsDirtyState() {
        val mixer = mockk<Mixer>(relaxed = true)
        val deckA = mockk<Deck>(relaxed = true)
        every { mixer.deckA } returns deckA

        val morphParam = ModulatableParameter(0.0f)
        val dynSource = mockk<DynamicVisualSource>(relaxed = true)
        val sourceParams = linkedMapOf("Petals" to morphParam)
        every { dynSource.id } returns "mandala"
        every { dynSource.parameters } returns sourceParams
        every { dynSource.globalAlpha } returns ModulatableParameter(0.0f)

        every { deckA.source } returns dynSource
        VisualSourceRegistry.availableSources.add(dynSource)

        val presetDto = json.decodeFromString<DeckPresetDto>(testPresetText())

        DeckOps.postLoaded(DeckSlot.A, presetDto)
        DeckOps.drainOnGlThread(mixer)

        assertFalse(PresetManager.isDeckDirty(deckA, mixer), "Deck should be clean initially")

        // Modify parameter
        morphParam.baseValue = 0.75f
        assertTrue(PresetManager.isDeckDirty(deckA, mixer), "Deck MUST be dirty after modifying a static baseValue")
    }

    @Test
    fun testRangeDirtyStateAndParameterEquals() {
        // Static parameter (randomizeBase = false): baseValue edits MUST trigger dirty state
        val staticInitial = ParameterDto(0.5f, 0.1f, 0.9f, false, emptyList())
        val staticOther = ParameterDto(0.7f, 0.1f, 0.9f, false, emptyList())
        assertNotEquals(staticInitial, staticOther)

        // Randomized parameter (randomizeBase = true): baseValue differences are ignored
        val randomInitial = ParameterDto(0.5f, 0.1f, 0.9f, true, emptyList())
        val randomOther = ParameterDto(0.7f, 0.1f, 0.9f, true, emptyList())
        assertEquals(randomInitial, randomOther)

        val mixer = mockk<Mixer>()
        val deck = mockk<Deck>()
        every { mixer.deckA } returns deck
        every { mixer.deckB } returns mockk()

        val globalAlpha = ParameterDto(1f, 0f, 1f, false, emptyList())

        val cachedDeckDto = DeckPresetDto(
            name = "Test",
            visualSourceType = "Mandala",
            parameters = mapOf("Lobes" to staticInitial),
            globalAlpha = globalAlpha
        )

        PresetManager.setActive(DeckSlot.A, "Test", cachedDeckDto)

        val currentDeckDto = DeckPresetDto(
            name = "Test",
            visualSourceType = "Mandala",
            parameters = mapOf("Lobes" to staticOther),
            globalAlpha = globalAlpha
        )

        every { deck.toDto(any(), any()) } returns currentDeckDto

        // Should BE dirty because slider baseValue changed on a static parameter
        assertTrue(PresetManager.isDeckDirty(deck, mixer))
    }

    // --- Deck State Operations (Empty / Reset / Sync) ---

    @Test
    fun testEmptyDeckDtoApplyResetsSourceToMandala() {
        val masterMandala = mockk<Mandala>(relaxed = true)
        every { masterMandala.id } returns "mandala"

        val deck = mockk<Deck>(relaxed = true)
        every { masterMandala.clone() } returns masterMandala
        VisualSourceRegistry.availableSources.add(masterMandala)

        var assignedSource: VisualSource? = null
        every { deck.source = any() } answers { assignedSource = firstArg() }
        every { deck.source } answers { assignedSource ?: masterMandala }

        val emptyDto = DeckPresetDto(
            name = "Empty",
            visualSourceType = "kifs",
            parameters = emptyMap(),
            globalAlpha = ParameterDto(1f, 0f, 1f, false, emptyList()),
            isEmpty = true
        )

        deck.applyDto(emptyDto)

        verify { deck.reset() }
        assertEquals("mandala", (deck.source as? Mandala)?.id)
    }

    @Test
    fun testStartEmptyResetsAllDecksAndActivePresets() {
        val mixer = mockk<Mixer>(relaxed = true)
        val deckA = mockk<Deck>(relaxed = true)
        val deckB = mockk<Deck>(relaxed = true)
        val deckBG = mockk<Deck>(relaxed = true)
        val deckPV = mockk<Deck>(relaxed = true)

        every { mixer.deckA } returns deckA
        every { mixer.deckB } returns deckB
        every { mixer.deckBG } returns deckBG
        every { mixer.deckPV } returns deckPV

        PresetManager.setActive(DeckSlot.A, "SomePresetA", null)
        PresetManager.setActive(DeckSlot.B, "SomePresetB", null)
        PresetManager.setActive(DeckSlot.BG, "SomePresetBG", null)
        PresetManager.setActive(DeckSlot.PV, "SomePresetPV", null)

        PresetManager.startEmpty(mixer)

        verify { deckA.reset() }
        verify { deckB.reset() }
        verify { deckBG.reset() }
        verify { deckPV.reset() }
        assertNull(PresetManager.activePresetA)
        assertNull(PresetManager.activePresetB)
        assertNull(PresetManager.activePresetBG)
        assertNull(PresetManager.activePresetPV)
    }

    @Test
    fun testSyncQueueTriggerPrevValuesPreventsFalseTriggerOnStartup() {
        val mixer = mockk<Mixer>(relaxed = true)
        val queueNextParam = ModulatableParameter(0.8f, minClamp = 0f, maxClamp = 1f)
        val queuePrevParam = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        val bgQueueNextParam = ModulatableParameter(0.8f, minClamp = 0f, maxClamp = 1f)
        val bgQueuePrevParam = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        val transQueueNextParam = ModulatableParameter(0.8f, minClamp = 0f, maxClamp = 1f)
        val transQueuePrevParam = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        val tapTempoParam = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)

        every { mixer.queueNext } returns queueNextParam
        every { mixer.queuePrev } returns queuePrevParam
        every { mixer.bgQueueNext } returns bgQueueNextParam
        every { mixer.bgQueuePrev } returns bgQueuePrevParam
        every { mixer.transQueueNext } returns transQueueNextParam
        every { mixer.transQueuePrev } returns transQueuePrevParam
        every { mixer.fxQueueNext } returns ModulatableParameter(0.8f, minClamp = 0f, maxClamp = 1f)
        every { mixer.fxQueuePrev } returns ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        every { mixer.fxBgQueueNext } returns ModulatableParameter(0.8f, minClamp = 0f, maxClamp = 1f)
        every { mixer.fxBgQueuePrev } returns ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        every { mixer.tapTempo } returns tapTempoParam
        every { mixer.setPrev } returns ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        every { mixer.setNext } returns ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        every { mixer.stylePrev } returns ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        every { mixer.styleNext } returns ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        every { mixer.syncQueueTriggerPrevValues() } answers { callOriginal() }
        every { mixer.pollQueueAdvance() } answers { callOriginal() }
        every { mixer.pollBgQueueAdvance() } answers { callOriginal() }
        every { mixer.pollTransQueueAdvance() } answers { callOriginal() }

        mixer.syncQueueTriggerPrevValues()

        val delta = mixer.pollQueueAdvance()
        assertEquals(0, delta, "pollQueueAdvance must return 0 after syncQueueTriggerPrevValues on session load")
        assertEquals(0f, mixer.queueNext.baseValue, "baseValue should be reset to 0f after polling")

        val bgDelta = mixer.pollBgQueueAdvance()
        assertEquals(0, bgDelta, "pollBgQueueAdvance must return 0 after syncQueueTriggerPrevValues on session load")
        assertEquals(0f, mixer.bgQueueNext.baseValue, "baseValue should be reset to 0f after polling")

        val transDelta = mixer.pollTransQueueAdvance()
        assertEquals(0, transDelta, "pollTransQueueAdvance must return 0 after syncQueueTriggerPrevValues on session load")
        assertEquals(0f, mixer.transQueueNext.baseValue, "baseValue should be reset to 0f after polling")
    }

    /** A MIDI or OSC press on Style Next steps once, however long it is held. */
    @Test
    fun testStylePressStepsOnce() {
        val mixer = mockk<Mixer>(relaxed = true)
        val next = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        val prev = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        every { mixer.styleNext } returns next
        every { mixer.stylePrev } returns prev
        every { mixer.pollStyleStep() } answers { callOriginal() }
        assertEquals(0, mixer.pollStyleStep())
        next.baseValue = 1f
        assertEquals(1, mixer.pollStyleStep())
        assertEquals(0f, next.baseValue)
        next.evaluate(); prev.evaluate()
        assertEquals(0, mixer.pollStyleStep())
    }

    /** A MIDI/OSC press writes baseValue before the frame's evaluate(); the next poll must still see it, once. */
    @Test
    fun testQueueTriggerPressSetBeforeEvaluateStillSteps() {
        val mixer = mockk<Mixer>(relaxed = true)
        val next = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        val prev = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        every { mixer.fxQueueNext } returns next
        every { mixer.fxQueuePrev } returns prev
        every { mixer.pollFxQueueAdvance() } answers { callOriginal() }
        next.evaluate(); prev.evaluate()
        assertEquals(0, mixer.pollFxQueueAdvance())

        next.baseValue = 1f // MIDI CC 127 on a mapped "A/B FX Queue Next", not evaluated yet
        assertEquals(1, mixer.pollFxQueueAdvance(), "a press set before evaluate() steps the queue")
        assertEquals(0f, next.baseValue, "the poll clears the press")
        next.evaluate()
        assertEquals(0, mixer.pollFxQueueAdvance(), "one press steps once")

        prev.baseValue = 1f
        assertEquals(-1, mixer.pollFxQueueAdvance(), "Prev works the same way")
    }

    /** With Auto-VJ / Auto BG off, modulation must not step the A/B or BG queue, but a MIDI/OSC press (the base) still does. */
    @Test
    fun testQueuePressStepsWithAutoOffButModulationDoesNot() {
        val mixer = mockk<Mixer>(relaxed = true)
        val next = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        val prev = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        every { mixer.queueNext } returns next
        every { mixer.queuePrev } returns prev
        every { mixer.bgQueueNext } returns next
        every { mixer.bgQueuePrev } returns prev
        every { mixer.pollQueueAdvance(any()) } answers { callOriginal() }
        every { mixer.pollBgQueueAdvance(any()) } answers { callOriginal() }
        next.evaluate(); prev.evaluate()
        assertEquals(0, mixer.pollQueueAdvance(cvDrives = false))

        next.baseValue = 1f // MIDI CC 127 learned on the Clock row's A/B Queue Next, Auto-VJ off
        assertEquals(1, mixer.pollQueueAdvance(cvDrives = false), "a press steps the queue with Auto-VJ off")
        next.evaluate()
        assertEquals(0, mixer.pollQueueAdvance(cvDrives = false), "one press steps once")

        // A rising level with no press (modulation sets value, not the base) is ignored while Auto is off.
        val noPress = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        every { mixer.bgQueueNext } returns noPress
        noPress.evaluate(); assertEquals(0, mixer.pollBgQueueAdvance(cvDrives = false))
        noPress.value = 1f
        assertEquals(0, mixer.pollBgQueueAdvance(cvDrives = false), "modulation alone does not step with Auto BG off")
        noPress.value = 0f; mixer.pollBgQueueAdvance(cvDrives = true)
        noPress.value = 1f
        assertEquals(1, mixer.pollBgQueueAdvance(cvDrives = true), "with Auto on it does")
    }

    /** The FX queues follow their own Auto the same way. */
    @Test
    fun testFxQueueModulationStepsOnlyWithAutoOn() {
        val mixer = mockk<Mixer>(relaxed = true)
        val next = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        val prev = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f)
        every { mixer.fxQueueNext } returns next
        every { mixer.fxQueuePrev } returns prev
        every { mixer.pollFxQueueAdvance(any()) } answers { callOriginal() }
        next.evaluate(); prev.evaluate(); mixer.pollFxQueueAdvance(cvDrives = false)
        next.value = 1f
        assertEquals(0, mixer.pollFxQueueAdvance(cvDrives = false), "modulation alone does not step with Auto off")
        next.value = 0f; mixer.pollFxQueueAdvance(cvDrives = true)
        next.value = 1f
        assertEquals(1, mixer.pollFxQueueAdvance(cvDrives = true), "with Auto on it does")
        next.evaluate(); mixer.pollFxQueueAdvance(cvDrives = false)
        next.baseValue = 1f
        assertEquals(1, mixer.pollFxQueueAdvance(cvDrives = false), "a press steps with Auto off")
    }
}
