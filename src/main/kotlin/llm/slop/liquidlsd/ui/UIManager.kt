package llm.slop.liquidlsd.ui

import llm.slop.liquidlsd.presets.DeckChange
import llm.slop.liquidlsd.presets.DeckOps
import llm.slop.liquidlsd.presets.ShowFiles
import llm.slop.liquidlsd.presets.ShowKind
import llm.slop.liquidlsd.ui.shortcuts.ShortcutManager
import imgui.ImGui
import imgui.flag.ImGuiCol
import imgui.flag.ImGuiConfigFlags
import imgui.flag.ImGuiWindowFlags
import java.io.File
import llm.slop.liquidlsd.rendering.Deck
import llm.slop.liquidlsd.rendering.Mandala
import llm.slop.liquidlsd.rendering.MandalaLibrary
import llm.slop.liquidlsd.rendering.MandalaRatio





import llm.slop.liquidlsd.rendering.Mixer
import llm.slop.liquidlsd.rendering.Renderer
import llm.slop.liquidlsd.rendering.VisualSource
import llm.slop.liquidlsd.presets.PresetManager
import kotlin.math.roundToInt
import mu.KotlinLogging
import org.lwjgl.opengl.GL33.*
import imgui.gl3.ImGuiImplGl3
import imgui.glfw.ImGuiImplGlfw
import llm.slop.liquidlsd.parameters.ModulatableParameter
import llm.slop.liquidlsd.presets.PlayQueueManager
import llm.slop.liquidlsd.ui.browser.BrowserPopupHandler

/**
 * Manages the ImGui overlay for desktop control.
 */
