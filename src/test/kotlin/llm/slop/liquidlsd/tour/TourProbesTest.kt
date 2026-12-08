package llm.slop.liquidlsd.tour

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TourProbesTest {
    private val probes = TourProbes({ null }, { null }, { null })

    @Test
    fun `video actions are not probes, so the runner keeps handling them`() {
        for (a in listOf("click", "move", "load_preset", "fx_filter", "type", "nonsense")) assertFalse(probes.run(TourStep(t = 0.0, action = a)), a)
    }

    @Test
    fun `probe actions are handled without a mixer and fake_plug flips the fake cable`() {
        for (a in listOf("audit_state", "audit_param", "audit_chain", "audit_dump", "audit_list", "audit_read", "audit_keys")) assertTrue(probes.run(TourStep(t = 0.0, action = a, target = "x")), a)
        try {
            assertTrue(probes.run(TourStep(t = 0.0, action = "fake_plug", value = 0f)))
            assertEquals(false, TestHooks.fakeTwisterPlugged)
        } finally {
            TestHooks.fakeTwisterPlugged = true
        }
    }

    @Test
    fun `hooks are all off without their environment variables`() {
        // The test JVM never sets LSD_* variables; a set one here would mean a leaky CI environment.
        assertFalse(TestHooks.fakeTwister || TestHooks.monkey || TestHooks.logTooltips || TestHooks.liveProbe || TestHooks.tourPersists)
    }
}
