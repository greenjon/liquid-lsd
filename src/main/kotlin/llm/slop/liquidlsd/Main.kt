package llm.slop.liquidlsd

import llm.slop.liquidlsd.rendering.FBO
import llm.slop.liquidlsd.rendering.Geometry
import llm.slop.liquidlsd.rendering.Shader
import llm.slop.liquidlsd.rendering.GLDebug
import llm.slop.liquidlsd.rendering.Renderer
import llm.slop.liquidlsd.rendering.Mandala
import llm.slop.liquidlsd.rendering.Deck
import llm.slop.liquidlsd.rendering.Mixer
import llm.slop.liquidlsd.ui.OutputMonitors
import llm.slop.liquidlsd.ui.UIManager
import llm.slop.liquidlsd.audio.AudioEngine
import llm.slop.liquidlsd.ui.UITheme
import llm.slop.liquidlsd.ui.AppPreferencesStore
import llm.slop.liquidlsd.cv.CVRegistry
import llm.slop.liquidlsd.notes.NotesManager
import llm.slop.liquidlsd.presets.PresetManager
import llm.slop.liquidlsd.presets.SessionSerializer
import mu.KotlinLogging
import org.lwjgl.glfw.Callbacks.glfwFreeCallbacks
import org.lwjgl.glfw.GLFW.*
import org.lwjgl.glfw.GLFWErrorCallback
import org.lwjgl.glfw.GLFWImage
import org.lwjgl.stb.STBImage.*
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.opengl.GL
import org.lwjgl.opengl.GL33.*

private val logger = KotlinLogging.logger {}

private fun getAppVersion(): String {
    return llm.slop.liquidlsd.update.AppVersion.CURRENT
}

private fun printVersion() {
    val version = getAppVersion()
    val osName = System.getProperty("os.name") ?: "Unknown"
    val osArch = System.getProperty("os.arch") ?: "Unknown"
    val jvmVersion = System.getProperty("java.version") ?: "Unknown"
    val jvmVendor = System.getProperty("java.vendor") ?: "Unknown"
    val jvmHome = System.getProperty("java.home") ?: "Unknown"

    println("Liquid LSD v$version")
    println("OS:       $osName ($osArch)")
    println("JVM:      $jvmVersion ($jvmVendor)")
    println("JVM Home: $jvmHome")
}

private fun runSmokeTest(): Int {
    println("==================================================")
    println("   Liquid LSD Headless Binary Diagnostic Test     ")
    println("==================================================")
    val osName = System.getProperty("os.name") ?: "Unknown"
    val osArch = System.getProperty("os.arch") ?: "Unknown"
    val jvmVersion = System.getProperty("java.version") ?: "Unknown"
    val jvmVendor = System.getProperty("java.vendor") ?: "Unknown"
    println("[1/6] Runtime Environment: OS=$osName, Arch=$osArch, JVM=$jvmVersion ($jvmVendor)")

    print("[2/6] Testing LWJGL native library linkage... ")
    try {
        val lwjglVer = org.lwjgl.Version.getVersion()
        println("OK (LWJGL $lwjglVer)")
    } catch (t: Throwable) {
        println("FAILED!")
        System.err.println("CRITICAL: Failed to load LWJGL native library for $osName/$osArch: ${t.message}")
        t.printStackTrace()
        return 1
    }

    print("[3/6] Testing Dear ImGui native bindings & JNI context... ")
    try {
        val context = imgui.ImGui.createContext()
        val imguiVer = imgui.ImGui.getVersion()
        imgui.ImGui.destroyContext(context)
        println("OK (Dear ImGui $imguiVer)")
    } catch (t: Throwable) {
        println("FAILED!")
        System.err.println("CRITICAL: Failed to load Dear ImGui native library for $osName/$osArch: ${t.message}")
        t.printStackTrace()
        return 2
    }

    print("[4/6] Testing classpath resource packaging (shaders/presets)... ")
    try {
        val requiredResources = listOf(
            "/shaders/blit.frag",
            "/shaders/blit.vert",
            "/shaders/mixer.frag",
            "/presets/default.json",
            "/THIRD_PARTY_NOTICES.txt"
        )
        for (resPath in requiredResources) {
            val stream = object {}.javaClass.getResourceAsStream(resPath)
                ?: throw IllegalStateException("Required classpath resource '$resPath' was not found in bundle.")
            stream.close()
        }
        println("OK (${requiredResources.size} core assets verified)")
    } catch (t: Throwable) {
        println("FAILED!")
        System.err.println("CRITICAL: Resource verification failed: ${t.message}")
        t.printStackTrace()
        return 3
    }

    print("[5/6] Testing Audio Engine backend initialization & fallback... ")
    try {
        val backendName = llm.slop.liquidlsd.audio.AudioEngine.getActiveBackendName()
        println("OK (Initial Backend: $backendName)")
    } catch (t: Throwable) {
        println("FAILED!")
        System.err.println("CRITICAL: AudioEngine backend initialization failed: ${t.message}")
        t.printStackTrace()
        return 4
    }

    // Video sharing natives without a GPU: on Windows the SpoutLibrary vtable (a wrong slot crashes here), on macOS
    // Syphon through fixed-signature objc_msgSend. Missing libraries pass; calls that fail don't.
    print("[6/6] Testing video sharing natives (Spout / Syphon)... ")
    try {
        val os = osName.lowercase()
        when {
            os.contains("win") -> {
                val spout = llm.slop.liquidlsd.rendering.SpoutApi.create()
                if (spout == null) println("SKIPPED (SpoutLibrary.dll not bundled)")
                else {
                    val senders = spout.senderCount()
                    spout.release()
                    println("OK (Spout, $senders sender(s))")
                }
            }
            os.contains("mac") -> {
                val syphon = llm.slop.liquidlsd.rendering.SyphonBridge()
                if (!syphon.isAvailable()) println("SKIPPED (Syphon.framework not found)")
                else println("OK (Syphon, ${syphon.serverNames().size} server(s))")
            }
            else -> println("SKIPPED (PipeWire is checked by the unit tests)")
        }
    } catch (t: Throwable) {
        println("FAILED!")
        System.err.println("CRITICAL: video sharing natives failed: ${t.message}")
        t.printStackTrace()
        return 6
    }

    println("==================================================")
    println("✅ Smoke Test PASSED: Bundle, JVM, and JNI healthy!")
    println("==================================================")
    return 0
}

