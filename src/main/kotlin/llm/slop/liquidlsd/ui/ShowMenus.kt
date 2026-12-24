package llm.slop.liquidlsd.ui

import imgui.ImGui
import imgui.flag.ImGuiCol
import imgui.flag.ImGuiWindowFlags
import imgui.type.ImString
import llm.slop.liquidlsd.SessionContext
import llm.slop.liquidlsd.midi.MidiLearnTarget
import llm.slop.liquidlsd.osc.OscLearnState
import llm.slop.liquidlsd.osc.OscMappingManager
import llm.slop.liquidlsd.parameters.ModulatableParameter
import llm.slop.liquidlsd.presets.ShowFiles
import llm.slop.liquidlsd.presets.ShowKind
import llm.slop.liquidlsd.rendering.Mixer
import llm.slop.liquidlsd.tour.Ui
import llm.slop.liquidlsd.tour.WidgetRegistry

/**
 * The Set and Style menus on the Library's tab line, where they show on every Perform page and in the Library view. Each button names
 * the loaded item, with a `*` while the queues or triggers differ from its file; its menu loads, saves, renames, deletes and learns.
 */
internal object ShowMenus {
    private const val GAP = 6f
    private const val MAX_W = 190f
    /** Narrower than this and the buttons are left out, as the bound chip's row buttons are. */
    private const val MIN_W = 96f

    private enum class Dialog { NAME, DELETE }

    /** One menu's cached label and what its dialogs are about. */
    private class Menu(val kind: ShowKind, val next: (Mixer) -> ModulatableParameter, val prev: (Mixer) -> ModulatableParameter) {
        val key = kind.name.lowercase()
        val popupId = "##show_menu_$key"
        var shownName: String? = null
        var shownDirty = false
        var shownW = -1f
        var label = ""
        var tooltip = ""
    }

    private val menus = listOf(
        Menu(ShowKind.SET, { it.setNext }, { it.setPrev }),
        Menu(ShowKind.STYLE, { it.styleNext }, { it.stylePrev })
    )

    private val nameBuffer = ImString(128)
    private var pendingDialog: Dialog? = null
    private var dialogKind = ShowKind.SET
    /** The item being renamed, or null when the name dialog saves. */
    private var renaming: String? = null
    private var deleting = ""

    /** Draws both buttons from the cursor, if they fit before [maxX] (window coordinates). */
    fun draw(session: SessionContext, mixer: Mixer, btnH: Float, yOffset: Float, maxX: Float) {
        ImGui.sameLine(0f, 14f)
        val w = minOf(MAX_W, (maxX - ImGui.getCursorPosX() - GAP) / 2f)
        if (w < MIN_W) return
        for ((i, m) in menus.withIndex()) {
            if (i > 0) ImGui.sameLine(0f, GAP)
            ImGui.setCursorPosY(yOffset)
            session.uiTheme.withFont(UITheme.FontLevel.BODY) {
                if (ButtonChrome.button(label(m, mixer, w), w, btnH)) {
                    ShowFiles.refresh(m.kind)
                    ImGui.openPopup(m.popupId)
                }
            }
            WidgetRegistry.note { "show_menu_" + m.key }
            itemTooltip(m.tooltip)
            drawMenu(session, mixer, m)
        }
    }

    private fun label(m: Menu, mixer: Mixer, w: Float): String {
        val name = ShowFiles.loaded(m.kind)
        val dirty = ShowFiles.isDirty(m.kind, mixer)
        if (m.label.isEmpty() || name != m.shownName || dirty != m.shownDirty || w != m.shownW) {
            m.shownName = name
            m.shownDirty = dirty
            m.shownW = w
            val text = "${m.kind.label}: ${name ?: "none"}${if (dirty) " *" else ""}"
            m.label = TextFit.ellipsize(text, w - 34f) + " ${Icons.CHEVRON_DOWN}##show_${m.key}"
            m.tooltip = tooltip(m)
        }
        return m.label
    }

    private fun tooltip(m: Menu): String {
        val what = if (m.kind == ShowKind.SET)
            "Set: what plays. Saves the contents of all five queues and puts them back together. The picture stays; the new queues start at the next advance."
        else "Style: how it moves. Saves the modulation on the randomize and queue triggers, Auto on or off, and the crossfade time. It changes at once."
        val name = m.shownName ?: return what
        return "$what\n\nLoaded: $name" + if (m.shownDirty) " (changed since it was saved)" else ""
    }

    private fun drawMenu(session: SessionContext, mixer: Mixer, m: Menu) {
        pushOpenDropdownPadding()
        if (ImGui.beginPopup(m.popupId)) {
            pushOpenDropdownFont()
            val loaded = ShowFiles.loaded(m.kind)
            val names = ShowFiles.names(m.kind)
            if (names.isEmpty()) ImGui.textDisabled("No ${m.kind.label}s saved yet")
            for (name in names) if (Ui.menuItem(name, "", name == loaded)) ShowFiles.load(m.kind, name)
            ImGui.separator()
            if (Ui.menuItem("${Icons.SAVE} Save", null, false, loaded != null)) ShowFiles.save(m.kind, loaded!!, mixer)
            itemTooltip(if (m.kind == ShowKind.SET) "Write the queues as they are now to this Set." else "Write the triggers, Auto and crossfade time as they are now to this Style.")
            if (Ui.menuItem("Save As...")) openName(m.kind, null, loaded ?: "")
            if (Ui.menuItem("Rename...", null, false, loaded != null)) openName(m.kind, loaded, loaded!!)
            if (Ui.menuItem("${Icons.TRASH} Delete...", null, false, loaded != null)) {
                dialogKind = m.kind
                deleting = loaded!!
                pendingDialog = Dialog.DELETE
            }
            ImGui.separator()
            learnMenu(session, mixer, "Previous ${m.kind.label}", "Mixer/${m.key}Prev", m.prev) { ShowFiles.step(m.kind, -1) }
            learnMenu(session, mixer, "Next ${m.kind.label}", "Mixer/${m.key}Next", m.next) { ShowFiles.step(m.kind, 1) }
            popOpenDropdownFont()
            ImGui.endPopup()
        }
        popOpenDropdownPadding()
    }

