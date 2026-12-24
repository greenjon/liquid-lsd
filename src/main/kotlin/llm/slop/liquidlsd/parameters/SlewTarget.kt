package llm.slop.liquidlsd.parameters

/** When a slewed controller mapping (MIDI or OSC) has arrived and can stop writing. */
object SlewTarget {
    private const val ARRIVED_FRACTION = 1e-4f

    /** True when [next] is within a ten-thousandth of the mapping's [range] of [target], or float precision stalled it. */
    fun converged(current: Float, next: Float, target: Float, range: Float): Boolean =
        kotlin.math.abs(target - next) <= kotlin.math.abs(range) * ARRIVED_FRACTION || next == current
}
