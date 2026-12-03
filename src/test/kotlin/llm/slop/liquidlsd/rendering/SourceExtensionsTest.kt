package llm.slop.liquidlsd.rendering

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Extension sources (the Fractal Flame, -Pflames=true) are extracted and loaded only by a build that has them. */
class SourceExtensionsTest {
    private val hasFlame = "fractal_flame" in SourceExtensions.bundledSourceIds

    @Test
    fun extensionSourceIsAvailableOnlyWithItsExtension() {
        assertEquals(hasFlame, SourceExtensions.isAvailable("fractal_flame"))
        assertTrue(SourceExtensions.isAvailable("mandala"))
        assertTrue(SourceExtensions.isAvailable("some_user_shader"))
        assertEquals(hasFlame, SourceExtensions.keepsAllPresetParameters("fractal_flame"))
    }

    @Test
    fun ensureDefaultSourcesExtractsTheFlameOnlyWithItsExtension() {
        val dir = Files.createTempDirectory("sources").toFile()
        try {
            VisualSourceRegistry.ensureDefaultSources(dir, emptySet()) { "x".toByteArray() }
            assertEquals(hasFlame, dir.resolve("fractal_flame/meta.json").isFile)
            assertTrue(dir.resolve("mandala/meta.json").isFile)
        } finally {
            dir.deleteRecursively()
        }
    }
}