fun main(args: Array<String>) {
    // The UI is English and some formatted numbers go to other programs (wpctl, ffmpeg): format numbers with a dot
    // decimal whatever the system locale, so a German system doesn't show "128,0 BPM" next to "0.5" or send "0,50".
    // Dates, file dialogs and the rest keep the system locale. Revisit with localization (v1.1).
    java.util.Locale.setDefault(java.util.Locale.Category.FORMAT, java.util.Locale.ROOT)
    llm.slop.liquidlsd.utils.NativeLibraryLoader.prepareImGuiNatives()

    val cliArgs = llm.slop.liquidlsd.cli.CliArgs.parse(args)
    // Tour renders must not read or write user preferences (determinism, no side effects): flag before UITheme initialises.
    if (cliArgs.tourMode && !llm.slop.liquidlsd.tour.TestHooks.tourPersists) AppPreferencesStore.persistenceDisabled = true
    llm.slop.liquidlsd.ui.FxLinkDefaults.install()
    val tour: llm.slop.liquidlsd.tour.TourRunner? = if (cliArgs.tourMode) {
        llm.slop.liquidlsd.tour.TestHooks.tourActive = true
        UITheme.startupBehavior = llm.slop.liquidlsd.tour.TestHooks.tourStartup?.let { UITheme.StartupBehavior.valueOf(it) } ?: UITheme.StartupBehavior.EMPTY
        UITheme.midiEnabled = llm.slop.liquidlsd.tour.TestHooks.fakeTwister // the fake device only: no real port opens
        UITheme.audioEngineEnabled = false
        UITheme.maxFps = cliArgs.tourOptions.fps
        UITheme.flameBudgetMs = 0f
        UITheme.lockCursorOnKnobDrag = false
        if (!llm.slop.liquidlsd.tour.TestHooks.tourKeepsPrompts) UITheme.manualLoadDirtyBehavior = UITheme.ManualLoadDirtyBehavior.DISCARD // a dirty-deck prompt would block the scripted UI
        UITheme.checkUpdatesOnStartup = false
        UITheme.randomizationEnabled = false // scripts turn it on with their `randomization` step, so existing videos keep their layout
        val script = llm.slop.liquidlsd.tour.TourScript.parse(java.io.File(cliArgs.tourScript!!).readText())
        llm.slop.liquidlsd.utils.DeterministicRandom.seed(script.seed)
        // A script with a soundtrack shows the AUD column; the live audio engine never starts in tour mode.
        UITheme.audioEngineEnabled = script.audio != null
        llm.slop.liquidlsd.ui.FileSystemManager.synchronousScans = true
        llm.slop.liquidlsd.rendering.isf.ISFLibraryRegistry.setAutoReloadEnabled(false)
        val scriptFile = java.io.File(cliArgs.tourScript!!).absoluteFile
        llm.slop.liquidlsd.tour.TourRunner(script, java.io.File(cliArgs.tourOut ?: "tour.mp4"), cliArgs.tourDump, scriptFile.parentFile, cliArgs.tourOptions)
    } else null

    if (cliArgs.helpRequested) {
        llm.slop.liquidlsd.cli.CliArgs.printHelp(getAppVersion())
        kotlin.system.exitProcess(0)
    }

    if (cliArgs.versionRequested) {
        printVersion()
        kotlin.system.exitProcess(0)
    }

    if (cliArgs.smokeTestRequested) {
        val code = runSmokeTest()
        kotlin.system.exitProcess(code)
    }

    logger.info { "Starting Liquid LSD..." }

    // Ensure library directories exist
    java.io.File("library/presets").mkdirs()
    java.io.File("library/playlists").mkdirs()
    java.io.File("library/midi").mkdirs()
    java.io.File("library/osc").mkdirs()
    llm.slop.liquidlsd.ui.FileSystemManager.ensureDefaultLibrary(updateExisting = tour == null)



    if (llm.slop.liquidlsd.tour.TestHooks.fakeTwister) llm.slop.liquidlsd.midi.MidiMappingManager.controllerFactory = { commands ->
        llm.slop.liquidlsd.control.ControllerManager(
            commands,
            connectedDevices = { if (llm.slop.liquidlsd.tour.TestHooks.fakeTwisterPlugged) listOf(llm.slop.liquidlsd.tour.TestHooks.FAKE_TWISTER_NAME) else emptyList() },
            openSink = { _, _ -> llm.slop.liquidlsd.tour.TestHooks.fakeTwisterSink }
        )
    }
    llm.slop.liquidlsd.control.ControllerProfileStore.default.preferredIdFor = { llm.slop.liquidlsd.tour.TestHooks.fakeTwisterProfile ?: llm.slop.liquidlsd.ui.UITheme.controllerProfileChoices[it] }

    // Wire midi/ to the UI preference switch and controller-profile logging (midi/ must not import ui/ or control/).
    llm.slop.liquidlsd.midi.MidiEngine.install(
        enabled = { !llm.slop.liquidlsd.tour.TestHooks.fakeTwister && llm.slop.liquidlsd.ui.UITheme.midiEnabled },
        onDeviceOpened = { deviceName ->
            val profile = llm.slop.liquidlsd.control.ControllerProfileStore.matchFor(deviceName ?: return@install)
            if (profile != null) logger.info { "Controller profile '${profile.id}' matches MIDI device: $deviceName" }
        }
    )

    llm.slop.liquidlsd.midi.MidiMappingManager.profileLearner = llm.slop.liquidlsd.control.ControllerProfileLearner()

    // Load active MIDI mapping profile
    if (!llm.slop.liquidlsd.tour.TestHooks.fakeTwister && llm.slop.liquidlsd.ui.UITheme.midiEnabled) {
        llm.slop.liquidlsd.midi.MidiMappingManager.loadProfile(llm.slop.liquidlsd.ui.UITheme.activeMidiProfile)
    }

    // Load active OSC mapping profile
    if (llm.slop.liquidlsd.osc.OscPreferences.enabled) {
        llm.slop.liquidlsd.osc.OscMappingManager.loadProfile(llm.slop.liquidlsd.osc.OscPreferences.activeProfile)
    }

    // Configure GLFW error callback before initialization
    GLFWErrorCallback.createPrint(System.err).set()

    // Initialize GLFW
    if (!glfwInit()) {
        val errorDesc = getGlfwErrorDescription()
        throw RuntimeException("Failed to initialize GLFW: $errorDesc")
    }

    // Configure GLFW
    glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3)
    glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3)
    glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE)
    glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE)
    glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE)
    glfwWindowHint(GLFW_OPENGL_DEBUG_CONTEXT, GLFW_TRUE)

    glfwWindowHintString(GLFW_X11_CLASS_NAME, "Liquid LSD")
    glfwWindowHintString(GLFW_X11_INSTANCE_NAME, "liquid-lsd")
    glfwWindowHintString(GLFW_WAYLAND_APP_ID, "liquid-lsd")

    // Configure window decorations based on user setting (Frameless CSD vs Native)
    val isFrameless = UITheme.framelessWindow
    glfwWindowHint(GLFW_DECORATED, if (isFrameless) GLFW_FALSE else GLFW_TRUE)

    // Create window
    val initialWinW = if (tour != null) (llm.slop.liquidlsd.tour.TestHooks.tourWidth ?: 1920) else cliArgs.windowWidth ?: 1920
    val initialWinH = if (tour != null) (llm.slop.liquidlsd.tour.TestHooks.tourHeight ?: 1080) else cliArgs.windowHeight ?: 1080
    if (cliArgs.tourHidden) glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE)
    val window = glfwCreateWindow(initialWinW, initialWinH, "Liquid LSD - Libre Shader Decks", 0, 0)
    if (window == 0L) {
        val errorDesc = getGlfwErrorDescription()
        val errorMsg = buildString {
            appendLine("Failed to create GLFW window ($errorDesc).")
            appendLine()
            appendLine("Liquid LSD requires a GPU and display driver with OpenGL 3.3 Core Profile support.")
            appendLine("Common causes for this error:")
            appendLine("  1. Legacy hardware: GPUs prior to Intel HD 3000/4000 (e.g. Intel GMA 950/3100/X3100/X4500 on Core 2 Duo era systems) only support OpenGL 1.4 - 2.1.")
            appendLine("  2. Missing graphics drivers: Ensure proprietary GPU drivers (NVIDIA) or Mesa 20+ (Intel/AMD) with 3D acceleration are installed.")
            appendLine("  3. Virtualized/Headless environments: Ensure 3D GPU acceleration is enabled in your VM/container.")
            appendLine()
            appendLine("See the System Requirements in README.md or docs/getting_started.md for supported hardware.")
        }
        logger.error { errorMsg }
        throw RuntimeException(errorMsg)
    }
    val isWayland = try {
        glfwGetPlatform() == GLFW_PLATFORM_WAYLAND
    } catch (e: Throwable) {
        false
    }
    if (!isWayland) {
        setWindowAppIcons(window)
    }
    ensureLinuxDesktopEntry()

    if (cliArgs.isMaximized) {
        glfwMaximizeWindow(window)
    }

    // Enforce minimum window size to prevent desktop layout compression
    glfwSetWindowSizeLimits(window, 1280, 720, GLFW_DONT_CARE, GLFW_DONT_CARE)

    // Log detected OS display content scale for diagnostics.
    // With imgui-java 1.86.12+, the ImGui GLFW/GL3 backends handle framebuffer content scaling automatically.
    val xScaleBuf = FloatArray(1)
    val yScaleBuf = FloatArray(1)
    glfwGetWindowContentScale(window, xScaleBuf, yScaleBuf)
    val startupScale = xScaleBuf[0].coerceAtLeast(1.0f)
    logger.info { "Display content scale detected: ${startupScale}x → UI fixed at 95% (Cap 12, Body 14, H3 15, H2 18, H1 22 px), PresetName=${UITheme.presetNameScalePercent}%" }

    glfwMakeContextCurrent(window)
    glfwSwapInterval(if (tour != null) 0 else 1) // vsync (off for deterministic tour renders)

    // Initialize OpenGL
    GL.createCapabilities()
    GLDebug.setupDebugCallback()

    val queryIds = IntArray(2)
    org.lwjgl.opengl.GL15.glGenQueries(queryIds)

    // Load dynamic visual sources and ISF filters
    llm.slop.liquidlsd.rendering.VisualSourceRegistry.loadAll(async = false)
    llm.slop.liquidlsd.rendering.isf.ISFFilterRegistry.loadAll()
    llm.slop.liquidlsd.rendering.isf.ISFTransitionRegistry.loadAll()
    // extensions start up (the flame's first Garden scan, so a Pool / Breed deck in the restored session has offspring to draw)
    llm.slop.liquidlsd.rendering.SourceExtensions.all.forEach { it.onSourcesLoaded() }
    if (tour == null) llm.slop.liquidlsd.rendering.ExternalVideoDiscovery.startPolling()

    logger.info { "OpenGL Version: ${glGetString(GL_VERSION)}" }
    logger.info { "OpenGL Renderer: ${glGetString(GL_RENDERER)}" }
    if (tour != null) println("TOUR_GL ${glGetString(GL_RENDERER)}") // which GPU renders matters for speed and for the hashes

    // Initialize Session Context
    val session = llm.slop.liquidlsd.SessionContext()

    var secondaryWindow = 0L

    // Initialize UI Manager
    val uiManager = UIManager(
        windowHandle = window,
        session = session,
        onToggleOutputWindow = {
            if (secondaryWindow == 0L) {
                secondaryWindow = createSecondaryWindow(window, session.uiTheme.outputMonitorName)
            } else {
                destroySecondaryWindow(secondaryWindow)
                secondaryWindow = 0L
            }
        },
        isOutputWindowOpen = { secondaryWindow != 0L },
        isUiLabMode = cliArgs.uiLab
    )

    glfwSetWindowCloseCallback(window) { win ->
        glfwSetWindowShouldClose(win, false)
        uiManager.triggerExitFlow()
    }

    glfwSetWindowContentScaleCallback(window) { _, xScale, _ ->
        val newDpi = xScale.coerceAtLeast(1.0f)
        uiManager.onContentScaleChanged(newDpi)
    }

    logger.info { "Initialization complete" }

    // Initialize rendering components
    logger.info { "Initializing Decks and Mixer..." }
    val renderer = Renderer()

    val masterMandala = llm.slop.liquidlsd.rendering.VisualSourceRegistry.availableSources.firstOrNull { it.id == "mandala" } as? Mandala
        ?: throw RuntimeException("Mandala source not loaded from library/sources/mandala")

    val initialWidth = UITheme.renderWidth
    val initialHeight = UITheme.renderHeight

    val deckA = Deck(masterMandala.clone(), initialWidth, initialHeight)
    val deckB = Deck(masterMandala.clone(), initialWidth, initialHeight)
    val deckBG = Deck(masterMandala.clone(), initialWidth, initialHeight)
    val deckPV = Deck(masterMandala.clone(), initialWidth, initialHeight)

    // Create Mixer
    val mixer = Mixer(deckA, deckB, deckBG, deckPV, initialWidth, initialHeight)
    SessionSerializer.startEmpty(mixer)
    tour?.mixer = mixer
    if (UITheme.startupBehavior != UITheme.StartupBehavior.EMPTY) {
        SessionSerializer.loadSession(mixer)
    }
    NotesManager.loadSourceNotes()
    session.touchConsoleController.initialize(window, mixer)
    glfwSetWindowFocusCallback(window) { _, focused ->
        if (!focused) {
            session.touchConsoleController.onFocusLost()
            if (llm.slop.liquidlsd.ui.MacroKnobWidget.isDragLocked) {
                glfwSetCursorPos(window, llm.slop.liquidlsd.ui.MacroKnobWidget.lockOriginX.toDouble(), llm.slop.liquidlsd.ui.MacroKnobWidget.lockOriginY.toDouble())
                glfwSetCursor(window, 0L)
                glfwSetInputMode(window, GLFW_CURSOR, GLFW_CURSOR_NORMAL)
            }
            llm.slop.liquidlsd.ui.MacroKnobWidget.abortDrag()
        }
    }
    GLDebug.checkErrors("Mixer and Decks initialization")

    logger.info { "Rendering components initialized" }

    // Set up GL state for 2D VJ rendering
    glDisable(GL_DEPTH_TEST)
    glDisable(GL_CULL_FACE)
    glEnable(GL_BLEND)
    glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

    logger.info { "GL state configured" }

    // Start Audio engine if enabled
    if (UITheme.audioEngineEnabled && !cliArgs.noAudio && tour == null) {
        AudioEngine.start()
    }

    // Start background watchdogs for MIDI and JACK. With --no-audio the watchdog must not start the audio engine either.
    if (cliArgs.noAudio) llm.slop.liquidlsd.audio.MidiJackWatchdog.isJackReconnectActive = false
    if (tour == null) llm.slop.liquidlsd.audio.MidiJackWatchdog.start()

    // Auto-detect and open secondary window on startup ONLY if an external monitor is found
    val initialExternalMonitor = if (tour == null) getExternalMonitor(session.uiTheme.outputMonitorName) else null
    if (initialExternalMonitor != null) {
        secondaryWindow = createSecondaryWindow(window, session.uiTheme.outputMonitorName)
    }

    // Setup key callback chaining to allow configurable shortcuts via ShortcutManager
    var imguiKeyCallback: org.lwjgl.glfw.GLFWKeyCallback? = null
    imguiKeyCallback = glfwSetKeyCallback(window) { win, key, scancode, action, mods ->
        val io = imgui.ImGui.getIO()
        val isShortcutAllowed = !io.wantTextInput || UITheme.outputViewEnabled

        val isOutputViewKey = isShortcutAllowed && llm.slop.liquidlsd.ui.shortcuts.ShortcutManager.matchesKey("global.output_view", key, mods)
        val isExitOutputViewKey = UITheme.outputViewEnabled && llm.slop.liquidlsd.ui.shortcuts.ShortcutManager.matchesKey("global.exit_output_view", key, mods)
        val isFullscreenKey = isShortcutAllowed && llm.slop.liquidlsd.ui.shortcuts.ShortcutManager.matchesKey("global.fullscreen", key, mods)
        val isBgVideoKey = isShortcutAllowed && llm.slop.liquidlsd.ui.shortcuts.ShortcutManager.matchesKey("global.bg_video", key, mods)
        val isDecPresetSizeKey = llm.slop.liquidlsd.ui.shortcuts.ShortcutManager.matchesKey("global.preset_size_dec", key, mods)
        val isIncPresetSizeKey = llm.slop.liquidlsd.ui.shortcuts.ShortcutManager.matchesKey("global.preset_size_inc", key, mods)
        val isRecordHotKey = llm.slop.liquidlsd.ui.shortcuts.ShortcutManager.matchesKey("global.record_output", key, mods)
        val isPreferencesKey = isShortcutAllowed &&
            llm.slop.liquidlsd.ui.shortcuts.ShortcutManager.matchesKey("global.preferences", key, mods)
        val isCapsLock = key == GLFW_KEY_CAPS_LOCK
        val isTapTempoKey = isShortcutAllowed && llm.slop.liquidlsd.ui.shortcuts.ShortcutManager.matchesKey("clock.tap_tempo", key, mods)
        val isOscMapModeKey = isShortcutAllowed && llm.slop.liquidlsd.ui.shortcuts.ShortcutManager.matchesKey("global.osc_map_mode", key, mods)

        val isHotKey = isOutputViewKey || isExitOutputViewKey || isFullscreenKey || isBgVideoKey || isDecPresetSizeKey || isIncPresetSizeKey || isRecordHotKey || isPreferencesKey || isCapsLock || isTapTempoKey || isOscMapModeKey

        if (action == GLFW_PRESS) {
            if (isPreferencesKey) {
                uiManager.openPreferences()
            } else if (isTapTempoKey) {
                session.tapTempoController.tap()
            } else if (isCapsLock) {
                session.touchConsoleController.toggleActive()
            } else if (isDecPresetSizeKey) {
                uiManager.adjustPresetNameScale(-1f)
            } else if (isIncPresetSizeKey) {
                uiManager.adjustPresetNameScale(1f)
            } else if (isRecordHotKey) {
                if (llm.slop.liquidlsd.export.RealtimeRecorder.isRecording) {
                    llm.slop.liquidlsd.export.RealtimeRecorder.stopRecording()
                } else {
                    val dateStr = java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(java.util.Date())
                    val recDir = UITheme.getDefaultVideosDirectory()
                    val outFile = java.io.File(recDir, "liquid_lsd_$dateStr.mp4")
                    if (!llm.slop.liquidlsd.export.RealtimeRecorder.startRecording(
                        outputFile = outFile,
                        width = mixer.width,
                        height = mixer.height,
                        fps = UITheme.recordingFps,
                        bitrateMbps = UITheme.recordingBitrateMbps,
                        includeAudio = UITheme.recordingIncludeAudio
                    )) llm.slop.liquidlsd.ui.ToastOverlay.show(if (llm.slop.liquidlsd.export.RealtimeRecorder.isFinishing) "Still saving the last recording" else llm.slop.liquidlsd.export.RealtimeRecorder.lastStartError ?: "Could not start recording (see log)")
                }
            } else if (isFullscreenKey) {
                uiManager.windowFrameController.toggleFullscreen()
            } else if (isOutputViewKey) {
                UITheme.outputViewEnabled = !UITheme.outputViewEnabled
                logger.info { "Output View toggled: ${UITheme.outputViewEnabled}" }
            } else if (isExitOutputViewKey) {
                UITheme.outputViewEnabled = false
                logger.info { "Output View exited via ESC: ${UITheme.outputViewEnabled}" }
            } else if (isBgVideoKey) {
                UITheme.backgroundVideoEnabled = !UITheme.backgroundVideoEnabled
                AppPreferencesStore.savePreferences()
                logger.info { "Background video toggled: ${UITheme.backgroundVideoEnabled}" }
            } else if (isOscMapModeKey) {
                llm.slop.liquidlsd.osc.OscMapModeState.toggle()
                logger.info { "OSC Map Mode toggled: ${llm.slop.liquidlsd.osc.OscMapModeState.active}" }
            }
        }
        if (!isHotKey) {
            imguiKeyCallback?.invoke(win, key, scancode, action, mods)
        }
    }

    // Start broadcast relay if autoConnect is enabled and configured
    if (tour == null && llm.slop.liquidlsd.broadcast.BroadcastPreferences.autoConnect && llm.slop.liquidlsd.broadcast.BroadcastPreferences.isConfigured) {
        llm.slop.liquidlsd.broadcast.BroadcastEngine.startBroadcast(mixer)
    }

    // Start the OSC UDP server if enabled in preferences
    if (tour == null && llm.slop.liquidlsd.osc.OscPreferences.enabled) {
        llm.slop.liquidlsd.osc.OscEngine.start(llm.slop.liquidlsd.osc.OscPreferences.inboundPort, llm.slop.liquidlsd.osc.OscPreferences.outboundPort)
    }

    // Probe FFmpeg's encoders now, off the render thread: done lazily on the first Record press it froze the output ~2 s.
    if (tour == null) llm.slop.liquidlsd.export.FFmpegProcessPipe.warmUp()

    // Main loop
    var frameCount = 0
    var frameIndex = 0
    var lastTime = glfwGetTime()

    val w = IntArray(1)
    val h = IntArray(1)
    val windowW = IntArray(1)
    val windowH = IntArray(1)
    val sw = IntArray(1)
    val sh = IntArray(1)

    if (tour != null) {
        // Real pointer/keyboard input must never reach ImGui during a tour (the synthetic cursor is the only input).
        glfwSetScrollCallback(window, null)
        glfwSetCursorPosCallback(window, null)
        glfwSetCursorEnterCallback(window, null)
        glfwSetMouseButtonCallback(window, null)
        glfwSetKeyCallback(window, null)
        glfwSetCharCallback(window, null)
    }
    tour?.begin()
    // Periodic autosave so a killed process (Ctrl-C in the terminal, crash) loses at most a minute of changes.
    val autosaveIntervalSec = 60.0
    var lastAutosave = glfwGetTime()
    while (!glfwWindowShouldClose(window)) {
        val frameStartTime = glfwGetTime()
        if (tour == null && frameStartTime - lastAutosave >= autosaveIntervalSec) {
            lastAutosave = frameStartTime
            AppPreferencesStore.savePreferences()
            SessionSerializer.saveSessionLater(mixer)
        }
        glfwPollEvents()
        if (tour != null) {
            if (tour.isDone) break
            tour.beginFrame()
        }
        session.touchConsoleController.processPendingEvents()

        // Query window and framebuffer dimensions
        glfwGetFramebufferSize(window, w, h)
        glfwGetWindowSize(window, windowW, windowH)

        // Clean up secondary window if it was closed manually by the user
        if (secondaryWindow != 0L && glfwWindowShouldClose(secondaryWindow)) {
            destroySecondaryWindow(secondaryWindow)
            secondaryWindow = 0L
        }

        // Calculate FPS
        frameCount++
        val currentTime = glfwGetTime()
        if (currentTime - lastTime >= 1.0) {
            logger.debug { "FPS: $frameCount" }
            frameCount = 0
            lastTime = currentTime
        }

        org.lwjgl.opengl.GL15.glBeginQuery(org.lwjgl.opengl.GL33.GL_TIME_ELAPSED, queryIds[frameIndex % 2])

        // === INPUT PHASE === MIDI events, controller feedback and queue advances land in this frame's render.
        uiManager.processInput(mixer)

        // === RENDERING PHASE ===
        if (llm.slop.liquidlsd.export.OfflineRenderStudio.isRendering) {
            llm.slop.liquidlsd.export.OfflineRenderStudio.step(mixer, renderer)
        } else {
            val targetRenderW = UITheme.renderWidth
            val targetRenderH = UITheme.renderHeight
            if (mixer.width != targetRenderW || mixer.height != targetRenderH) {
                logger.info { "Resizing render pipeline from ${mixer.width}x${mixer.height} to ${targetRenderW}x${targetRenderH}" }
                mixer.resize(targetRenderW, targetRenderH)
            }

            // Apply loaded presets from queues atomically on the main thread
            llm.slop.liquidlsd.presets.ShowFiles.drainOnGlThread(mixer)
            llm.slop.liquidlsd.presets.DeckOps.drainOnGlThread(mixer)
            llm.slop.liquidlsd.presets.FxOps.drainOnGlThread(mixer)
            llm.slop.liquidlsd.presets.TransitionOps.drainOnGlThread(mixer)

            // Process any deferred OpenGL compilation tasks (e.g. background scanned visual sources) on Thread 0
            llm.slop.liquidlsd.rendering.VisualSourceRegistry.processPendingGlTasks()

            // Update all global CV signals
            CVRegistry.updateAll()
            llm.slop.liquidlsd.tour.TestHooks.afterCvUpdate()

            // 0. Update MIDI mappings
            if (llm.slop.liquidlsd.ui.UITheme.midiEnabled) {
                llm.slop.liquidlsd.midi.MidiMappingManager.update(mixer)
            }

            // 0.25. Drain and dispatch queued inbound OSC messages, then update slew smoothing
            if (llm.slop.liquidlsd.osc.OscEngine.isRunning) {
                while (true) {
                    val oscMessage = llm.slop.liquidlsd.osc.OscEngine.inboundQueue.poll() ?: break
                    llm.slop.liquidlsd.osc.OscMappingManager.onOscMessage(oscMessage, mixer)
                }
                llm.slop.liquidlsd.osc.OscMappingManager.update(mixer)
            }

            // 0.5. Update Macro Engine (must run before any deck's .update()/.evaluate())
            llm.slop.liquidlsd.macro.MacroEngine.tick(mixer)

            // 1-4. Update every deck; render the ones the budget allows (see DeckRenderBudget: PV at half size,
            // off-air decks every other frame)
            val budget = llm.slop.liquidlsd.rendering.DeckRenderBudget
            budget.nextFrame()
            val (pvW, pvH) = budget.pvSize(mixer.width, mixer.height, budget.isStreamed(llm.slop.liquidlsd.presets.DeckSlot.PV))
            mixer.deckPV.resize(pvW, pvH)
            for (slot in llm.slop.liquidlsd.presets.DeckSlot.entries) {
                val deck = slot.deck(mixer)
                deck.update()
                if (budget.shouldRender(slot, mixer)) renderer.renderDeck(deck)
            }

            // 5. Update and composite Decks in the Mixer
            mixer.update()
            renderer.renderMixer(mixer)

            // 6. External Video Sharing & Capture
            llm.slop.liquidlsd.rendering.TextureStreamerManager.update(llm.slop.liquidlsd.rendering.VideoOutputEndpoint.DECK_A, deckA.getOutputTexture(), mixer.width, mixer.height, renderer)
            llm.slop.liquidlsd.rendering.TextureStreamerManager.update(llm.slop.liquidlsd.rendering.VideoOutputEndpoint.DECK_B, deckB.getOutputTexture(), mixer.width, mixer.height, renderer)
            llm.slop.liquidlsd.rendering.TextureStreamerManager.update(llm.slop.liquidlsd.rendering.VideoOutputEndpoint.DECK_BG, mixer.deckBG.getOutputTexture(), mixer.width, mixer.height, renderer)
            llm.slop.liquidlsd.rendering.TextureStreamerManager.update(llm.slop.liquidlsd.rendering.VideoOutputEndpoint.DECK_PV, mixer.deckPV.getOutputTexture(), mixer.deckPV.width, mixer.deckPV.height, renderer)
            llm.slop.liquidlsd.rendering.TextureStreamerManager.update(llm.slop.liquidlsd.rendering.VideoOutputEndpoint.MASTER, mixer.masterFBO.texture, mixer.width, mixer.height, renderer)

            llm.slop.liquidlsd.export.RealtimeRecorder.captureFrame(mixer.masterFBO.framebufferId)
            llm.slop.liquidlsd.broadcast.BroadcastEngine.tick(mixer)
        }

        // 4. Blit the Mixer's master FBO to the screen viewport if enabled and window is visible
        val fbW = w[0]
        val fbH = h[0]
        val winW = windowW[0]
        val winH = windowH[0]

        if (fbW > 0 && fbH > 0 && winW > 0 && winH > 0) {
            glViewport(0, 0, fbW, fbH)
            glClearColor(0.0f, 0.0f, 0.0f, 1.0f)
            glClear(GL_COLOR_BUFFER_BIT)

            if (UITheme.backgroundVideoEnabled || UITheme.outputViewEnabled) {
                val vp = llm.slop.liquidlsd.rendering.ViewportHelper.computeViewport(
                    fbW, fbH,
                    mixer.width, mixer.height,
                    UITheme.outputScaleMode
                )
                glViewport(vp.x, vp.y, vp.width, vp.height)

                glEnable(GL_BLEND)
                glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

                renderer.blitShader.bind()
                glActiveTexture(GL_TEXTURE0)
                glBindTexture(GL_TEXTURE_2D, mixer.masterFBO.texture)
                renderer.blitShader.setUniform("uTexture", 0)
                Geometry.drawFullscreenQuad()
                renderer.blitShader.unbind()
            }
            glBindVertexArray(0) // Ensure VAO is unbound for ImGui overlay rendering

            // Check for errors (only first few frames to avoid spam)
            if (frameCount < 3) {
                GLDebug.checkErrors("Deck rendering and compositing")
            }

            // === UI PHASE ===
            uiManager.tour = tour
            uiManager.render(mixer, renderer, winW.toFloat(), winH.toFloat())
            tour?.endFrame(fbW, fbH)

            // Automated UI Screenshot Capture
            if (cliArgs.screenshotUi != null && frameCount == cliArgs.screenshotAfterFrames) {
                val outFile = java.io.File(cliArgs.screenshotUi)
                logger.info { "Capturing automated UI screenshot (frame $frameCount) to ${outFile.absolutePath}" }
                llm.slop.liquidlsd.export.ScreenshotCapture.captureFramebufferToPng(outFile, fbW, fbH, 0)
                glfwSetWindowShouldClose(window, true)
            }
        }

        org.lwjgl.opengl.GL15.glEndQuery(org.lwjgl.opengl.GL33.GL_TIME_ELAPSED)
        if (frameIndex > 0) {
            val frameNanos = org.lwjgl.opengl.GL33.glGetQueryObjecti64(queryIds[(frameIndex + 1) % 2], org.lwjgl.opengl.GL15.GL_QUERY_RESULT)
            llm.slop.liquidlsd.ui.PerformanceStats.frameTimeNanos.set(frameNanos)
        }
        frameIndex++

        glfwSwapBuffers(window)

        // === SECONDARY WINDOW RENDER PHASE ===
        if (secondaryWindow != 0L) {
            glfwMakeContextCurrent(secondaryWindow)

            glfwGetFramebufferSize(secondaryWindow, sw, sh)

            if (sw[0] > 0 && sh[0] > 0) {
                glViewport(0, 0, sw[0], sh[0])
                glClearColor(0.0f, 0.0f, 0.0f, 1.0f)
                glClear(GL_COLOR_BUFFER_BIT)

                val vp = llm.slop.liquidlsd.rendering.ViewportHelper.computeViewport(
                    sw[0], sh[0],
                    mixer.width, mixer.height,
                    UITheme.outputScaleMode
                )
                glViewport(vp.x, vp.y, vp.width, vp.height)

                glEnable(GL_BLEND)
                glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

                renderer.blitShader.bind()
                glActiveTexture(GL_TEXTURE0)
                glBindTexture(GL_TEXTURE_2D, mixer.masterFBO.texture)
                renderer.blitShader.setUniform("uTexture", 0)
                Geometry.drawSecondaryFullscreenQuad()
                renderer.blitShader.unbind()

                glfwSwapBuffers(secondaryWindow)
            }

            // Switch back to main context
            glfwMakeContextCurrent(window)
        }

        if (tour != null) continue // tour renders run as fast as the GPU allows; time is simulated

        // Cap frame rate to session.uiTheme.maxFps
        val targetFrameTime = 1.0 / session.uiTheme.maxFps
        val elapsed = glfwGetTime() - frameStartTime
        var remaining = targetFrameTime - elapsed
        if (remaining > 0.0) {
            // First sleep with a 1 ms (1,000,000 ns) safety margin to avoid oversleeping.
            // A 1ms margin is safe for 30/60 FPS desktop apps, giving the OS scheduler 
            // plenty of leeway without wasting CPU in a spin loop.
            val sleep1Ms = ((remaining * 1000.0) - 1.0).toLong()
            if (sleep1Ms > 0) {
                try {
                    Thread.sleep(sleep1Ms)
                } catch (e: InterruptedException) {
                    // Ignore
                }
            }

            // Second sleep with a smaller 0.2 ms (200,000 ns) margin to get closer to the target.
            // No spin loop is used (Thread.yield() removed) to conserve CPU.
            remaining = targetFrameTime - (glfwGetTime() - frameStartTime)
            if (remaining > 0.0002) {
                val sleep2Ns = ((remaining - 0.0002) * 1_000_000_000.0).toLong()
                val ms = sleep2Ns / 1_000_000L
                val ns = (sleep2Ns % 1_000_000L).toInt()
                try {
                    Thread.sleep(ms, ns)
                } catch (e: InterruptedException) {
                    // Ignore
                }
            }
        }
    }

    // Cleanup
    logger.info { "Shutting down..." }
    tour?.finish()
    AppPreferencesStore.savePreferences()
    llm.slop.liquidlsd.broadcast.BroadcastEngine.shutdown()
    llm.slop.liquidlsd.export.RealtimeRecorder.stopRecording(waitForFinish = true) // a long set takes a while to mux; the file must be complete
    llm.slop.liquidlsd.rendering.TextureStreamerManager.shutdown()
    llm.slop.liquidlsd.rendering.ExternalVideoDiscovery.stopPolling()
    if (tour == null || llm.slop.liquidlsd.tour.TestHooks.tourPersists) SessionSerializer.saveSession(mixer)
    // Leave controller native mode while the MIDI ports are still up (waits for the SysEx to go out);
    // the controller-native-leave shutdown hook then does nothing.
    llm.slop.liquidlsd.midi.MidiMappingManager.controllers.shutdown()
    llm.slop.liquidlsd.audio.MidiJackWatchdog.stop()
    AudioEngine.stop()
    llm.slop.liquidlsd.midi.MidiEngine.close()
    llm.slop.liquidlsd.osc.OscEngine.stop()

    // Free key callbacks
    imguiKeyCallback?.free()

    // Dispose secondary window
    if (secondaryWindow != 0L) {
        destroySecondaryWindow(secondaryWindow)
    }

    // Dispose rendering resources
    renderer.dispose()
    deckA.dispose()
    deckB.dispose()
    deckBG.dispose()
    deckPV.dispose()
    mixer.dispose()
    llm.slop.liquidlsd.rendering.VisualSourceRegistry.disposeAll()
    llm.slop.liquidlsd.rendering.isf.ISFFilterRegistry.disposeAll()
    llm.slop.liquidlsd.rendering.isf.ISFTransitionRegistry.disposeAll()
    Geometry.dispose()

    // Dispose UI and input
    session.touchConsoleController.shutdown()
    uiManager.dispose()

    llm.slop.liquidlsd.rendering.GLResourceTracker.assertNoLeaks()

    // Dispose window
    llm.slop.liquidlsd.rendering.GLDebug.disposeDebugCallback()
    glfwDestroyWindow(window)
    glfwTerminate()
    glfwSetErrorCallback(null)?.free()
}

