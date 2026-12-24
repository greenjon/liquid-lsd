package llm.slop.liquidlsd.ui

import imgui.ImGui
import imgui.flag.ImGuiCond
import imgui.flag.ImGuiWindowFlags
import imgui.flag.ImGuiCol
import llm.slop.liquidlsd.rendering.Deck
import llm.slop.liquidlsd.rendering.Mixer
import llm.slop.liquidlsd.presets.DeckSlot
import llm.slop.liquidlsd.presets.PresetManager

/** The three answers of the "unsaved changes on this deck" modal. */
enum class DeckConfirmChoice { SAVE, DISCARD, CANCEL }

/** What a controller needs from the dirty-deck modal: whether it is up, and a way to answer it. */
interface DeckConfirmPrompt {
    val deckConfirmPending: Boolean

    /** Answers the pending modal; applied on the next draw. No-op when nothing is pending. */
    fun answerDeckConfirm(choice: DeckConfirmChoice)
}

class PopupManager(
    private val onTriggerExit: () -> Unit,
    private val onSaveDeck: (String, Deck, Boolean) -> Unit
) : DeckConfirmPrompt {
    companion object {
        var globalPendingMidiWarning = false
    }

    var pendingOpenExitPopup = false
    var pendingOpenMidiWarningPopup = false

    private var pendingConfirmDeck: Deck? = null
    private var pendingConfirmLabel: String? = null
    private var pendingConfirmCallback: (() -> Unit)? = null
    private var pendingConfirmCancel: (() -> Unit)? = null


    private val dontAskAgain = imgui.type.ImBoolean(false)

    fun requestDeckConfirm(deck: Deck, label: String, onProceed: () -> Unit, onCancel: () -> Unit = {}) {
        // A second request replaces the first, which is therefore cancelled.
        pendingConfirmCancel?.invoke()
        dontAskAgain.set(false)
        pendingConfirmCancel = onCancel
        pendingConfirmDeck = deck
        pendingConfirmLabel = label
        pendingConfirmCallback = onProceed
    }

    override val deckConfirmPending: Boolean get() = pendingConfirmDeck != null && pendingConfirmCallback != null

    private var midiChoice: DeckConfirmChoice? = null

    override fun answerDeckConfirm(choice: DeckConfirmChoice) {
        if (deckConfirmPending) midiChoice = choice
    }

    fun clearDeckConfirm() {
        midiChoice = null
        pendingConfirmDeck = null
        pendingConfirmLabel = null
        pendingConfirmCallback = null
        pendingConfirmCancel = null
    }

    fun drawExitPopup(mixer: Mixer, displayW: Float, displayH: Float) {
        ImGui.setNextWindowPos(
            displayW * 0.5f, displayH * 0.5f,
            ImGuiCond.Appearing, 0.5f, 0.5f
        )
        
        val flags = ImGuiWindowFlags.AlwaysAutoResize or
                    ImGuiWindowFlags.NoMove            or
                    ImGuiWindowFlags.NoCollapse

        if (ImGui.beginPopupModal("Exit Liquid LSD?##confirm", flags)) {
            ImGui.text("Are you sure you want to exit?")
            ImGui.text("Accidentally exiting during a show would be bad!")
            ImGui.spacing()
            ImGui.separator()
            ImGui.spacing()

            if (ButtonChrome.button("Exit", 120f, 0f)) {
                onTriggerExit()
                ImGui.closeCurrentPopup()
            }
            ImGui.sameLine()
            if (ButtonChrome.button("Cancel", 120f, 0f)) {
                ImGui.closeCurrentPopup()
            }
            ImGui.endPopup()
        }
    }

    fun drawMidiWarningPopup(displayW: Float, displayH: Float) {
        ImGui.setNextWindowPos(
            displayW * 0.5f, displayH * 0.5f,
            ImGuiCond.Appearing, 0.5f, 0.5f
        )
        // Auto-resize alone shrinks wrapped text to a one-word-wide column; fix the width, let the height fit.
        val w = 460f.coerceAtMost((displayW - 48f).coerceAtLeast(260f))
        ImGui.setNextWindowSizeConstraints(w, 0f, w, Float.MAX_VALUE)

        val flags = ImGuiWindowFlags.AlwaysAutoResize or
                    ImGuiWindowFlags.NoMove            or
                    ImGuiWindowFlags.NoCollapse

        if (ImGui.beginPopupModal("No MIDI Devices Connected##midi_warning", flags)) {
            ImGui.textWrapped("There are currently no MIDI input devices detected by the system.")
            ImGui.spacing()
            ImGui.textWrapped("You can still map parameters by clicking them, but you will need")
            ImGui.textWrapped("to plug in a MIDI hardware controller to send actual control values.")
            ImGui.spacing()
            ImGui.pushStyleColor(ImGuiCol.Text, TangoPalette.TEXT_WARN.u32())
            ImGui.textWrapped("A background watchdog is active. Plugging in a MIDI controller")
            ImGui.textWrapped("will automatically activate it within a few seconds.")
            ImGui.popStyleColor()
            ImGui.spacing()
            ImGui.separator()
            ImGui.spacing()
            
            if (ButtonChrome.button("OK", ImGui.getContentRegionAvailX(), 0f)) {
                ImGui.closeCurrentPopup()
            }
            ImGui.endPopup()
        }
    }

    fun drawDeckConfirmPopups(session: llm.slop.liquidlsd.SessionContext, mixer: Mixer) {
        val deck = pendingConfirmDeck ?: return
        val label = pendingConfirmLabel ?: "Deck"
        val onProceed = pendingConfirmCallback ?: return

        val popupId = "Save Changes $label?##confirm"
        ImGui.openPopup(popupId)

        if (ImGui.beginPopupModal(popupId, ImGuiWindowFlags.AlwaysAutoResize)) {
            ImGui.text("You have unsaved changes in $label. Save before proceeding?")
            ImGui.spacing()

            // Mouse buttons and the controller (answerDeckConfirm) feed the same choice; it is applied here so closeCurrentPopup targets this modal.
            // Enter = Save (the default); Esc already cancels through the global back path ([NavigationSurface.back]).
            var choice = midiChoice
            if (!ImGui.isWindowAppearing() && ModalKeys.confirmPressed()) choice = DeckConfirmChoice.SAVE
            if (ButtonChrome.button("Save", 120f, 0f)) choice = DeckConfirmChoice.SAVE
            itemTooltip("Save the deck's preset, then go on (Enter).")
            ImGui.sameLine()
            if (ButtonChrome.button("Discard", 120f, 0f)) choice = DeckConfirmChoice.DISCARD
            itemTooltip("Drop the unsaved changes and go on.")
            ImGui.sameLine()
            if (ButtonChrome.button("Cancel", 120f, 0f)) choice = DeckConfirmChoice.CANCEL
            itemTooltip("Keep the deck as it is (Esc).")
            ImGui.textDisabled("Controller: side 2 or knob tap = Save, side 3 or shift+tap = Discard, back = Cancel")
            when (choice) {
                DeckConfirmChoice.SAVE -> {
                    val activeName = DeckSlot.of(deck, mixer)?.let { session.presetManager.activePreset(it) }
                    // A deck with no preset name (e.g. a fresh generator) gets a name no existing preset has, never overwriting an older one.
                    val saveName = activeName ?: DeckPresetController.freePresetName("Untitled_${label.replace(" ", "")}", FileSystemManager.getPresetsRoot())
                    onSaveDeck(saveName, deck, deck === mixer.deckA)
                    onProceed()
                    clearDeckConfirm()
                    ImGui.closeCurrentPopup()
                }
                DeckConfirmChoice.DISCARD -> {
                    if (dontAskAgain.get()) {
                        session.uiTheme.manualLoadDirtyBehavior = UITheme.ManualLoadDirtyBehavior.DISCARD
                        AppPreferencesStore.savePreferences()
                    }
                    onProceed()
                    clearDeckConfirm()
                    ImGui.closeCurrentPopup()
                }
                DeckConfirmChoice.CANCEL -> {
                    val onCancel = pendingConfirmCancel
                    clearDeckConfirm()
                    onCancel?.invoke()
                    ImGui.closeCurrentPopup()
                }
                null -> {}
            }
            ImGui.spacing()
            ImGui.checkbox("Don't ask again (always discard; Ctrl+Z undoes preset/generator loads; change in Preferences)", dontAskAgain)
            ImGui.endPopup()
        }
    }

    var pendingOpenRestoreDefaultsPopup = false

    fun drawRestoreDefaultsPopup() {
        if (pendingOpenRestoreDefaultsPopup) {
            ImGui.openPopup("Restore Factory Presets?##restore_defaults")
            pendingOpenRestoreDefaultsPopup = false
        }

        if (ImGui.beginPopupModal("Restore Factory Presets?##restore_defaults", ImGuiWindowFlags.AlwaysAutoResize)) {
            ImGui.textWrapped("This will restore any missing factory presets, FX chains, transition presets, playlists and Styles from the application bundle into your library.")
            ImGui.spacing()
            ImGui.textDisabled("Note: Your custom presets and modifications will not be overwritten.")
            ImGui.spacing()
            ImGui.separator()
            ImGui.spacing()

            if (ButtonChrome.button("Restore Defaults", 130f, 0f)) {
                ToastOverlay.show(restoreSummary(FileSystemManager.restoreFactoryPresets()))
                ImGui.closeCurrentPopup()
            }
            ImGui.sameLine()
            if (ButtonChrome.button("Cancel", 80f, 0f)) {
                ImGui.closeCurrentPopup()
            }
            ImGui.endPopup()
        }
    }
}

/** What Restore put back, every kind it restores, or that nothing was missing. */
internal fun restoreSummary(res: FileSystemManager.LibrarySeedResult): String {
    val parts = listOf(
        res.presetsExtracted to "preset", res.playlistsExtracted to "playlist", res.fxChainsExtracted to "FX chain",
        res.transitionsExtracted to "transition preset", res.transitionPlaylistsExtracted to "transition playlist",
        res.stylesExtracted to "Style",
    ).filter { it.first > 0 }.map { (n, what) -> "$n $what${if (n == 1) "" else "s"}" }
    val failed = if (res.failed == 0) null
    else "Couldn't restore ${res.failed} factory file${if (res.failed == 1) "" else "s"}: check the library folder's disk space and permissions."
    val restored = if (parts.isEmpty()) null else "Restored ${parts.joinToString(", ")}."
    return listOfNotNull(restored, failed).joinToString(" ").ifEmpty { "Nothing to restore: every factory item is in your library." }
}
