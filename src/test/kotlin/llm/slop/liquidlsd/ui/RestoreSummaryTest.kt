package llm.slop.liquidlsd.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class RestoreSummaryTest {
    private fun res(p: Int = 0, pl: Int = 0, fx: Int = 0, tr: Int = 0, trp: Int = 0) =
        FileSystemManager.LibrarySeedResult(p, pl, fx, tr, trp, wasAlreadyInstalled = false)

    @Test fun namesEveryKindItPutBack() =
        assertEquals("Restored 1 preset, 2 FX chains, 3 transition presets.", restoreSummary(res(p = 1, fx = 2, tr = 3)))

    @Test fun chainsAloneAreReportedToo() = assertEquals("Restored 1 FX chain.", restoreSummary(res(fx = 1)))

    @Test fun failuresAreReported() {
        val failed = "Couldn't restore 2 factory files: check the library folder's disk space and permissions."
        assertEquals(failed, restoreSummary(res().copy(failed = 2)))
        assertEquals("Restored 1 preset. $failed", restoreSummary(res(p = 1).copy(failed = 2)))
    }

    @Test fun nothingMissingSaysSo() =
        assertEquals("Nothing to restore: every factory item is in your library.", restoreSummary(res()))
}
