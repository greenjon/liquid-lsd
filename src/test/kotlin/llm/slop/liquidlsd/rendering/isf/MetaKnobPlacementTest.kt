package llm.slop.liquidlsd.rendering.isf

import io.mockk.mockk
import llm.slop.liquidlsd.rendering.Shader
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A Metaknob with several targets starts where they come closest to their defaults when the slot resets (checklist §7;
 * no stock effect ships with several targets, so each bundled filter gets up to three, with mixed ranges, directions
 * and curves): no knob position in a fine sweep does better than the one the filter picked (summed squared error,
 * each target measured as a fraction of its range).
 */
class MetaKnobPlacementTest {
    private val shader = mockk<Shader>(relaxed = true)
    private val curves = listOf(MetaCurve.LINEAR, MetaCurve.EXPONENTIAL, MetaCurve.LINEAR)

    @Test
    fun multiTargetMetaknobsStartAtTheBestCompromise() {
        val files = File("src/main/resources/default_filters").listFiles { f -> f.extension == "fs" }!!.sortedBy { it.name }
        var checked = 0
        for (f in files) {
            val header = ISFParser.parseHeader(f.readText()) ?: continue
            val filter = ISFFilter(f.nameWithoutExtension, f.nameWithoutExtension, header, shader)
            val floats = filter.parameters.entries.filter { it.value.maxClamp > it.value.minClamp }.take(3)
            if (floats.size < 2) continue
            filter.applyMetaBindingsFromPreset(floats.mapIndexed { i, (name, p) ->
                val span = p.maxClamp - p.minClamp
                // Narrow, offset ranges, one inverted: the defaults can't all be met at once.
                FxMetaBinding(name, p.minClamp + span * 0.1f * i, p.maxClamp - span * 0.2f * i, curve = curves[i], invert = i == 1)
            })
            filter.reset()
            val targets = filter.metaBindings
            val params = targets.map { filter.parameters.getValue(it.targetParamName!!) }
            val wanted = params.map { it.defaultValue }
            val spans = params.map { it.maxClamp - it.minClamp }
            fun error(k: Float) = targets.indices.sumOf { i ->
                val d = (targets[i].mapKnobToTarget(k) - wanted[i]) / spans[i]
                (d * d).toDouble()
            }
            val chosen = filter.metaKnob.baseValue
            val best = (0..400).map { it / 400f }.minBy { error(it) }
            assertTrue(
                // The filter sweeps in coarser steps than this check: allow a sliver over the finer sweep's best.
                error(chosen) <= error(best) * 1.01 + 1e-5,
                "${f.name}: Metaknob starts at $chosen (error ${error(chosen)}), but $best does better (${error(best)})",
            )
            checked++
        }
        assertTrue(checked > 20, "most bundled filters have two or more float parameters ($checked)")
    }
}
