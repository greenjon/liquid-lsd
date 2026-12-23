package llm.slop.liquidlsd.ui

import imgui.ImGui
import imgui.flag.ImGuiCol
import imgui.flag.ImGuiCond
import imgui.flag.ImGuiStyleVar
import imgui.flag.ImGuiWindowFlags
import java.util.concurrent.atomic.AtomicReference

/**
 * One transient, non-interactive message at the bottom-centre of the window, visible from any view.
 * [show] replaces whatever is showing; [draw] is called once per frame from [UIManager], which also passes
 * in [llm.slop.liquidlsd.macro.MacroLearnState]'s status line ("Added target...", "Exported macro bank...")
 * as [draw]'s `fallback` -- `macro/` can't call into `ui/`, so the UI layer pulls it. A [show]n toast wins.
 */
object ToastOverlay {
    /** Text and expiry swapped as one value: [show] is also called from `PresetManager-IO` (load failures). */
    private class Toast(val text: String, val expiryMs: Long)
    private val current = AtomicReference<Toast?>(null)

    /** Thread-safe. */
    fun show(text: String, durationMs: Long = 5000L) {
        llm.slop.liquidlsd.tour.TestHooks.logToast(text)
        current.set(Toast(text, llm.slop.liquidlsd.utils.TimeSource.getEpochMillis() + durationMs))
    }

    /** The message still on screen, or null once it has expired. */
    fun active(nowMs: Long = llm.slop.liquidlsd.utils.TimeSource.getEpochMillis()): String? {
        val toast = current.get() ?: return null
        if (nowMs > toast.expiryMs) { current.compareAndSet(toast, null); return null }   // keep a toast shown meanwhile
        return toast.text
    }

    private var notice: Toast? = null
    private var noticeSinceMs = 0L
    private var retry: String? = null

    /**
     * Shows the next waiting [llm.slop.liquidlsd.utils.UserNotice] when nothing else is on screen. A notice another toast replaced
     * before it could be read (at launch, Auto-VJ's first loads do) is shown again once that one is gone. UI thread, once per frame.
     */
    fun pumpNotices(nowMs: Long = llm.slop.liquidlsd.utils.TimeSource.getEpochMillis(), poll: () -> String? = llm.slop.liquidlsd.utils.UserNotice::poll) {
        val showing = active(nowMs)
        notice?.let { n ->
            if (current.get() !== n) {
                if (nowMs - noticeSinceMs < NOTICE_READ_MS) retry = n.text
                notice = null
            }
        }
        if (showing != null) return
        val text = retry ?: poll() ?: return
        retry = null
        show(text, NOTICE_MS)
        notice = current.get()
        noticeSinceMs = nowMs
    }

    private const val NOTICE_MS = 8000L
    private const val NOTICE_READ_MS = 3000L

    fun draw(displayWidth: Float, displayHeight: Float, fallback: String? = null) {
        val text = active() ?: fallback ?: return
        val flags = ImGuiWindowFlags.NoDecoration or ImGuiWindowFlags.NoInputs or
            ImGuiWindowFlags.NoSavedSettings or ImGuiWindowFlags.NoFocusOnAppearing or
            ImGuiWindowFlags.NoNav or ImGuiWindowFlags.AlwaysAutoResize or ImGuiWindowFlags.NoMove

        ImGui.setNextWindowPos(displayWidth * 0.5f, displayHeight - 48f, ImGuiCond.Always, 0.5f, 1f)
        ImGui.setNextWindowBgAlpha(0.92f)
        ImGui.pushStyleColor(ImGuiCol.Border, TangoPalette.u32(TangoPalette.ALERT.normal, 0.9f))
        ImGui.pushStyleVar(ImGuiStyleVar.WindowBorderSize, 1.5f)
        ImGui.pushStyleVar(ImGuiStyleVar.WindowRounding, 6f)
        if (ImGui.begin("##toast_overlay", flags)) ImGui.text(text)
        ImGui.end()
        ImGui.popStyleVar(2)
        ImGui.popStyleColor()
    }
}