private fun getGlfwErrorDescription(): String {
    return try {
        MemoryStack.stackPush().use { stack ->
            val descriptionPtr = stack.mallocPointer(1)
            val errorCode = glfwGetError(descriptionPtr)
            if (errorCode != GLFW_NO_ERROR && descriptionPtr.get(0) != 0L) {
                MemoryUtil.memUTF8(descriptionPtr.get(0))
            } else if (errorCode != GLFW_NO_ERROR) {
                "GLFW error code 0x${errorCode.toString(16)}"
            } else {
                "Unknown GLFW error"
            }
        }
    } catch (e: Throwable) {
        "GLFW error query failed: ${e.message}"
    }
}

private fun getExternalMonitor(preferredName: String): Long? {
    val monitors = OutputMonitors.list()
    monitors.forEachIndexed { i, m ->
        logger.info { "Monitor $i: '${m.name}' ${m.width}x${m.height}${if (m.isPrimary) " (GLFW primary)" else ""}" }
    }
    return OutputMonitors.resolve(preferredName)?.handle
}

private fun createSecondaryWindow(primaryWindow: Long, preferredMonitorName: String): Long {
    // Save current window hints, then reset them to default
    glfwDefaultWindowHints()
    glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3)
    glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3)
    glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE)
    glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE)
    glfwWindowHint(GLFW_OPENGL_DEBUG_CONTEXT, GLFW_TRUE)
    glfwWindowHintString(GLFW_X11_CLASS_NAME, "Liquid LSD Output")
    glfwWindowHintString(GLFW_X11_INSTANCE_NAME, "liquid-lsd")
    glfwWindowHintString(GLFW_WAYLAND_APP_ID, "liquid-lsd")

    val externalMonitor = getExternalMonitor(preferredMonitorName)
    if (externalMonitor != null) {
        val mode = glfwGetVideoMode(externalMonitor) ?: return 0L
        glfwWindowHint(GLFW_AUTO_ICONIFY, GLFW_FALSE)
        glfwWindowHint(GLFW_DECORATED, GLFW_FALSE)
        val win = glfwCreateWindow(mode.width(), mode.height(), "Liquid LSD Output", externalMonitor, primaryWindow)
        if (win != 0L) {
            setWindowAppIcons(win)
            logger.info { "Created secondary window fullscreen on external monitor (width: ${mode.width()}, height: ${mode.height()})" }
            return win
        }
    } else {
        glfwWindowHint(GLFW_DECORATED, GLFW_TRUE)
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE)
        val win = glfwCreateWindow(1280, 720, "Liquid LSD Output Preview", 0, primaryWindow)
        if (win != 0L) {
            setWindowAppIcons(win)
            logger.info { "Created secondary preview window (no external monitor found)" }
            return win
        }
    }
    logger.warn { "Failed to create secondary window: ${getGlfwErrorDescription()}" }
    return 0L
}

