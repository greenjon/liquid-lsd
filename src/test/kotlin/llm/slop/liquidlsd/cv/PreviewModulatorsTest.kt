package llm.slop.liquidlsd.cv

import llm.slop.liquidlsd.parameters.CvModulator
import llm.slop.liquidlsd.ui.previewModulators
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class PreviewModulatorsTest {

    private val live = CvModulator(sourceId = "lfo", id = "live")
    private val muted = CvModulator(sourceId = "lfo", id = "muted", bypassed = true)

    @Test
    fun `a muted LFO beside a live one is left out of the preview`() {
        assertEquals(listOf(live), previewModulators(listOf(live, muted)))
        assertEquals(listOf(live), previewModulators(listOf(muted, live)))
    }

    @Test
    fun `a fully muted cell still previews every modulator`() {
        val alsoMuted = muted.copy(id = "muted2")
        assertEquals(listOf(muted, alsoMuted), previewModulators(listOf(muted, alsoMuted)))
    }

    @Test
    fun `the scope value matches the engine when one of two LFOs is muted`() {
        val second = CvModulator(sourceId = "lfo", id = "second", subdivision = 0.37f, bypassed = true)
        val shown = previewModulators(listOf(live, second))
        assertEquals(
            getCombinedEffectiveValueAtOffset(listOf(live), isBipolar = true, timeOffsetSec = 0.25),
            getCombinedEffectiveValueAtOffset(shown, isBipolar = true, timeOffsetSec = 0.25, includeBypassed = true),
        )
    }
}
