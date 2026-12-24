package llm.slop.liquidlsd.osc

import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll
import llm.slop.liquidlsd.macro.MacroBank
import llm.slop.liquidlsd.macro.MacroEngine
import llm.slop.liquidlsd.parameters.ModulatableParameter
import llm.slop.liquidlsd.rendering.Mixer
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OscMappingManagerTest {

    private fun mockMixerWithParams(vararg params: Pair<String, ModulatableParameter>): Mixer {
        val mixer = mockk<Mixer>(relaxed = true)
        every { mixer.getParameterPaths(any()) } returns params.toList()
        return mixer
    }

    @BeforeTest
    fun setUp() {
        OscMappingManager.loadProfile("osc_mapping_manager_test")
        OscMappingManager.clearAllMappings()
        MacroEngine.registerBank(MacroEngine.DECK_A, MacroBank())
        OscLearnState.cancelLearn()
    }

    @AfterTest
    fun tearDown() {
        OscMappingManager.clearAllMappings()
        OscMappingManager.saveActiveProfile()
        OscMappingManager.deleteProfile("osc_mapping_manager_test")
        OscMappingManager.loadProfile("default")
        MacroEngine.registerBank(MacroEngine.DECK_A, MacroBank())
        OscLearnState.cancelLearn()
        unmockkAll()
    }

    // --- Profile & path security ---

    @Test
    fun testSanitiseOscProfileNameRejectsPathTraversal() {
        assertFailsWith<IllegalArgumentException> { sanitiseOscProfileName("../external/profile") }
        assertFailsWith<IllegalArgumentException> { sanitiseOscProfileName(" ../ ") }
        assertFailsWith<IllegalArgumentException> { sanitiseOscProfileName("Live Set 01") }
        assertEquals("Live_Set_01", sanitiseOscProfileName("Live_Set_01"))
    }

    @Test
    fun testOscProfileFileStaysUnderOscDirectory() {
        val oscDir = createTempDirectory().toFile()
        val threw = runCatching { oscProfileFile(oscDir, "../outside") }.isFailure
        assertTrue(threw)
    }

    @Test
    fun testAddUpdateRemoveMapping() {
        assertFalse(OscMappingManager.hasMapping("/1/fader1"))

        OscMappingManager.addMapping("/1/fader1", OscControlMapping(parameterPath = "Deck A/zoom", minVal = 0f, maxVal = 2f))
        assertTrue(OscMappingManager.hasMapping("/1/fader1"))
        assertEquals("Deck A/zoom", OscMappingManager.getMappingForAddress("/1/fader1")?.parameterPath)

        OscMappingManager.updateMapping("/1/fader1", OscControlMapping(parameterPath = "Deck A/zoom", minVal = 0f, maxVal = 4f))
        assertEquals(4f, OscMappingManager.getMappingForAddress("/1/fader1")?.maxVal)

        OscMappingManager.removeMapping("/1/fader1")
        assertFalse(OscMappingManager.hasMapping("/1/fader1"))
    }

    // --- Parameter dispatch shaping ---

    @Test
    fun testOnOscMessageDispatchesToMappedParameterWithMinMaxScaling() {
        val param = ModulatableParameter(0f, minClamp = 0f, maxClamp = 10f)
        val mixer = mockMixerWithParams("Test/param" to param)

        OscMappingManager.addMapping("/1/fader1", OscControlMapping(parameterPath = "Test/param", minVal = 0f, maxVal = 10f))
        OscMappingManager.onOscMessage(OscMessage("/1/fader1", listOf(0.5f)), mixer)

        assertEquals(5.0f, param.baseValue, absoluteTolerance = 1e-4f)
    }

    @Test
    fun testOnOscMessageRemapsNonNormalizedInputRange() {
        val param = ModulatableParameter(0f, minClamp = 0f, maxClamp = 10f)
        val mixer = mockMixerWithParams("Test/param" to param)

        // A MIDI-CC-style controller sending 0..127 instead of 0..1.
        OscMappingManager.addMapping(
            "/1/fader1",
            OscControlMapping(parameterPath = "Test/param", minVal = 0f, maxVal = 10f, inputMin = 0f, inputMax = 127f)
        )
        OscMappingManager.onOscMessage(OscMessage("/1/fader1", listOf(63.5f)), mixer)

        assertEquals(5.0f, param.baseValue, absoluteTolerance = 1e-2f)
    }

    @Test
    fun testOnOscMessageClampsInputRangeOutliersInsteadOfOverflowing() {
        val param = ModulatableParameter(0f, minClamp = 0f, maxClamp = 10f)
        val mixer = mockMixerWithParams("Test/param" to param)

        OscMappingManager.addMapping(
            "/1/fader1",
            OscControlMapping(parameterPath = "Test/param", minVal = 0f, maxVal = 10f, inputMin = 0f, inputMax = 127f)
        )
        OscMappingManager.onOscMessage(OscMessage("/1/fader1", listOf(200f)), mixer)

        assertEquals(10.0f, param.baseValue, absoluteTolerance = 1e-4f)
    }

    @Test
    fun testOnOscMessageAppliesInversion() {
        val param = ModulatableParameter(0f, minClamp = 0f, maxClamp = 1f)
        val mixer = mockMixerWithParams("Test/param" to param)

        OscMappingManager.addMapping("/1/fader1", OscControlMapping(parameterPath = "Test/param", minVal = 0f, maxVal = 1f, inverted = true))
        OscMappingManager.onOscMessage(OscMessage("/1/fader1", listOf(0.25f)), mixer)

        assertEquals(0.75f, param.baseValue, absoluteTolerance = 1e-4f)
    }

    @Test
    fun testUnmappedAddressIsIgnored() {
        val param = ModulatableParameter(0.3f, minClamp = 0f, maxClamp = 1f)
        val mixer = mockMixerWithParams("Test/param" to param)

        OscMappingManager.onOscMessage(OscMessage("/1/unmapped", listOf(0.9f)), mixer)

        assertEquals(0.3f, param.baseValue, absoluteTolerance = 1e-4f)
    }

    @Test
    fun testXyPadUnpacksMultiArgMessageIntoIndividualParameters() {
        val paramX = ModulatableParameter(0f, minClamp = 0f, maxClamp = 1f)
        val paramY = ModulatableParameter(0f, minClamp = 0f, maxClamp = 1f)
        val mixer = mockMixerWithParams("Test/x" to paramX, "Test/y" to paramY)

        OscMappingManager.addMapping("/2/xy/0", OscControlMapping(parameterPath = "Test/x", minVal = 0f, maxVal = 1f))
        OscMappingManager.addMapping("/2/xy/1", OscControlMapping(parameterPath = "Test/y", minVal = 0f, maxVal = 1f))

        OscMappingManager.onOscMessage(OscMessage("/2/xy", listOf(0.2f, 0.8f)), mixer)

        assertEquals(0.2f, paramX.baseValue, absoluteTolerance = 1e-4f)
        assertEquals(0.8f, paramY.baseValue, absoluteTolerance = 1e-4f)
    }

    @Test
    fun testSoftTakeoverWithholdsUpdateUntilPhysicalValueCrosses() {
        val param = ModulatableParameter(0.5f, minClamp = 0f, maxClamp = 1f)
        val mixer = mockMixerWithParams("Test/param" to param)

        OscMappingManager.addMapping(
            "/1/fader1",
            OscControlMapping(parameterPath = "Test/param", minVal = 0f, maxVal = 1f, takeoverMode = OscTakeoverMode.SOFT_TAKEOVER)
        )

        // Physical control is far from the current parameter value (0.5) -> withheld.
        OscMappingManager.onOscMessage(OscMessage("/1/fader1", listOf(0.05f)), mixer)
        assertEquals(0.5f, param.baseValue, absoluteTolerance = 1e-4f)

        // Physical control moves close enough to the current value -> takeover engages.
        OscMappingManager.onOscMessage(OscMessage("/1/fader1", listOf(0.49f)), mixer)
        assertEquals(0.49f, param.baseValue, absoluteTolerance = 1e-2f)
    }

    @Test
    fun testSlewSmoothingConvergesGraduallyOnUpdate() {
        val param = ModulatableParameter(0f, minClamp = 0f, maxClamp = 1f)
        val mixer = mockMixerWithParams("Test/param" to param)

        OscMappingManager.addMapping("/1/fader1", OscControlMapping(parameterPath = "Test/param", minVal = 0f, maxVal = 1f, slewMs = 100f))
        OscMappingManager.onOscMessage(OscMessage("/1/fader1", listOf(1.0f)), mixer)

        // With slew active, the raw message should not jump the parameter immediately.
        assertEquals(0f, param.baseValue, absoluteTolerance = 1e-4f)

        Thread.sleep(20)
        OscMappingManager.update(mixer)

        assertTrue(param.baseValue > 0f && param.baseValue < 1f)
    }

    @Test
    fun testSlewedMappingStopsWritingOnceThereAndHandsBackToRand() {
        val param = ModulatableParameter(0f, randomizeBase = true).apply { baseMin = 0f; baseMax = 1f }
        val mixer = mockMixerWithParams("Test/param" to param)
        llm.slop.liquidlsd.parameters.ParameterResolver.clearCache()
        OscMappingManager.addMapping("/1/fader1", OscControlMapping(parameterPath = "Test/param", minVal = 0f, maxVal = 1f, slewMs = 1f))
        val rand = llm.slop.liquidlsd.rendering.DeckMorphController { listOf(param) }
        rand.update(0.2f)
        fun move(v: Float) = OscMappingManager.onOscMessage(OscMessage("/1/fader1", listOf(v)), mixer)
        fun settle() = repeat(20) { Thread.sleep(2); OscMappingManager.update(mixer) }

        move(1f); settle()
        assertEquals(1f, param.baseValue)
        param.baseValue = 0.25f
        settle()
        assertEquals(0.25f, param.baseValue)

        move(0.5f)
        param.releaseToRand()
        settle()
        assertEquals(0.25f, param.baseValue)

        move(0.75f); settle()
        assertEquals(0.75f, param.baseValue, 1e-6f)
        llm.slop.liquidlsd.parameters.ParameterResolver.clearCache()
    }

    // --- Macro bridge forwarding ---

    @Test
    fun testMacroKnobAddressForwardsToMacroOscBridge() {
        val mixer = mockMixerWithParams()
        val bank = MacroEngine.getBank(MacroEngine.DECK_A)!!

        OscMappingManager.onOscMessage(OscMessage("/macro/deckA/knob/1", listOf(0.33f)), mixer)

        assertEquals(0.33f, bank.knobs[0].value, absoluteTolerance = 1e-4f)
    }

    // --- OSC Learn integration ---

    @Test
    fun testLearnModeCapturesIncomingAddressInsteadOfDispatching() {
        val param = ModulatableParameter(0f, minClamp = 0f, maxClamp = 1f)
        val mixer = mockMixerWithParams("Test/param" to param)

        OscLearnState.startLearn("Test/param", minVal = 0f, maxVal = 1f)
        assertTrue(OscLearnState.isLearning())

        // First packet only establishes the movement-threshold baseline; a lone packet (e.g. a
        // controller's connect-time sync burst) must not bind by itself.
        OscMappingManager.onOscMessage(OscMessage("/1/rotary1", listOf(0.6f)), mixer)
        assertTrue(OscLearnState.isLearning())
        assertNull(OscMappingManager.getMappingForAddress("/1/rotary1"))

        // A later packet that actually moves past the threshold completes the binding.
        OscMappingManager.onOscMessage(OscMessage("/1/rotary1", listOf(0.7f)), mixer)

        assertFalse(OscLearnState.isLearning())
        val mapping = OscMappingManager.getMappingForAddress("/1/rotary1")
        assertNotNull(mapping)
        assertEquals("Test/param", mapping.parameterPath)
        // Learn only creates the binding; it does not also apply this message's value.
        assertEquals(0f, param.baseValue, absoluteTolerance = 1e-4f)
    }

    @Test
    fun testLearnModeIgnoresSingleStrayPacketBelowMovementThreshold() {
        val param = ModulatableParameter(0f, minClamp = 0f, maxClamp = 1f)
        val mixer = mockMixerWithParams("Test/param" to param)

        OscLearnState.startLearn("Test/param", minVal = 0f, maxVal = 1f)

        // A connect-time sync burst: same address, negligible movement -- must never bind.
        OscMappingManager.onOscMessage(OscMessage("/1/rotary1", listOf(0.60f)), mixer)
        OscMappingManager.onOscMessage(OscMessage("/1/rotary1", listOf(0.61f)), mixer)

        assertTrue(OscLearnState.isLearning())
        assertNull(OscMappingManager.getMappingForAddress("/1/rotary1"))

        OscLearnState.cancelLearn()
    }

    // --- Modulator property dispatch & formatting ---

    @Test
    fun testOnOscMessageDispatchesToModulatorProperty() {
        val mod = llm.slop.liquidlsd.parameters.CvModulator("lfo", subdivision = 1.0f)
        val param = ModulatableParameter(0f, minClamp = 0f, maxClamp = 10f)
        param.modulators.add(mod)
        val mixer = mockMixerWithParams("Deck A/zoom" to param)

        OscMappingManager.addMapping(
            "/1/fader2",
            OscControlMapping(parameterPath = "Deck A/zoom:mod/0/subdivision", minVal = 0.5f, maxVal = 8.0f)
        )
        OscMappingManager.onOscMessage(OscMessage("/1/fader2", listOf(0.5f)), mixer)

        assertEquals(4.25f, mod.subdivision, absoluteTolerance = 1e-4f)
        // param.baseValue should remain untouched
        assertEquals(0f, param.baseValue, absoluteTolerance = 1e-4f)
    }

    @Test
    fun testFormatDisplayPath() {
        assertEquals("Mixer/crossfade", OscMappingManager.formatDisplayPath("Mixer/crossfade"))
        assertEquals("Deck A/zoom [Speed]", OscMappingManager.formatDisplayPath("Deck A/zoom:mod/0/subdivision"))
        assertEquals("Deck B/zoom [Amount]", OscMappingManager.formatDisplayPath("Deck B/zoom:mod/0/depth"))
        assertEquals("Deck A/color [Morph]", OscMappingManager.formatDisplayPath("Deck A/color:mod/1/morph"))
    }
}