private fun destroySecondaryWindow(win: Long) {
    if (win != 0L) {
        val mainContext = glfwGetCurrentContext()
        glfwMakeContextCurrent(win)
        Geometry.deleteSecondaryVAO()
        glfwMakeContextCurrent(mainContext)

        glfwDestroyWindow(win)
        logger.info { "Destroyed secondary window" }
    }
}

private fun setWindowAppIcons(window: Long) {
    if (window == 0L) return
    // Cocoa has no per-window icons; GLFW raises GLFW_FEATURE_UNAVAILABLE
    if (System.getProperty("os.name").lowercase().contains("mac")) return
    val iconSizes = listOf(16, 32, 48, 64, 128, 256)
    val directBuffers = mutableListOf<java.nio.ByteBuffer>()
    val pixelBuffers = mutableListOf<java.nio.ByteBuffer>()

    try {
        MemoryStack.stackPush().use { stack ->
            val w = stack.mallocInt(1)
            val h = stack.mallocInt(1)
            val comp = stack.mallocInt(1)

            val loadedIcons = mutableListOf<Triple<Int, Int, java.nio.ByteBuffer>>()

            for (size in iconSizes) {
                val res = "/icons/icon-$size.png"
                val stream = object {}.javaClass.getResourceAsStream(res) ?: continue
                val bytes = stream.use { it.readBytes() }
                val byteBuffer = MemoryUtil.memAlloc(bytes.size)
                directBuffers.add(byteBuffer)
                byteBuffer.put(bytes).flip()

                w.clear(); h.clear(); comp.clear()
                val pixels = stbi_load_from_memory(byteBuffer, w, h, comp, 4)
                if (pixels != null) {
                    pixelBuffers.add(pixels)
                    loadedIcons.add(Triple(w.get(0), h.get(0), pixels))
                }
            }

            if (loadedIcons.isNotEmpty()) {
                val buffer = GLFWImage.malloc(loadedIcons.size, stack)
                for (i in loadedIcons.indices) {
                    val (iconW, iconH, pixels) = loadedIcons[i]
                    buffer.get(i).set(iconW, iconH, pixels)
                }
                glfwSetWindowIcon(window, buffer)
                logger.info { "Configured GLFW window icon with ${loadedIcons.size} resolution mipmaps (16x16 to 256x256)." }
            }
        }
    } catch (e: Exception) {
        logger.warn(e) { "Failed to set GLFW window icon" }
    } finally {
        for (pixels in pixelBuffers) {
            stbi_image_free(pixels)
        }
        for (buf in directBuffers) {
            MemoryUtil.memFree(buf)
        }
    }
}

