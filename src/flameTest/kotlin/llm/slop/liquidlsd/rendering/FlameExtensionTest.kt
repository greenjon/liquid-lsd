package llm.slop.liquidlsd.rendering

import kotlin.test.Test
import kotlin.test.assertTrue

/** A -Pflames=true build finds the flame through its service file. */
class FlameExtensionTest {
    @Test
    fun flameExtensionIsRegistered() {
        assertTrue(SourceExtensions.all.any { it is FlameExtension })
        assertTrue(SourceExtensions.isAvailable(FlameSource.SOURCE_ID))
        assertTrue(SourceExtensions.codeBuiltParameters(FlameSource.SOURCE_ID)!!.isNotEmpty())
    }
}
