package llm.slop.liquidlsd.presets

import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The FX queues' Auto timer ([FxQueueEngine.tickAuto]): it paces a queue whose triggers have no modulation. */
class FxQueueAutoTest {
    private val q = FXQueueManager
    private val hold = FxQueueEngine.AUTO_HOLD_SEC

    @BeforeTest
    fun setUp() = reset()

    @AfterTest
    fun reset() {
        q.isAutoEnabled = false
        q.restoreSaved(emptyList(), -1, repeat = false, shuffle = false)
        q.tickAuto(0f, false)
        q.takeAutoStep()
    }

    private fun fill(n: Int, active: Int) = q.restoreSaved(List(n) { File("fx$it.lsdfx") }, active, repeat = true, shuffle = false)

    private fun stepsIn(seconds: Float, modulated: Boolean = false): Int {
        var steps = 0
        repeat((seconds * 10).toInt()) { q.tickAuto(0.1f, modulated); steps += q.takeAutoStep() }
        return steps
    }

    @Test
    fun stepsOnceEveryHoldEvenWhenNotStarted() {
        fill(2, -1)
        assertEquals(0, stepsIn(hold * 2), "Auto off")
        q.isAutoEnabled = true
        assertEquals(0, stepsIn(hold - 1f))
        assertEquals(1, stepsIn(2f))
        assertEquals(2, stepsIn(hold * 2))
    }

    @Test
    fun restsWhileModulationSetsThePace() {
        fill(2, 0)
        q.isAutoEnabled = true
        assertEquals(0, stepsIn(hold * 3, modulated = true))
        assertEquals(0, stepsIn(hold - 1f), "and starts counting afresh afterwards")
    }

    @Test
    fun leavesAnEmptyQueueAndASinglePlayingItemAlone() {
        q.isAutoEnabled = true
        assertEquals(0, stepsIn(hold * 2))
        fill(1, 0)
        assertEquals(0, stepsIn(hold * 2))
        fill(1, -1)
        assertEquals(1, stepsIn(hold + 1f), "a single item that hasn't started does start")
    }
}