class UIManager(
    private val windowHandle: Long,
    val session: llm.slop.liquidlsd.SessionContext,
    private val onToggleOutputWindow: () -> Unit = {},
    private val isOutputWindowOpen: () -> Boolean = { false },
    var isUiLabMode: Boolean = false
) {
    private val logger = KotlinLogging.logger {}
    private val uiLabPanel = UiLabPanel()
    private val imguiGlfw = ImGuiImplGlfw()
    private val imguiGl3 = ImGuiImplGl3()

    // Chained GLFW mouse button callback and single-frame latch to prevent fast clicks
    // (e.g. ThinkPad trackpoint middle hardware button tap) from being missed.
    private val pendingMousePress = BooleanArray(5)
    private var prevMouseButtonCallback: org.lwjgl.glfw.GLFWMouseButtonCallback? = null

    // Clean default style to reset size attributes before scaling
    private var defaultStyle: imgui.ImGuiStyle

    // Font rebuild must happen between frames (atlas is locked during a frame).
    // Store rebuild request flag here; it is consumed at the top of the next render().
    private var pendingFontRebuild = false

    fun openPreferences(category: PreferencesPanel.Category? = null) {
        if (category == null && PreferencesPanel.isOpen) {
            PreferencesPanel.close()
        } else {
            PreferencesPanel.open(category)
        }
    }


    private val parametersState: ParametersState = session.parametersState

    private val popupManager: PopupManager = PopupManager(
        onTriggerExit = { if (llm.slop.liquidlsd.tour.TestHooks.monkey) println("TOUR_EXIT_REQUEST") else org.lwjgl.glfw.GLFW.glfwSetWindowShouldClose(windowHandle, true) },
        onSaveDeck = { name, deck, isDeckA -> currentMixer?.let { deckPresetController.saveDeckPreset(it, name, deck, isDeckA) } }
    )

    val deckPresetController = DeckPresetController(session, popupManager)

    val windowFrameController = WindowFrameController(windowHandle)

    private val menuBar = MenuBar(
        popupManager = popupManager,
        parametersState = parametersState,
        onTriggerExitFlow = { triggerExitFlow() },
        onOpenPreferences = {
            openPreferences(null)
        },
        onOpenAudioEngineMonitor = {
            openPreferences(PreferencesPanel.Category.AUDIO_ENGINE)
        },
        onToggleOutputWindow = onToggleOutputWindow,
        isOutputWindowOpen = isOutputWindowOpen,
        windowFrameController = windowFrameController
    )

    private val missingItemsPanel = MissingItemsPanel()

    init {
        if (session.uiTheme.checkUpdatesOnStartup && !llm.slop.liquidlsd.update.UpdateChecker.hasCheckedOnStartup) {
            llm.slop.liquidlsd.update.UpdateChecker.hasCheckedOnStartup = true
            // No popup: an available update surfaces as the menu-bar icon (MenuBar), which opens UpdatePromptModal.
            llm.slop.liquidlsd.update.UpdateChecker.checkForUpdatesAsync(isManualCheck = false)
        }
    }

    private var currentMixer: Mixer? = null

    init {
        // DeckOps lives below the UI layer, so everything it needs from here is injected.
        DeckOps.mixerProvider = { currentMixer }
        DeckOps.prompt = { slot, proceed, cancel ->
            val mixer = currentMixer
            when {
                mixer == null -> proceed()
                // Trying sources one after another in a deck's pair view asks once; Ctrl+Z still undoes each load.
                parametersState.skipsDirtyPrompt(slot.name) -> proceed()
                else -> popupManager.requestDeckConfirm(slot.deck(mixer), slot.label, { parametersState.noteDirtyPromptAnswered(slot.name); proceed() }, cancel)
            }
        }
        ShowFiles.undoSink = { restore -> parametersState.pushUndoState(ParametersUndoSnapshot(emptyMap(), restore)) }
        DeckOps.undoSink = { restore -> currentMixer?.let { ParametersUndo.pushUndoState(parametersState, it, restore) } }
        llm.slop.liquidlsd.presets.FxOps.undoSink = DeckOps.undoSink
        llm.slop.liquidlsd.presets.TransitionOps.undoSink = DeckOps.undoSink
        DeckOps.postApply = { slot, change ->
            if (change is DeckChange.Source) {
                parametersState.clearSelection()
                parametersState.setDeckSubTab(slot.label, "SRC")
            }
        }
    }

    private var lastWindowTitle: String? = null


    init {
        instance = this
        logger.info { "Initializing ImGui..." }
        ImGui.createContext()
        val io = ImGui.getIO()
        io.addConfigFlags(ImGuiConfigFlags.NavEnableKeyboard)
        // Tour renders must not inherit (or leave behind) window layout from imgui.ini.
        if (AppPreferencesStore.persistenceDisabled) io.iniFilename = null

        // Load semantic fonts before the GL3 backend initialises so the atlas
        // is ready for the backend to upload on its first render call.
        session.uiTheme.loadFonts(io)

        // Save the default style right after context initialization so we can revert sizes
        defaultStyle = imgui.ImGuiStyle().apply {
            setFrameBorderSize(1.0f)
            setFrameRounding(3.0f)
            setPopupBorderSize(1.0f)
            setPopupRounding(4.0f)
            setScrollbarSize(10.0f)
            setScrollbarRounding(5.0f)
            setSeparatorSize(1.0f)
            setSeparatorTextBorderSize(1.0f)
        }

        // Scale style sizes proportionally to the loaded baseSize relative to the baseline of 15f
        UIThemeStyler.scaleStyleFromDefault(defaultStyle, session.uiTheme.baseSize)

        // Darken the modal backdrop for a more dramatic VJ-app feel.
        ImGui.getStyle().setColor(
            imgui.flag.ImGuiCol.ModalWindowDimBg,
            0f, 0f, 0f, 0.72f
        )

        imguiGlfw.init(windowHandle, true)
        imguiGl3.init("#version 150")

        // Intercept GLFW mouse button events so short click-and-release taps
        // (such as TrackPoint middle hardware buttons on Linux / libinput)
        // are never swallowed if a release event arrives before the next ImGui frame.
        prevMouseButtonCallback = org.lwjgl.glfw.GLFW.glfwSetMouseButtonCallback(windowHandle) { win, button, action, mods ->
            if (button in 0..4 && action == org.lwjgl.glfw.GLFW.GLFW_PRESS) {
                pendingMousePress[button] = true
            }
            prevMouseButtonCallback?.invoke(win, button, action, mods)
        }

        // MIDI learn events arrive via MidiEngine.receivedCcEvents (a ConcurrentLinkedQueue)
        // and are processed each frame at the top of render(). No direct callback hook needed.

        logger.info { "UIManager initialized" }
    }

    private val deckControlPanel = DeckControlPanel(parametersState)

    private val deckUtilityAction = { mode: Int, scope: llm.slop.liquidlsd.presets.DeckScope, from: Deck, to: Deck ->
        val mixer = currentMixer
        if (mixer != null) {
            deckPresetController.handleUtilityAction(mixer, mode, scope, from, to)
        }
    }

    private val mixerPanel = MixerPanel(
        parametersState = parametersState,
        drawDeckControls = { mixer, label, deck, width, height, isDeckA ->
            deckControlPanel.drawDeckControls(session, mixer, label, deck, width, height, isDeckA, deckUtilityAction)
        }
    )

    private val performanceMatrixPanel = PerformanceMatrixPanel()
    /** The hardware Clock knob: ring = tempo over the tracker's search range, LED = beat pulse, push = tap. */
    private val clockKnob = ClockKnobFeed(
        totalBeats = { session.cvRegistry.getSynchronizedTotalBeats() },
        bpm = { session.audioEngine.getEstimatedBpm() },
        bpmFloor = { session.audioEngine.beatDetector.settings.bpmSearchFloor.toFloat() },
        bpmCeiling = { session.audioEngine.beatDetector.settings.bpmSearchCeiling.toFloat() },
        tap = { session.tapTempoController.tap() },
        beatsPerBar = { session.cvRegistry.beatsPerBar }
    )

    /** The controller surfaces, built once per [Mixer] (the knob surface's row cache then holds across frames). */
    private var surfaceMixer: Mixer? = null
    private var navSurface: NavigationSurface? = null
    private var performSurface: PerformSurface? = null

    private fun navSurfaceFor(mixer: Mixer): NavigationSurface {
        if (mixer !== surfaceMixer) {
            surfaceMixer = mixer
            val nav = NavigationSurface(session, parametersState, mixer, performanceMatrixPanel.ctx, popupManager)
            navSurface = nav
            performSurface = PerformSurface(session.uiTheme, performanceMatrixPanel.ctx, parametersState, mixer, nav, clockKnob)
        }
        return navSurface!!
    }

    private fun performSurfaceFor(mixer: Mixer): PerformSurface {
        navSurfaceFor(mixer)
        return performSurface!!
    }

    private var devEditBrowseOpened = false

    /**
     * Dev aid for screenshots: `-Dlsd.editBrowse=gen|chain|fx1|fx2|fx3|trans` opens Deck A's (or Master's) pair view on that Browse target
     * once; `chainview` / `chainload` open Deck A's Chain view, playing or loading.
     */
    private fun openDevEditBrowse() {
        if (devEditBrowseOpened) return
        devEditBrowseOpened = true
        val tab = System.getProperty("lsd.editBrowse") ?: return
        when (tab) {
            "gen" -> parametersState.openGenBrowse(llm.slop.liquidlsd.macro.MacroEngine.DECK_A, "Deck A")
            "trans" -> parametersState.openTransitionBrowse()
            "chain" -> parametersState.openFxChainBrowse(llm.slop.liquidlsd.macro.MacroEngine.DECK_A, "Deck A", null)
            "chainview" -> parametersState.enterChainView("A")
            "chainload" -> { parametersState.enterChainView("A"); parametersState.toggleChainBrowse() }
            else -> parametersState.openFxChainBrowse(llm.slop.liquidlsd.macro.MacroEngine.DECK_A, "Deck A", tab.removePrefix("fx").toInt() - 1)
        }
    }

    /** Set only in tour mode: injects synthetic input and draws the cursor overlay. */
    var tour: llm.slop.liquidlsd.tour.TourRunner? = null
        set(value) {
            field = value
            value?.parametersState = parametersState
        }

    /**
     * Applies this frame's MIDI and CV input before the frame renders (Main calls it ahead of the rendering phase, and even when
     * [render] is skipped, e.g. a minimised window). Keyboard shortcuts stay in [render]: ImGui key state is only fresh after a new frame.
     */
    fun processInput(mixer: Mixer) {
        currentMixer = mixer
        // Drain all MIDI events queued by the MIDI receiver thread and dispatch MIDI-learn /
        // global actions (queue next/prev, bg-queue next/prev, tap tempo) / parameter bindings.
        val navSurface = navSurfaceFor(mixer)
        val performSurface = performSurfaceFor(mixer)
        navSurface.sampleBrowsing()
        LibraryNavigation.tickAutoPreview(session, mixer, parametersState, viewStateOf(session).maximized, llm.slop.liquidlsd.utils.TimeSource.getEpochMillis())
        val (midiCcDelta, bgMidiCcDelta, transMidiCcDelta, fxMidiDelta, fxBgMidiDelta, setMidiDelta, styleMidiDelta) = session.midiMappingManager.processGlobalMidiEvents(
            midiEnabled = session.uiTheme.midiEnabled,
            parametersState = parametersState,
            mixer = mixer,
            onTapTempo = { session.tapTempoController.tap() },
            knobSurface = performSurface,
            navSurface = navSurface
        )
        // Rings and LEDs of connected controllers (e.g. Midi Fighter Twister) mirror the Perform knobs.
        if (session.uiTheme.midiEnabled) {
            session.midiMappingManager.controllers.updateFeedback(
                performSurface,
                // In the pair view the device keeps whatever bank was pressed: the knobs follow the pair, not the page.
                activePageId = session.uiTheme.performancePageId.takeUnless { performSurface.pairFocused }
            )
        }

        val cvDelta = mixer.pollQueueAdvance(cvDrives = session.playQueueManager.isAutoVJEnabled)
        if (mixer.pollTapTempo()) {
            session.tapTempoController.tap()
        }
        val totalDelta = midiCcDelta + cvDelta
        session.playQueueManager.advanceBy(totalDelta.coerceIn(-MAX_QUEUE_STEPS_PER_FRAME, MAX_QUEUE_STEPS_PER_FRAME), mixer)

        val bgCvDelta = mixer.pollBgQueueAdvance(cvDrives = session.bgQueueManager.isAutoBGEnabled)
        val totalBgDelta = bgMidiCcDelta + bgCvDelta
        session.bgQueueManager.advanceBy(totalBgDelta.coerceIn(-MAX_QUEUE_STEPS_PER_FRAME, MAX_QUEUE_STEPS_PER_FRAME), mixer)

        val transCvDelta = mixer.pollTransQueueAdvance()
        val totalTransDelta = transMidiCcDelta + transCvDelta
        // Applying a transition only selects it, so a +3 delta can step three items (capped against runaway CV).
        repeat(kotlin.math.abs(totalTransDelta).coerceAtMost(MAX_QUEUE_STEPS_PER_FRAME)) {
            if (totalTransDelta > 0) llm.slop.liquidlsd.presets.TransitionQueueManager.advanceNext(mixer)
            else llm.slop.liquidlsd.presets.TransitionQueueManager.advancePrevious(mixer)
        }

        val fxAb = llm.slop.liquidlsd.presets.FXQueueManager
        stepFxQueue(fxAb, mixer, fxMidiDelta + mixer.pollFxQueueAdvance(cvDrives = fxAb.isAutoEnabled) + fxAb.takeAutoStep())
        val fxBg = llm.slop.liquidlsd.presets.FXBgQueueManager
        stepFxQueue(fxBg, mixer, fxBgMidiDelta + mixer.pollFxBgQueueAdvance(cvDrives = fxBg.isAutoEnabled) + fxBg.takeAutoStep())
        ShowFiles.step(ShowKind.SET, setMidiDelta + mixer.pollSetStep())
        ShowFiles.step(ShowKind.STYLE, styleMidiDelta + mixer.pollStyleStep())
    }

    fun render(mixer: Mixer, renderer: Renderer, displayWidth: Float, displayHeight: Float) {
        currentMixer = mixer
        openDevEditBrowse()

        // Update window title dynamically
        val title = "Liquid LSD - Libre Shader Decks"
        if (title != lastWindowTitle) {
            org.lwjgl.glfw.GLFW.glfwSetWindowTitle(windowHandle, title)
            lastWindowTitle = title
        }

        val keyDelta = processQueueKeyboardShortcuts()
        session.playQueueManager.advanceBy(keyDelta.coerceIn(-MAX_QUEUE_STEPS_PER_FRAME, MAX_QUEUE_STEPS_PER_FRAME), mixer)

        if (pendingFontRebuild) {
            pendingFontRebuild = false
            session.uiTheme.rebuildFonts(ImGui.getIO())
            imguiGl3.destroyFontsTexture()
            imguiGl3.createFontsTexture()
            logger.info { "Preset font size applied (presetNameScalePercent=${session.uiTheme.presetNameScalePercent}%)" }
        }

        imguiGlfw.newFrame()
        imguiGl3.newFrame()
        tour?.injectInput()
        for (i in 0..4) {
            if (pendingMousePress[i]) {
                ImGui.getIO().setMouseDown(i, true)
                pendingMousePress[i] = false
            }
        }
        ImGui.getIO().mouseWheelH = 0f // Horizontal scroll wheel is disabled globally across all UI panels
        ImGui.newFrame()
        UIThemeStyler.updateUiTransparency(session)
        windowFrameController.update()

        if (!session.uiTheme.outputViewEnabled) {
            menuBar.draw(session, mixer)

            if (popupManager.pendingOpenExitPopup) {
                ImGui.openPopup("Exit Liquid LSD?##confirm")
                popupManager.pendingOpenExitPopup = false
            }
            if (popupManager.pendingOpenMidiWarningPopup || PopupManager.globalPendingMidiWarning) {
                // Tour renders switch MIDI off on purpose and stand in for a connected controller, so they skip the warning.
                if (!llm.slop.liquidlsd.tour.WidgetRegistry.enabled) ImGui.openPopup("No MIDI Devices Connected##midi_warning")
                popupManager.pendingOpenMidiWarningPopup = false
                PopupManager.globalPendingMidiWarning = false
            }

            drawLayout(mixer, renderer, displayWidth, displayHeight)

            VideoExportModal.draw(session, mixer, renderer, displayWidth, displayHeight)

            popupManager.drawExitPopup(mixer, displayWidth, displayHeight)
            popupManager.drawDeckConfirmPopups(session, mixer)
            popupManager.drawMidiWarningPopup(displayWidth, displayHeight)
            popupManager.drawRestoreDefaultsPopup()

            NoteEditorModal.draw()
            SavePresetModal.draw(session)
            BrowserPopupHandler.drawDeleteAssetConfirmationPopup(mixer)
            UpdatePromptModal.draw(session)
            AboutModal.draw(session)

            missingItemsPanel.draw(session)

            PerformanceMacroStrip.drawFileBrowser(mixer)
        }

        // Drawn outside the Output View gate: a performer who arms "Learn OSC" and then flips to
        // Output View should still see feedback that Learn is waiting, rather than it silently
        // running with no visible indicator anywhere on screen.
        OscLearnStatusOverlay.draw(displayWidth, displayHeight)
        currentMixer?.let { MacroUndoTracker.update(session.parametersState, it, ImGui.isMouseDown(0)) }
        // Messages from loaders and other non-UI code, one at a time.
        ToastOverlay.pumpNotices()
        ToastOverlay.draw(displayWidth, displayHeight, llm.slop.liquidlsd.macro.MacroLearnState.getActiveStatus())

        handleKnobCursorLocking()
        LibraryPanel.endFrame()
        popupOpenFrameBefore = popupOpenLastFrame
        popupOpenLastFrame = ImGui.isPopupOpen("", imgui.flag.ImGuiPopupFlags.AnyPopupId or imgui.flag.ImGuiPopupFlags.AnyPopupLevel)

        tour?.drawOverlay()
        ImGui.render()
        imguiGl3.renderDrawData(ImGui.getDrawData())
    }

    /** Steps an FX queue by [delta], capped like the other queues: every step loads a chain. */
    private fun stepFxQueue(queue: llm.slop.liquidlsd.presets.FxQueueEngine, mixer: Mixer, delta: Int) {
        repeat(kotlin.math.abs(delta).coerceAtMost(MAX_QUEUE_STEPS_PER_FRAME)) {
            if (delta > 0) queue.advanceNext(session, mixer) else queue.advancePrevious(session, mixer)
        }
    }

    /** Whether any menu or popup was open at the last two checks (see the Esc handling below). */
    private var popupOpenLastFrame = false
    private var popupOpenFrameBefore = false

    /**
     * Handles the fixed set of keyboard shortcuts for driving the play queue and library
     * search, honoring the user's configured [UITheme.QueueKeyTrigger] binding. Returns the
     * net queue-navigation delta (-1/0/+1) produced by this frame's key presses; search-focus
     * and library-mode side effects are applied directly.
     */
    private fun processQueueKeyboardShortcuts(): Int {
        var keyDelta = 0
        // Esc takes the same path as the controller's back button ([NavigationSurface.back]; see DECISIONS.md).
        // Guarded so it never fires while a text/search input has keyboard focus.
        // A Library modal (Rename, Delete, ...) answers Esc itself, and an open menu or popup closes on it without also going back;
        // the unsaved-deck prompt is the exception, cancelled through back.
        // Esc in an empty Library search field is the exception: it leaves the field and goes back in the same press.
        val escFromEmptySearch = llm.slop.liquidlsd.ui.browser.BrowserPane.consumeEscapeFromEmptySearch()
        if (!ModalKeys.ownsEscape() && (escFromEmptySearch || shouldHandleEscape(ImGui.getIO().wantTextInput, ImGui.isKeyPressed(imgui.flag.ImGuiKey.Escape, false)))) {
            val mixer = currentMixer
            // ImGui has already closed the popup by the time this runs, so ask whether one was open just before.
            val popupOpen = popupOpenLastFrame || popupOpenFrameBefore
            if (mixer != null) {
                val surface = navSurfaceFor(mixer)
                if (!popupOpen || surface.confirming) surface.back()
            } else if (!popupOpen) BackNavigation.back(parametersState, null)
        }

        // Guarded so Ctrl+F / "/" don't hijack the library while a text field (e.g. a macro
        // knob's name, or a "/" typed into a preset name) has keyboard focus.
        val wantTextInput = ImGui.getIO().wantTextInput
        val isCtrlF = !wantTextInput && ImGui.getIO().keyCtrl && ImGui.isKeyPressed(imgui.flag.ImGuiKey.F, false)
        val isSlash = !wantTextInput && ImGui.isKeyPressed(imgui.flag.ImGuiKey.Slash, false)
        if (isCtrlF || isSlash) {
            LibraryPanel.show(session)
            LibraryPanel.focusActiveSearch()
        }

        if (ShortcutManager.isTriggered("show.set_next")) ShowFiles.step(ShowKind.SET, 1)
        if (ShortcutManager.isTriggered("show.set_prev")) ShowFiles.step(ShowKind.SET, -1)
        if (ShortcutManager.isTriggered("show.style_next")) ShowFiles.step(ShowKind.STYLE, 1)
        if (ShortcutManager.isTriggered("show.style_prev")) ShowFiles.step(ShowKind.STYLE, -1)

        if (!wantTextInput) {
            if (session.uiTheme.queueKeyTrigger != UITheme.QueueKeyTrigger.SPACE_BACKSPACE) {
                if (ImGui.isKeyPressed(imgui.flag.ImGuiKey.Space)) {
                    LibraryPanel.cycleMode(session)
                }
            }
            when (session.uiTheme.queueKeyTrigger) {
                UITheme.QueueKeyTrigger.ARROWS -> {
                    if (ImGui.isKeyPressed(imgui.flag.ImGuiKey.LeftArrow)) keyDelta -= 1
                    if (ImGui.isKeyPressed(imgui.flag.ImGuiKey.RightArrow)) keyDelta += 1
                }
                UITheme.QueueKeyTrigger.PAGE_UP_DOWN -> {
                    if (ImGui.isKeyPressed(imgui.flag.ImGuiKey.PageUp)) keyDelta -= 1
                    if (ImGui.isKeyPressed(imgui.flag.ImGuiKey.PageDown)) keyDelta += 1
                }
                UITheme.QueueKeyTrigger.SPACE_BACKSPACE -> {
                    if (ImGui.isKeyPressed(imgui.flag.ImGuiKey.Backspace)) keyDelta -= 1
                    if (ImGui.isKeyPressed(imgui.flag.ImGuiKey.Space)) keyDelta += 1
                }
                else -> {}
            }
        }
        return keyDelta
    }

    fun onContentScaleChanged(newScale: Float) {
        val clamped = newScale.coerceAtLeast(1.0f)
        logger.info { "Window content scale changed: ${clamped}x" }
    }

    fun applyPresetNameScale(newPct: Int) {
        val clamped = (kotlin.math.round(newPct / 10f) * 10).toInt().coerceIn(80, 120)
        if (clamped != session.uiTheme.presetNameScalePercent) {
            session.uiTheme.presetNameScalePercent = clamped
            pendingFontRebuild = true
            if (PreferencesPanel.isOpen) {
                PreferencesPanel.open(PreferencesPanel.activeCategory)
            }
            AppPreferencesStore.savePreferences()
            logger.info { "User preset name scale changed to: $clamped%, scheduling font rebuild" }
        }
    }

    fun adjustPresetNameScale(delta: Float) {
        val step = 10
        val currentPct = session.uiTheme.presetNameScalePercent
        val targetPct = (if (delta > 0) currentPct + step else currentPct - step).coerceIn(80, 120)
        applyPresetNameScale(targetPct)
    }

    fun triggerExitFlow() {
        session.uiTheme.outputViewEnabled = false
        popupManager.pendingOpenExitPopup = true
    }

    companion object {
        private var instance: UIManager? = null

        /** Most queue steps one frame will apply (transitions, A/B and BG), so a runaway CV can't spin a queue. */
        private const val MAX_QUEUE_STEPS_PER_FRAME = 8

        /**
         * Vertical gap in pixels between the bottom edge of the top title/menu bar
         * and the top edge of the workspace panels (Parameters, Properties, Mixer).
         * Provides a subtle visual separator between the application header and performance panels.
         */
        const val TITLE_BAR_PANEL_GAP = 2.0f

        fun triggerDeckEject(deck: Deck, isDeckA: Boolean = false, isDeckPV: Boolean = false) {
            val ui = instance ?: return
            val mixer = ui.currentMixer ?: return
            ui.deckPresetController.handleEjectDeck(mixer, deck, isDeckA, isDeckPV)
        }

        fun loadDeckPresetSafely(mixer: Mixer, deck: Deck, file: File) {
            val ui = instance ?: return
            ui.deckPresetController.loadDeckPresetSafely(mixer, deck, file)
        }

        fun newPresetSafely(mixer: Mixer, deck: Deck) {
            val ui = instance ?: return
            ui.deckPresetController.newPresetSafely(mixer, deck)
        }

        fun changeVisualSourceSafely(mixer: Mixer, deck: Deck, deckLabel: String, newSource: VisualSource, state: ParametersState) {
            val ui = instance ?: return
            ui.deckPresetController.changeVisualSourceSafely(mixer, deck, deckLabel, newSource, state)
        }
    }

    private fun drawLayout(mixer: Mixer, renderer: Renderer, displayWidth: Float, displayHeight: Float) {
        val safeW = displayWidth.coerceAtLeast(100f)
        val safeH = displayHeight.coerceAtLeast(100f)
        val titleBarH = MenuBar.calculateHeight(session)
        val menuBarH = titleBarH + TITLE_BAR_PANEL_GAP
        val contentH = (safeH - menuBarH).coerceAtLeast(50f)
        val noDecorate = ImGuiWindowFlags.NoResize or
                         ImGuiWindowFlags.NoMove or
                         ImGuiWindowFlags.NoCollapse or
                         ImGuiWindowFlags.NoBringToFrontOnFocus

        if (isUiLabMode) {
            ImGui.setNextWindowPos(0f, menuBarH)
            ImGui.setNextWindowSize(safeW, contentH)
            uiLabPanel.render(safeW, contentH)
            return
        }

        drawAssetManagementLayout(renderer, safeW, safeH, menuBarH, contentH, noDecorate)
    }

    private fun drawAssetManagementLayout(renderer: Renderer, displayWidth: Float, displayHeight: Float, menuBarH: Float, contentH: Float, noDecorate: Int) {
        val theme = session.uiTheme

        val style = ImGui.getStyle()
        val availHForMixer = (contentH - (style.getWindowPaddingY() * 2f)).coerceAtLeast(1f)
        val maxRightW = MixerLayoutCalculator.calculateMaxAllowedWindowWidth(
            availableHeight = availHForMixer,
            windowPaddingX = style.getWindowPaddingX(),
            textLineHeightWithSpacing = ImGui.getTextLineHeightWithSpacing(),
            frameHeightWithSpacing = ImGui.getFrameHeightWithSpacing(),
            itemSpacingY = style.getItemSpacingY(),
            aspectRatio = theme.renderAspectRatio
        )
        val maxAllowedRightW = (displayWidth - performanceMatrixPanel.calculateMinWidth(session)).coerceAtLeast(100f)
        val rightW = maxRightW.coerceIn(100f, maxAllowedRightW)

        val libraryW = (displayWidth - rightW).coerceAtLeast(100f)

        val libTitleBarH = session.uiTheme.withFont(UITheme.FontLevel.BODY) {
            (ImGui.getTextLineHeight() + 12f + (style.getWindowBorderSize() * 2f)).coerceAtLeast(32f)
        }

        // Three views: Library (FULL), Edit (a module in Deep Edit -- no Library at all), Perform (HALF).
        // The pair view and the full Library are different views: entering the Library by any route (menu, Ctrl+F, controller) leaves the pair.
        // Likewise an in-place binding of the Perform dock (remembered, so Esc returns to it), and one whose row a page edit took away.
        if (theme.libraryMode == UITheme.LibraryMode.FULL) parametersState.libraryWentFull()
        else if (parametersState.boundRowLeftPage()) parametersState.clearDockSelection()
        val isEditView = LibraryPanel.isEditView(session) || viewStateOf(session).pair
        // The Perform rows are a fixed height; the Library is whatever window height they leave.
        val halfLibraryH = (contentH - PerformanceMatrixPanel.PERFORM_TOP_H).coerceIn(libTitleBarH.coerceAtMost(contentH), contentH)
        val libraryH = when {
            theme.libraryMode == UITheme.LibraryMode.FULL -> contentH
            isEditView -> 0f
            else -> halfLibraryH
        }

        if (PreferencesPanel.isOpen) {
            PreferencesPanel.draw(
                session = session,
                posX = 0f,
                posY = menuBarH,
                width = libraryW,
                height = contentH,
                currentSize = session.uiTheme.baseSize,
                mixer = currentMixer,
                onPresetScaleChanged = { newPct -> applyPresetNameScale(newPct) },
                parametersState = parametersState
            )
        } else {
            if (theme.libraryMode != UITheme.LibraryMode.FULL) {
                val topH = (contentH - libraryH).coerceAtLeast(1f)

                // Sliders set this while hovered to suppress mouse-wheel scrolling of the panel under
                // them (Deep Edit's Properties reads it); clear it every frame before redrawing.
                CustomRangeSlider.isAnySliderHovered = false

                // PerformanceMatrixPanel fills the space left of the Mixer column, above the Library dock.
                ImGui.setNextWindowPos(0f, menuBarH)
                ImGui.setNextWindowSize(libraryW.coerceAtLeast(1f), topH)
                val perfFlags = noDecorate or ImGuiWindowFlags.NoScrollbar or ImGuiWindowFlags.NoTitleBar
                ImGui.pushStyleVar(imgui.flag.ImGuiStyleVar.WindowPadding, style.getWindowPaddingX(), PerformanceMatrixPanel.HOST_PAD_Y)
                val perfOpen = ImGui.begin("PerformanceMatrix", perfFlags)
                ImGui.popStyleVar()
                if (perfOpen) {
                    currentMixer?.let {
                        performanceMatrixPanel.draw(session, it, parametersState, deckPresetController)
                    }
                }
                ImGui.end()
            } else {
                currentMixer?.let { performanceMatrixPanel.handleKeysWhileHidden(parametersState, it) }
            }

            if (!isEditView) {
                drawLibraryDock(menuBarH, contentH, noDecorate, libraryW, libraryH)
            }
        }

        // Column 3: Mixer.
        ImGui.setNextWindowPos(libraryW, menuBarH)
        ImGui.setNextWindowSize(rightW.coerceAtLeast(1f), contentH.coerceAtLeast(1f))
        val noTitleDecorate = noDecorate or ImGuiWindowFlags.NoTitleBar or ImGuiWindowFlags.NoScrollbar
        if (ImGui.begin("Mixer", noTitleDecorate)) {
            drawMixer(currentMixer!!)

            // Static divider line between Center Column/Library and Mixer
            val dividerColor = ImGui.getColorU32(imgui.flag.ImGuiCol.Separator)
            ImGui.getWindowDrawList().addLine(libraryW, menuBarH, libraryW, menuBarH + contentH, dividerColor, 1.5f)
        }
        ImGui.end()
    }

    /**
     * Bottom-docked Library window (Perform and Library views; not drawn in Edit view): half/full
     * toggle and spacebar shortcut (handled globally in
     * [processQueueKeyboardShortcuts]).
     */
    private fun drawLibraryDock(
        menuBarH: Float,
        contentH: Float,
        noDecorate: Int,
        libraryW: Float,
        libraryH: Float
    ) {
        val theme = session.uiTheme
        val libraryPosH = if (theme.libraryMode == UITheme.LibraryMode.FULL) menuBarH else (menuBarH + contentH - libraryH)

        ImGui.setNextWindowPos(0f, libraryPosH)
        ImGui.setNextWindowSize(libraryW.coerceAtLeast(1f), libraryH.coerceAtLeast(1f))
        val flags = noDecorate or ImGuiWindowFlags.NoScrollbar or ImGuiWindowFlags.NoTitleBar or ImGuiWindowFlags.MenuBar
        ImGui.pushStyleVar(imgui.flag.ImGuiStyleVar.FramePadding, ImGui.getStyle().getFramePaddingX(), 6.0f)
        if (ImGui.begin("Library", flags)) {
            val mixer = currentMixer!!
            LibraryPanel.draw(
                session, libraryW.coerceAtLeast(1f), libraryH.coerceAtLeast(1f), mixer, parametersState,
                performanceMatrixPanel.performDockBinding(session, mixer, parametersState)
            )
        }
        ImGui.end()
        ImGui.popStyleVar()
    }

    private fun drawMixer(mixer: Mixer) {
        mixerPanel.draw(session, mixer)
    }

    private val blankCursor: Long by lazy {
        try {
            org.lwjgl.system.MemoryStack.stackPush().use { stack ->
                val image = org.lwjgl.glfw.GLFWImage.malloc(stack)
                val pixels = stack.calloc(16 * 16 * 4)
                image.set(16, 16, pixels)
                org.lwjgl.glfw.GLFW.glfwCreateCursor(image, 0, 0)
            }
        } catch (e: Throwable) {
            logger.warn(e) { "Failed to create blank cursor for relative knob drag" }
            0L
        }
    }

    private fun handleKnobCursorLocking() {
        if (MacroKnobWidget.isDragLocked && !ImGui.getIO().mouseDown[0]) {
            MacroKnobWidget.abortDrag()
        }

        if (MacroKnobWidget.wantsCursorRelease) {
            val originX = MacroKnobWidget.lockOriginX.toDouble()
            val originY = MacroKnobWidget.lockOriginY.toDouble()
            // Critical for Linux Wayland: set cursor position hint while locked, then return to normal.
            // Calling glfwSetCursorPos after GLFW_CURSOR_NORMAL is dropped on Wayland compositors.
            org.lwjgl.glfw.GLFW.glfwSetCursorPos(windowHandle, originX, originY)
            if (blankCursor != 0L) {
                org.lwjgl.glfw.GLFW.glfwSetCursor(windowHandle, 0L)
            }
            org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL)
            MacroKnobWidget.clearCursorReleaseRequest()
        } else if (MacroKnobWidget.wantsCursorLock) {
            if (!session.touchConsoleController.isActive) {
                if (blankCursor != 0L) {
                    org.lwjgl.glfw.GLFW.glfwSetCursor(windowHandle, blankCursor)
                }
                org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_DISABLED)
            }
            MacroKnobWidget.clearCursorLockRequest()
        }

        if (MacroKnobWidget.isDragLocked) {
            ImGui.setMouseCursor(imgui.flag.ImGuiMouseCursor.None)
        }
    }

    fun dispose() {
        if (MacroKnobWidget.isDragLocked) {
            org.lwjgl.glfw.GLFW.glfwSetCursorPos(windowHandle, MacroKnobWidget.lockOriginX.toDouble(), MacroKnobWidget.lockOriginY.toDouble())
            if (blankCursor != 0L) {
                org.lwjgl.glfw.GLFW.glfwSetCursor(windowHandle, 0L)
            }
            org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL)
            MacroKnobWidget.abortDrag()
        }
        if (blankCursor != 0L) {
            org.lwjgl.glfw.GLFW.glfwDestroyCursor(blankCursor)
        }
        prevMouseButtonCallback?.free()
        windowFrameController.destroy()
        defaultStyle.destroy()
        imguiGl3.shutdown()
        imguiGlfw.shutdown()
        ImGui.destroyContext()
        session.uiTheme.unloadFonts()
    }
}
