package llm.slop.liquidlsd.rendering

import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll
import llm.slop.liquidlsd.parameters.MeterType
import llm.slop.liquidlsd.parameters.ModulatableParameter
import llm.slop.liquidlsd.presets.DeckSlot
import llm.slop.liquidlsd.ui.AppPreferences
import llm.slop.liquidlsd.ui.UITheme
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Off-air decks render every other frame (checklist §5): which decks count as off air, and how many frames each renders. */
class DeckRenderBudgetTest {
    private lateinit var saved: AppPreferences
    private val crossfade = ModulatableParameter(-1f, minClamp = -1f, maxClamp = 1f, meterType = MeterType.BIPOLAR)
    private val levelA = ModulatableParameter(1f)
    private val levelB = ModulatableParameter(1f)
    private val levelBG = ModulatableParameter(1f)
    private val master = ModulatableParameter(1f)
    private val mixer = mockk<Mixer>(relaxed = true).also {
        every { it.crossfade } returns crossfade
        every { it.levelA } returns levelA
        every { it.levelB } returns levelB
        every { it.levelBG } returns levelBG
        every { it.masterLevel } returns master
    }

    @BeforeTest fun setUp() { saved = UITheme.preferences; UITheme.preferences = AppPreferences(offAirHalfRate = true) }
    @AfterTest fun tearDown() { UITheme.preferences = saved; unmockkAll() }

    private fun set(p: ModulatableParameter, v: Float) { p.baseValue = v; p.value = v }

    /** How many of [frames] frames each deck renders. */
    private fun rendered(frames: Int = 100): Map<DeckSlot, Int> {
        val n = DeckSlot.entries.associateWith { 0 }.toMutableMap()
        repeat(frames) {
            DeckRenderBudget.nextFrame()
            for (s in DeckSlot.entries) if (DeckRenderBudget.shouldRender(s, mixer)) n[s] = n.getValue(s) + 1
        }
        return n
    }

    @Test fun onAirDecksRenderEveryFrameOffAirOnesHalf() {
        val n = rendered() // crossfader fully on A: B is off air, PV always is
        assertEquals(100, n[DeckSlot.A]); assertEquals(100, n[DeckSlot.BG])
        assertEquals(50, n[DeckSlot.B]); assertEquals(50, n[DeckSlot.PV])
    }

    @Test fun deckAtLevelZeroIsOffAir() {
        set(crossfade, 0f); set(levelA, 0f)
        assertTrue(DeckRenderBudget.isOffAir(DeckSlot.A, mixer))
        assertFalse(DeckRenderBudget.isOffAir(DeckSlot.B, mixer))
        val n = rendered()
        assertEquals(50, n[DeckSlot.A]); assertEquals(100, n[DeckSlot.B])
    }

    @Test fun masterAtZeroPutsEveryDeckOffAir() {
        set(crossfade, 0f); set(master, 0f)
        assertTrue(DeckSlot.entries.all { DeckRenderBudget.isOffAir(it, mixer) })
        assertTrue(rendered().values.all { it == 50 })
    }

    @Test fun bgAtLevelZeroIsOffAir() {
        set(levelBG, 0f)
        assertEquals(50, rendered()[DeckSlot.BG])
    }

    @Test fun offAirDecksTakeTurnsSoTheLoadStaysEven() {
        set(master, 0f) // all four off air: A + BG on one frame, B + PV on the next
        repeat(10) {
            DeckRenderBudget.nextFrame()
            assertEquals(2, DeckSlot.entries.count { DeckRenderBudget.shouldRender(it, mixer) })
        }
    }

    @Test fun preferenceOffRendersEverythingEveryFrame() {
        UITheme.preferences = UITheme.preferences.copy(offAirHalfRate = false)
        set(master, 0f)
        assertTrue(rendered().values.all { it == 100 })
    }

    @Test fun aStreamedDeckRendersInFullAndPvAtFullSize() {
        UITheme.preferences = UITheme.preferences.copy(
            videoOutputConfigs = UITheme.preferences.videoOutputConfigs + (VideoOutputEndpoint.DECK_PV to VideoOutputConfig(isEnabled = true)),
        )
        assertTrue(DeckRenderBudget.isStreamed(DeckSlot.PV))
        assertEquals(100, rendered()[DeckSlot.PV])
        assertEquals(1920 to 1080, DeckRenderBudget.pvSize(1920, 1080, streamed = true))
        assertEquals(960 to 540, DeckRenderBudget.pvSize(1920, 1080, streamed = false))
    }
}
