package llm.slop.liquidlsd.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ToastOverlayTest {
    @Test
    fun aToastIsActiveUntilItExpiresAndTheNewestReplacesTheOlder() {
        ToastOverlay.show("first", durationMs = 1_000L)
        assertEquals("first", ToastOverlay.active())
        ToastOverlay.show("second", durationMs = 1_000L)
        assertEquals("second", ToastOverlay.active())
        assertNull(ToastOverlay.active(System.currentTimeMillis() + 2_000L))
        assertNull(ToastOverlay.active())
    }

    @Test
    fun aNoticeReplacedBeforeItCouldBeReadComesBackOnce() {
        val start = System.currentTimeMillis()
        val waiting = ArrayDeque(listOf("12 updated"))
        fun pump(atMs: Long) = ToastOverlay.pumpNotices(start + atMs) { waiting.removeFirstOrNull() }
        ToastOverlay.active(start + 60_000L) // clear what another test left

        pump(0)
        assertEquals("12 updated", ToastOverlay.active(start))
        ToastOverlay.show("Deck B loaded", 1_000L)
        pump(100)
        assertEquals("Deck B loaded", ToastOverlay.active(start + 100))
        pump(5_000)
        assertEquals("12 updated", ToastOverlay.active(start + 5_000))

        ToastOverlay.show("Deck A loaded", 1_000L) // it has been up for 4 s: read
        pump(9_000)
        pump(20_000)
        assertNull(ToastOverlay.active(start + 20_000))
    }
}