    /** One step trigger: fire it, or learn the MIDI / OSC control that does. The same mapping shows on the MST > CTRL tab. */
    private fun learnMenu(session: SessionContext, mixer: Mixer, title: String, key: String, param: (Mixer) -> ModulatableParameter, fire: () -> Unit) {
        if (!Ui.beginMenu(title)) return
        if (Ui.menuItem("Go")) fire()
        ImGui.separator()
        val state = session.parametersState
        if (Ui.menuItem("${Icons.SETTINGS} MIDI Learn")) {
            state.startMidiLearn(MidiLearnTarget.BaseValueSlider(paramKey = key, label = title, param = param(mixer), min = 0f, max = 1f))
            ToastOverlay.show("MIDI Learn: press the control for $title")
        }
        if (Ui.menuItem("${Icons.TRASH} Clear MIDI Mapping", null, false, session.midiMappingManager.getMappingForParameter(key) != null)) {
            session.midiMappingManager.removeMapping(key)
            session.midiMappingManager.saveActiveProfile()
        }
        if (Ui.menuItem("${Icons.ACTIVITY} OSC Learn")) OscLearnState.startLearn(key, 0f, 1f, title)
        val address = OscMappingManager.getAddressForParameter(key)
        if (Ui.menuItem("${Icons.TRASH} Clear OSC Mapping", null, false, address != null)) {
            OscMappingManager.removeMapping(address!!)
            OscMappingManager.saveActiveProfile()
        }
        ImGui.endMenu()
    }

    /** Whether [name] is another item's. [old], the item being renamed, is not another: its capitals can change. */
    internal fun nameTaken(names: List<String>, name: String, old: String?): Boolean =
        name != old && names.any { it != old && it.equals(name, ignoreCase = true) }

    private fun openName(kind: ShowKind, from: String?, text: String) {
        dialogKind = kind
        renaming = from
        nameBuffer.set(text)
        pendingDialog = Dialog.NAME
    }

    /** The name and delete dialogs. Drawn outside the tab line, so they stay up whatever it shows. */
    fun drawDialogs(mixer: Mixer) {
        pendingDialog?.let { ImGui.openPopup(if (it == Dialog.NAME) NAME_POPUP else DELETE_POPUP) }
        pendingDialog = null
        if (ImGui.beginPopupModal(NAME_POPUP, ImGuiWindowFlags.AlwaysAutoResize)) {
            val old = renaming
            ImGui.text(if (old != null) "Rename the ${dialogKind.label} '$old'" else if (dialogKind == ShowKind.SET) "Save the five queues as a Set" else "Save the triggers and timing as a Style")
            ImGui.separator()
            ModalKeys.focusOnOpen()
            ImGui.inputText("Name", nameBuffer)
            val name = nameBuffer.get().trim()
            val taken = nameTaken(ShowFiles.names(dialogKind), name, old)
            var ok = NameCheck.ok(nameBuffer.get())
            if (taken) {
                // A rename never replaces another item; saving over one is how it is updated.
                if (old != null) ok = false
                ImGui.pushStyleColor(ImGuiCol.Text, TangoPalette.TEXT_WARN.u32())
                ImGui.text(if (old != null) "There is already a ${dialogKind.label} with that name." else "Replaces the ${dialogKind.label} with that name.")
                ImGui.popStyleColor()
            }
            val answer = ModalKeys.answer()
            if ((ButtonChrome.button(if (old != null) "Rename" else "Save", 120f, 0f) || answer == true) && ok) {
                // Saving over "My Set" as "my set" must not leave two files where the system tells them apart.
                val target = if (old == null) ShowFiles.names(dialogKind).firstOrNull { it.equals(name, ignoreCase = true) } ?: name else name
                if (old == null) ShowFiles.save(dialogKind, target, mixer) else if (name != old) ShowFiles.rename(dialogKind, old, name)
                ImGui.closeCurrentPopup()
            }
            ImGui.sameLine()
            if (ButtonChrome.button("Cancel", 120f, 0f) || answer == false) ImGui.closeCurrentPopup()
            ImGui.endPopup()
        }
        if (ImGui.beginPopupModal(DELETE_POPUP, ImGuiWindowFlags.AlwaysAutoResize)) {
            ImGui.text("Delete the ${dialogKind.label} '$deleting'?")
            ImGui.textDisabled(if (dialogKind == ShowKind.SET) "The queues stay as they are." else "The triggers stay as they are.")
            ImGui.separator()
            val answer = ModalKeys.answer()
            if (ButtonChrome.button("Delete", 120f, 0f) || answer == true) {
                ShowFiles.delete(dialogKind, deleting)
                ImGui.closeCurrentPopup()
            }
            ImGui.sameLine()
            if (ButtonChrome.button("Cancel", 120f, 0f) || answer == false) ImGui.closeCurrentPopup()
            ImGui.endPopup()
        }
    }

    private const val NAME_POPUP = "Name##ShowNamePopup"
    private const val DELETE_POPUP = "Delete##ShowDeletePopup"
}
