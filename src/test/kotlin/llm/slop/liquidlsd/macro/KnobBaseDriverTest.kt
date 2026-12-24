package llm.slop.liquidlsd.macro

import io.mockk.every
import io.mockk.mockk
import llm.slop.liquidlsd.parameters.ModulatableParameter
import llm.slop.liquidlsd.parameters.ParameterResolver
import llm.slop.liquidlsd.parameters.RandHold
import llm.slop.liquidlsd.rendering.DeckMorphController
import llm.slop.liquidlsd.rendering.Mixer
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A randomize of a knob-driven parameter moves the knob, so the knob does not overwrite it on the next tick. */
class KnobBaseDriverTest {

    private val scale = ModulatableParameter(0.5f, minClamp = 0f, maxClamp = 2f, randomizeBase = true).apply {
        baseMin = 0.5f
        baseMax = 1.5f
    }
    private val knob = MacroControl(
        label = "SCALE",
        value = 0.25f,
        bindings = mutableListOf(MacroBinding(parameterId = "Deck A/Scale", targetType = MacroTargetType.PARAM_BASE_VALUE, minVal = 0f, maxVal = 2f))
    )
    private val mixer = mockk<Mixer>(relaxed = true).also {
        every { it.getParameterPaths("Mixer") } returns listOf("Deck A/Scale" to scale)
    }

    // MacroEngine is a process-wide singleton; set aside every resident bank for the test (see LevelFaderMirrorTest).
    private val setAside = mutableMapOf<String?, MacroBank>()

    @BeforeTest
    fun setUp() {
        ParameterResolver.clearCache()
        for (id in MacroEngine.CANONICAL_BANK_IDS + null) {
            MacroEngine.getBank(id)?.let { setAside[id] = it; MacroEngine.unregisterBank(id) }
        }
        MacroEngine.registerBank(null, MacroBank(knobs = listOf(knob)))
        MacroEngine.tick(mixer)
    }

    @AfterTest
    fun tearDown() {
        ParameterResolver.clearCache()
        MacroEngine.unregisterBank(null)
        setAside.forEach { (id, bank) -> MacroEngine.registerBank(id, bank) }
    }

    @Test
    fun randomizedValueSurvivesTheNextTick() {
        assertEquals(0.5f, scale.baseValue, 1e-5f)
        scale.randomizeBaseValue(kotlin.random.Random(1))
        val rolled = scale.baseValue
        assertTrue(rolled in 0.5f..1.5f)
        assertEquals(rolled / 2f, knob.value, 1e-5f)
        MacroEngine.tick(mixer)
        assertEquals(rolled, scale.baseValue, 1e-5f)
    }

    @Test
    fun unboundParameterLosesItsDriver() {
        knob.bindings.clear()
        MacroEngine.invalidate()
        MacroEngine.tick(mixer)
        assertNull(scale.baseDriver)
    }

    // --- Holding a knob out of the Rand morph ---

    private val morph = DeckMorphController { listOf(scale) }

    /** One app frame: the knobs write their targets, then the morph runs. */
    private fun frame(v: Float) { MacroEngine.tick(mixer); morph.update(v) }

    private fun turnTo(value: Float) { knob.value = value; MacroEngine.touchedByHand(knob) }

    @Test
    fun aRunningMorphOverwritesAKnobNobodyTouched() {
        frame(0.2f)
        knob.value = 0.9f // written by software, not by hand
        frame(0.21f); frame(0.22f)
        assertTrue(knob.value < 0.8f, "the morph should have moved the knob, was ${knob.value}")
    }

    @Test
    fun aTurnedKnobStaysWhereTheHandLeftIt() {
        frame(0.2f)
        turnTo(0.9f)
        for (i in 1..70) frame(0.2f + i * 0.01f)
        assertEquals(0.9f, knob.value, 1e-5f)
        assertEquals(1.8f, scale.baseValue, 1e-5f)
        assertEquals(RandHold.HELD, MacroEngine.randHoldOf(knob))
    }

    @Test
    fun releasingHandsTheKnobBackOnceAndOnlyWhenHeld() {
        frame(0.2f)
        assertFalse(MacroEngine.releaseToRand(knob))
        turnTo(0.9f)
        assertTrue(MacroEngine.releaseToRand(knob))
        assertEquals(RandHold.RELEASING, MacroEngine.randHoldOf(knob))
        frame(0.5f)
        assertEquals(0.9f, knob.value, 1e-5f, "it stays put until the wave turns")
        frame(1f); frame(0.5f); frame(0.4f)
        assertEquals(RandHold.NONE, MacroEngine.randHoldOf(knob))
        assertTrue(knob.value < 0.9f, "it is morphing again (the range tops out at 0.75)")
    }

    @Test
    fun anOscKnobMoveAlsoHolds() {
        MacroEngine.registerBank(MacroEngine.DECK_A, MacroBank(knobs = listOf(knob)))
        MacroEngine.unregisterBank(null)
        try {
            frame(0.2f)
            assertTrue(MacroOscBridge.handleOscMessage("/macro/deckA/knob/1", 0.9f))
            assertEquals(RandHold.HELD, MacroEngine.randHoldOf(knob))
        } finally {
            MacroEngine.unregisterBank(MacroEngine.DECK_A)
        }
    }
}