/**
 * On Linux desktops, Wayland and X11 compositors require a registered `.desktop` file
 * and FreeDesktop hicolor icon to associate the running window (app_id: "liquid-lsd")
 * with the correct application icon in the dock/taskbar and Alt-Tab switcher.
 */
private fun ensureLinuxDesktopEntry() {
    if (!System.getProperty("os.name", "").lowercase().contains("linux")) return
    try {
        val userHome = System.getProperty("user.home") ?: return
        val xdgData = System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }
            ?: "$userHome/.local/share"

        val appsDir = java.io.File(xdgData, "applications")
        val iconsDir = java.io.File(xdgData, "icons/hicolor/512x512/apps")
        val targetIcon = java.io.File(iconsDir, "liquid-lsd.png")
        val targetDesktop = java.io.File(appsDir, "liquid-lsd.desktop")

        if (!targetIcon.exists()) {
            iconsDir.mkdirs()
            val stream = object {}.javaClass.getResourceAsStream("/icons/icon-512.png")
            if (stream != null) {
                stream.use { input ->
                    java.nio.file.Files.copy(input, targetIcon.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING)
                }
                logger.info { "Registered local desktop application icon: ${targetIcon.absolutePath}" }
            }
        }

        if (!targetDesktop.exists()) {
            appsDir.mkdirs()
            val desktopContent = """
                [Desktop Entry]
                Version=1.0
                Type=Application
                Name=Liquid LSD
                GenericName=Audio-Reactive Visual Synthesizer
                Comment=Libre Shader Decks - Real-time audio-reactive graphics workstation
                Icon=liquid-lsd
                Terminal=false
                Categories=AudioVideo;Video;
                StartupNotify=true
                StartupWMClass=liquid-lsd
            """.trimIndent()
            targetDesktop.writeText(desktopContent)
            logger.info { "Registered local desktop entry: ${targetDesktop.absolutePath}" }
        }
    } catch (t: Throwable) {
        logger.debug(t) { "Unable to auto-register desktop entry (harmless in sandboxed or read-only environments)" }
    }
}
