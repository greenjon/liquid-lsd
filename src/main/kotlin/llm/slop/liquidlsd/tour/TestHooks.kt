package llm.slop.liquidlsd.tour

import llm.slop.liquidlsd.cv.CVRegistry

/**
 * Switches for scripted verification (`scripts/verify/harness/`), read once from the environment. None is set in
 * normal use, and each costs one boolean check when off. Most only add log lines or set up a tour; two change what a
 * user can do: `LSD_MONKEY` turns Exit into a log line, and `LSD_FAKE_TWISTER` disables real MIDI and the MIDI profile
 * load.
 *
 * - `LSD_TOUR_W` / `LSD_TOUR_H`: tour window size (default 1920x1080).
 * - `LSD_TOUR_PROMPTS`: keep the unsaved-changes prompt in a tour (tours discard by default so a prompt can't block them).
 * - `LSD_TOUR_PERSIST`: a tour reads and writes preferences and the session, for restart pairs.
 * - `LSD_TOUR_STARTUP`: startup behaviour for a tour (a `UITheme.StartupBehavior` name; default EMPTY).
 * - `LSD_TOUR_TIPS`: log each tooltip shown (`TOUR_TIP`).
 * - `LSD_TOUR_CLIP`: log each label shortened with an ellipsis to fit its cell (`TOUR_CLIP full -> shown`), once per text.
 * - `LSD_TOUR_CV`: log the audio signals every rendered tour frame (`TOUR_CV`).
 * - `LSD_LIVE_PROBE`: log the audio signals twice a second in a real-time run (`LIVE_CV`).
 * - `LSD_FAKE_TWISTER`: a fake Midi Fighter Twister is connected; what the app sends it is logged (`TOUR_MIDI_OUT`).
 *   `LSD_FAKE_TWISTER_PROFILE` picks its controller profile.
 * - `LSD_MONKEY`: random-input runs; File > Exit only logs (`TOUR_EXIT_REQUEST`).
 *
 * Toasts are logged (`TOUR_TOAST`) whenever a tour or a monkey run is active.
 */
object TestHooks {
    private fun env(name: String): String? = System.getenv(name)

    val tourWidth: Int? = env("LSD_TOUR_W")?.toIntOrNull()
    val tourHeight: Int? = env("LSD_TOUR_H")?.toIntOrNull()
    val tourKeepsPrompts = env("LSD_TOUR_PROMPTS") != null
    val tourPersists = env("LSD_TOUR_PERSIST") != null
    val tourStartup: String? = env("LSD_TOUR_STARTUP")
    val logTooltips = env("LSD_TOUR_TIPS") != null
    val logTourCv = env("LSD_TOUR_CV") != null
    val logElisions = env("LSD_TOUR_CLIP") != null
    val liveProbe = env("LSD_LIVE_PROBE") != null
    val fakeTwister = env("LSD_FAKE_TWISTER") != null
    val fakeTwisterProfile: String? = env("LSD_FAKE_TWISTER_PROFILE")
    val monkey = env("LSD_MONKEY") != null

    /** Set by Main when a tour runs. */
    @Volatile var tourActive = false

    /** The fake Twister's cable: a tour unplugs and replugs it with `fake_plug`. */
    @Volatile var fakeTwisterPlugged = true

    const val FAKE_TWISTER_NAME = "Midi Fighter Twister"

    fun logToast(text: String) {
        if (tourActive || monkey) println("TOUR_TOAST $text")
    }

    private var lastTip = ""

    /** Called by every tooltip renderer; logs each new tooltip text once. */
    fun logTooltip(text: String) {
        if (!logTooltips || text == lastTip) return
        lastTip = text
        println("TOUR_TIP " + text.replace("\n", " \\n "))
    }

    /** Forget the last tooltip, so the next one logs even with the same text (a sweep's `mark` between hovers). */
    fun resetTooltipLog() { lastTip = "" }

    private val elided = HashSet<String>()

    /** Called where a label is shortened to fit: [full] was drawn as [shown]. */
    fun logElided(full: String, shown: String) {
        if (!logElisions || !elided.add("$full\u0000$shown")) return
        println("TOUR_CLIP " + full.replace("\n", " ") + " -> " + shown.replace("\n", " "))
    }

    private var liveProbeLast = 0L

    /** Called once a frame after the CV signals update. */
    fun afterCvUpdate() {
        if (!liveProbe) return
        val now = System.nanoTime()
        if (now - liveProbeLast < 500_000_000L) return
        liveProbeLast = now
        println(
            "LIVE_CV %.1f bass=%.3f amp=%.3f flux=%.3f energy=%.3f drop=%.3f bpm=%.1f phase=%.3f".format(
                java.util.Locale.ROOT, now / 1e9, CVRegistry.get("audio_bass"), CVRegistry.get("audio_amp"),
                CVRegistry.get("audio_flux_bass"), CVRegistry.get("audio_energy"), CVRegistry.get("audio_drop"),
                llm.slop.liquidlsd.audio.AudioEngine.getEstimatedBpm(), CVRegistry.get("beatPhase")
            )
        )
    }

    /** Called once per rendered tour frame. */
    fun tourFrameCv(seconds: Double) {
        if (!logTourCv) return
        println(
            "TOUR_CV %.3f %.3f %.3f %.3f %.3f %.3f %.3f %.1f".format(
                java.util.Locale.ROOT, seconds, CVRegistry.get("audio_bass"), CVRegistry.get("audio_amp"),
                CVRegistry.get("audio_flux_bass"), CVRegistry.get("audio_energy"), CVRegistry.get("audio_drop"),
                CVRegistry.get("audio_energy_bass"), llm.slop.liquidlsd.audio.AudioEngine.getEstimatedBpm()
            )
        )
    }

    /** The fake Twister's output: everything the app sends it goes to the log. */
    val fakeTwisterSink = object : llm.slop.liquidlsd.control.MidiSink {
        override fun sendCc(channel: Int, cc: Int, value: Int) { println("TOUR_MIDI_OUT cc $channel $cc $value") }
        override fun sendSysex(bytes: ByteArray) { println("TOUR_MIDI_OUT sysex " + bytes.joinToString(" ") { "%02X".format(it) }) }
    }
}
