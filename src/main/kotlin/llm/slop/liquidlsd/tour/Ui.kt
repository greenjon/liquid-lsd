package llm.slop.liquidlsd.tour
import imgui.ImGui

/**
 * Drop-in wrappers for the ImGui widgets that carry a visible label (menu items, selectables, buttons): each draws
 * the widget, then, only in tour mode, records its rectangle in [WidgetRegistry] under a key made from the label
 * (`m:`, `s:` or `b:` + the label before `##`, ASCII only), so scripted checks can aim at it by name.
 * Outside tour mode it is the plain ImGui call plus one boolean check.
 */
object Ui {
    private fun k(p: String, l: String) { if (WidgetRegistry.enabled) WidgetRegistry.noteLastItem(p + l.substringBefore("##").filter { it.code < 128 }.trim()) }
    fun menuItem(l: String): Boolean = ImGui.menuItem(l).also { k("m:", l) }
    fun menuItem(l: String, s: Boolean): Boolean = ImGui.menuItem(l, s).also { k("m:", l) }
    fun menuItem(l: String, a: Boolean, b: Boolean): Boolean = ImGui.menuItem(l, a, b).also { k("m:", l) }
    fun menuItem(l: String, s: String?): Boolean = ImGui.menuItem(l, s ?: "").also { k("m:", l) }
    fun menuItem(l: String, s: String?, a: Boolean): Boolean = ImGui.menuItem(l, s ?: "", a).also { k("m:", l) }
    fun menuItem(l: String, s: String?, a: Boolean, b: Boolean): Boolean = ImGui.menuItem(l, s ?: "", a, b).also { k("m:", l) }
    fun beginMenu(l: String): Boolean = ImGui.beginMenu(l).also { k("m:", l) }
    fun beginMenu(l: String, b: Boolean): Boolean = ImGui.beginMenu(l, b).also { k("m:", l) }
    fun selectable(l: String): Boolean = ImGui.selectable(l).also { k("s:", l) }
    fun selectable(l: String, a: Boolean): Boolean = ImGui.selectable(l, a).also { k("s:", l) }
    fun selectable(l: String, a: Boolean, f: Int): Boolean = ImGui.selectable(l, a, f).also { k("s:", l) }
    fun selectable(l: String, a: Boolean, f: Int, w: Float, h: Float): Boolean = ImGui.selectable(l, a, f, w, h).also { k("s:", l) }
    fun button(l: String): Boolean = ImGui.button(l).also { k("b:", l) }
    fun button(l: String, w: Float, h: Float): Boolean = ImGui.button(l, w, h).also { k("b:", l) }
    fun smallButton(l: String): Boolean = ImGui.smallButton(l).also { k("b:", l) }
}
