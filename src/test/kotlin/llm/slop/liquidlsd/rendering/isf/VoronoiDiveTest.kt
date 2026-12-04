package llm.slop.liquidlsd.rendering.isf

import llm.slop.liquidlsd.rendering.FBO
import llm.slop.liquidlsd.rendering.Renderer
import llm.slop.liquidlsd.rendering.Shader
import llm.slop.liquidlsd.rendering.SharedHiddenGl
import llm.slop.liquidlsd.utils.TimeSource
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL33.*
import java.io.File
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Voronoi Dive's synced zoom (library/sources/voronoi_dive): with Sync on, the generation counter in its 1x1 ctrl
 * pass steps when Dive Clock wraps, so the frame just before a wrap (clock 0.999, generation G) and the one just
 * after (clock 0, generation G + 1) are the same picture, while clock 0 without a wrap (still G) is a different one.
 * Runs the real desktop path (ISFParser, Renderer, persistent pass) on a hidden GL 3.3 context; skipped without one.
 * Measured on Intel UHD (Mesa): seam 0.26, next generation 63 (mean difference per channel, 0..255).
 */
class VoronoiDiveTest {
    private val vert: String by lazy { Shader::class.java.classLoader.getResourceAsStream("shaders/blit.vert")!!.bufferedReader().readText() }

    private fun frame(renderer: Renderer, source: ISFVisualSource, fbo: FBO, clock: Float, t: Double): ByteArray {
        source.parameters["DiveClock"]!!.baseValue = clock
        TimeSource.setSimulatedTime(t)
        source.parameters.values.forEach { it.evaluate() } // the deck does this once a frame; uniforms read .value
        // The final pass blends (black is transparent), so start each frame from a cleared target.
        fbo.bind(); glClearColor(0f, 0f, 0f, 0f); glClear(GL_COLOR_BUFFER_BIT); fbo.unbind()
        renderer.render(source, fbo)
        fbo.bind()
        val buf = BufferUtils.createByteBuffer(W * H * 4)
        glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, buf)
        fbo.unbind()
        return ByteArray(W * H * 4).also { buf.get(it) }
    }

    /** Mean absolute difference per channel, 0..255. */
    private fun diff(a: ByteArray, b: ByteArray): Double =
        a.indices.sumOf { abs((a[it].toInt() and 255) - (b[it].toInt() and 255)).toDouble() } / a.size

    @Test fun counterStepsOnTheWrapAndTheZoomLoopsWithoutASeam() = SharedHiddenGl.use {
        val src = File("library/sources/voronoi_dive/voronoi_dive.fs").readText()
        val header = ISFParser.parseHeader(src)!!
        val shader = Shader(vert, ISFParser.buildGLSLFragmentShader(src, header))
        val source = ISFVisualSource("voronoi_dive", "Voronoi Dive", shader, header, ISFVisualSource.createParameters(header), ownsShader = true)
        source.parameters["Ease"]!!.baseValue = 0f
        source.parameters["Wobble"]!!.baseValue = 0f
        val renderer = Renderer()
        val fbo = FBO(W, H)
        try {
            var t = 10.0
            val start = frame(renderer, source, fbo, 0f, t)
            var last = start
            for (c in listOf(0.2f, 0.4f, 0.6f, 0.8f, 0.9999f)) { t += 0.5; last = frame(renderer, source, fbo, c, t) }
            t += 0.5
            val wrapped = frame(renderer, source, fbo, 0f, t)
            assertEquals(GL_NO_ERROR, glGetError())
            assertTrue(start.any { (it.toInt() and 255) > 16 }, "picture is not black")
            val seam = diff(last, wrapped)
            val sameClockOtherGeneration = diff(start, wrapped)
            assertTrue(seam < 1.0, "no seam at the wrap (mean difference $seam)")
            assertTrue(sameClockOtherGeneration > 15.0, "the wrap moved on a generation (difference to the first frame $sameClockOtherGeneration)")
        } finally {
            TimeSource.clearSimulatedTime()
            fbo.dispose(); source.dispose(); renderer.dispose()
        }
    }

    private companion object {
        const val W = 160
        const val H = 90
    }
}
