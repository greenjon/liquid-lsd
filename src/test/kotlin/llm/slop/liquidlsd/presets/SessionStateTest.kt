package llm.slop.liquidlsd.presets

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import llm.slop.liquidlsd.macro.MacroBank
import llm.slop.liquidlsd.macro.MacroBinding
import llm.slop.liquidlsd.macro.MacroControl
import llm.slop.liquidlsd.macro.MacroEngine
import llm.slop.liquidlsd.macro.MacroTargetType
import llm.slop.liquidlsd.models.DeckPresetDto
import llm.slop.liquidlsd.models.MixerDto
import llm.slop.liquidlsd.models.ParameterDto
import llm.slop.liquidlsd.models.SessionStateDto
import llm.slop.liquidlsd.models.toDto
import llm.slop.liquidlsd.parameters.CvModulator
import llm.slop.liquidlsd.parameters.ModulatableParameter
import llm.slop.liquidlsd.rendering.Mixer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFalse
import java.io.File

class SessionStateTest {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    @Test
    fun testSessionStateDtoSerialization() {
        val dummyParam = ParameterDto(
            baseValue = 0.5f,
            baseMin = 0.0f,
            baseMax = 1.0f,
            randomizeBase = false,
            modulators = emptyList()
        )
        val dummyDeck = DeckPresetDto(
            name = "Deck A",
            visualSourceType = "mandala",
            parameters = emptyMap(),
            globalAlpha = dummyParam,
            isEmpty = false
        )
        val mixerDto = MixerDto(
            crossfade = dummyParam,
            masterAlpha = dummyParam,
            blendMode = 4.0f,
            bloom = dummyParam,
            xfadeSpeed = dummyParam,
            queueNext = dummyParam,
            queuePrev = dummyParam,
            bgQueueNext = dummyParam,
            bgQueuePrev = dummyParam,
            tapTempo = dummyParam,
            levelA = dummyParam.copy(baseValue = 0.8f),
            levelB = dummyParam.copy(baseValue = 0.6f),
            levelBG = dummyParam.copy(baseValue = 0.4f),
            levelPV = dummyParam.copy(baseValue = 0.2f),
            masterLevel = dummyParam.copy(baseValue = 0.9f)
        )
        val session = SessionStateDto(
            version = 6,
            deckA = dummyDeck,
            deckB = dummyDeck.copy(name = "Deck B"),
            deckBG = dummyDeck.copy(name = "Deck BG", isEmpty = true),
            deckPV = dummyDeck.copy(name = "Deck PV", isEmpty = true),
            mixer = mixerDto,
            queue = listOf("presets/test.lsd"),
            activeIndex = 0,
            isAutoVJEnabled = true,
            bgQueue = listOf("presets/bg.lsd"),
            bgActiveIndex = 0,
            isAutoBGEnabled = true,
            isRepeatEnabled = true,
            isShuffleEnabled = true,
            isFxAutoEnabled = true
        )

        val jsonStr = json.encodeToString(session)
        val decoded = json.decodeFromString<SessionStateDto>(jsonStr)
        assertEquals(6, decoded.version)
        assertTrue(decoded.isFxAutoEnabled && !decoded.isFxBgAutoEnabled)
        assertEquals("Deck A", decoded.deckA.name)
        assertEquals("Deck B", decoded.deckB.name)
        assertNotNull(decoded.deckBG)
        assertNotNull(decoded.deckPV)
        assertEquals("Deck BG", decoded.deckBG.name)
        assertEquals("Deck PV", decoded.deckPV.name)
        assertTrue(decoded.deckBG.isEmpty)
        assertNotNull(decoded.mixer.masterLevel)
        assertEquals(0.9f, decoded.mixer.masterLevel?.baseValue)
        assertNotNull(decoded.mixer.xfadeSpeed)
        assertEquals(0.5f, decoded.mixer.xfadeSpeed?.baseValue)
        assertNotNull(decoded.mixer.queueNext)
        assertEquals(0.5f, decoded.mixer.queueNext?.baseValue)
        assertNotNull(decoded.mixer.queuePrev)
        assertEquals(0.5f, decoded.mixer.queuePrev?.baseValue)
        assertTrue(decoded.isRepeatEnabled)
        assertTrue(decoded.isShuffleEnabled)
        assertTrue(decoded.isAutoBGEnabled)
        assertEquals(listOf("presets/bg.lsd"), decoded.bgQueue)
        assertEquals(0.8f, decoded.mixer.levelA?.baseValue)
        assertEquals(0.6f, decoded.mixer.levelB?.baseValue)
        assertEquals(0.4f, decoded.mixer.levelBG?.baseValue)
        assertEquals(0.2f, decoded.mixer.levelPV?.baseValue)
        assertEquals(0.9f, decoded.mixer.masterLevel?.baseValue)
    }

    @Test
    fun testSessionStateDtoRoundTripsRackUnitMacroBanks() {
        val dummyParam = ParameterDto(
            baseValue = 0.5f,
            baseMin = 0.0f,
            baseMax = 1.0f,
            randomizeBase = false,
            modulators = emptyList()
        )
        val dummyDeck = DeckPresetDto(
            name = "Deck A",
            visualSourceType = "mandala",
            parameters = emptyMap(),
            globalAlpha = dummyParam,
            isEmpty = false
        )
        val mixerDto = MixerDto(
            crossfade = dummyParam,
            masterAlpha = dummyParam,
            blendMode = 4.0f
        )

        // A canonical per-deck bank with a curated knob binding, keyed by the deck's stable id.
        val curatedKnob = MacroControl(
            label = "ZOOM",
            value = 0.5f,
            bindings = mutableListOf(
                MacroBinding(
                    unitInstanceId = "deckA",
                    parameterId = "viewZoom",
                    targetType = MacroTargetType.PARAM_BASE_VALUE,
                    minVal = 0.2f,
                    maxVal = 3.0f
                )
            )
        )
        val deckAUnitBank = MacroBank(knobs = listOf(curatedKnob) + List(7) { MacroControl(label = "KNOB ${it + 2}") })

        val session = SessionStateDto(
            deckA = dummyDeck,
            deckB = dummyDeck.copy(name = "Deck B"),
            mixer = mixerDto,
            queue = emptyList(),
            activeIndex = -1,
            isAutoVJEnabled = false,
            deckMacroBanks = mapOf("deckA" to deckAUnitBank)
        )

        val jsonStr = json.encodeToString(session)
        val decoded = json.decodeFromString<SessionStateDto>(jsonStr)

        assertEquals(1, decoded.deckMacroBanks.size)
        val restoredBank = decoded.deckMacroBanks["deckA"]
        assertNotNull(restoredBank)
        val restoredBinding = restoredBank.knobs[0].bindings.first()
        assertEquals("deckA", restoredBinding.unitInstanceId)
        assertEquals("viewZoom", restoredBinding.parameterId)
        assertEquals(0.2f, restoredBinding.minVal)
        assertEquals(3.0f, restoredBinding.maxVal)
        assertEquals("ZOOM", restoredBank.knobs[0].label)
    }

    @Test
    fun testSessionStateDtoWithoutDeckMacroBanksFieldDecodesGracefully() {
        // Simulates a session file saved before deckMacroBanks existed: the field is simply
        // absent from the JSON. Must decode without error and default to an empty map so
        // SessionSerializer.loadSession() falls back to an empty MacroBank for every canonical id.
        val legacyJson = """
            {
              "version": 6,
              "deckA": {"name": "Deck A", "visualSourceType": "mandala", "parameters": {}, "feedbackParameters": {}},
              "deckB": {"name": "Deck B", "visualSourceType": "mandala", "parameters": {}, "feedbackParameters": {}},
              "mixer": {
                "crossfade": {"baseValue": 0.0, "baseMin": -1.0, "baseMax": 1.0, "randomizeBase": false, "modulators": []},
                "masterAlpha": {"baseValue": 1.0, "baseMin": 0.0, "baseMax": 1.0, "randomizeBase": false, "modulators": []},
                "blendMode": 0.0
              },
              "queue": [],
              "activeIndex": -1,
              "isAutoVJEnabled": false
            }
        """.trimIndent()

        val decoded = json.decodeFromString<SessionStateDto>(legacyJson)
        assertTrue(decoded.deckMacroBanks.isEmpty())
    }

    private fun tempPreset(prefix: String): File =
        File.createTempFile(prefix, ".lsd").apply { writeText("{}"); deleteOnExit() }

    private fun absent(name: String): String = File(System.getProperty("java.io.tmpdir"), "$name-absent.lsd").absolutePath

    @Test
    fun testRestoredQueueMissingActiveFallsToNextSurvivor() {
        val first = tempPreset("first")
        val third = tempPreset("third")
        val restored = PresetManager.resolveRestoredQueue(
            listOf(first.absolutePath, absent("second"), third.absolutePath),
            activeIndex = 1
        )
        assertEquals(listOf(first.absoluteFile, third.absoluteFile), restored.files.map { it.absoluteFile })
        assertEquals(1, restored.activeIndex)
        assertEquals(listOf(absent("second")), restored.unresolvedPaths)
    }

    @Test
    fun testRestoredQueueMissingActiveWithNoLaterSurvivorUsesFirst() {
        val first = tempPreset("first")
        val restored = PresetManager.resolveRestoredQueue(
            listOf(first.absolutePath, absent("second"), absent("third")),
            activeIndex = 1
        )
        assertEquals(listOf(first.absoluteFile), restored.files.map { it.absoluteFile })
        assertEquals(0, restored.activeIndex)
    }

    @Test
    fun testRestoredQueueMissingFirstItemShiftsActiveIndex() {
        val second = tempPreset("second")
        val third = tempPreset("third")
        val restored = PresetManager.resolveRestoredQueue(
            listOf(absent("first"), second.absolutePath, third.absolutePath),
            activeIndex = 1
        )
        assertEquals(listOf(second.absoluteFile, third.absoluteFile), restored.files.map { it.absoluteFile })
        assertEquals(0, restored.activeIndex)
    }

    @Test
    fun testRestoredQueueAllMissingIsEmpty() {
        val paths = listOf(absent("a"), absent("b"))
        val restored = PresetManager.resolveRestoredQueue(paths, activeIndex = 0)
        assertTrue(restored.files.isEmpty())
        assertEquals(-1, restored.activeIndex)
        assertEquals(paths, restored.unresolvedPaths)
    }

    @Test
    fun testRestoredQueueNotStartedStaysNotStarted() {
        val first = tempPreset("first")
        val restored = PresetManager.resolveRestoredQueue(listOf(first.absolutePath, absent("second")), activeIndex = -1)
        assertEquals(1, restored.files.size)
        assertEquals(-1, restored.activeIndex, "Next must still play the first item")
    }

    private fun clearQueues() {
        PlayQueueManager.restoreSessionQueue(emptyList(), -1, false, false, false)
        BgQueueManager.restoreSessionQueue(emptyList(), -1, false, false, false)
        TransitionQueueManager.restoreSessionQueue(emptyList(), -1)
        FXQueueManager.restoreSaved(emptyList(), -1, repeat = false, shuffle = false)
        FXBgQueueManager.restoreSaved(emptyList(), -1, repeat = false, shuffle = false)
    }

    private fun sessionWithQueues(): SessionStateDto {
        val param = ParameterDto(0f, 0f, 1f, false, emptyList())
        val deck = DeckPresetDto(name = "Deck A", visualSourceType = "mandala", parameters = emptyMap(), globalAlpha = param, isEmpty = true)
        return SessionStateDto(
            deckA = deck, deckB = deck, mixer = MixerDto(param), queue = emptyList(), activeIndex = -1, isAutoVJEnabled = false
        )
    }

    @Test
    fun testFxQueuesAreRestored() {
        val fx = tempPreset("fxone")
        val chain = tempPreset("chain")
        val bg = tempPreset("bgfx")
        try {
            val saved = sessionWithQueues().copy(
                fxQueue = listOf(fx.absolutePath, chain.absolutePath), fxActiveIndex = 1, isFxShuffleEnabled = true,
                fxBgQueue = listOf(bg.absolutePath, absent("gone")), fxBgActiveIndex = -1, isFxBgRepeatEnabled = true
            )
            val decoded = json.decodeFromString<SessionStateDto>(json.encodeToString(saved))
            val missing = SessionSerializer.restoreQueues(decoded) { false }

            assertEquals(listOf(absent("gone")), missing)
            assertEquals(listOf(fx.absoluteFile, chain.absoluteFile), FXQueueManager.queue.map { it.absoluteFile })
            assertEquals(1, FXQueueManager.activeIndex)
            assertTrue(FXQueueManager.isShuffleEnabled)
            assertFalse(FXQueueManager.isRepeatEnabled)
            assertEquals(setOf(1), FXQueueManager.playedIndices.toSet())
            assertEquals(listOf(bg.absoluteFile), FXBgQueueManager.queue.map { it.absoluteFile })
            assertEquals(-1, FXBgQueueManager.activeIndex)
            assertTrue(FXBgQueueManager.isRepeatEnabled)
        } finally {
            clearQueues()
        }
    }

    @Test
    fun testUnstartedPresetQueuesStayUnstarted() {
        val a = tempPreset("first").absolutePath
        try {
            SessionSerializer.restoreQueues(sessionWithQueues().copy(queue = listOf(a), bgQueue = listOf(a))) { false }
            assertEquals(1, BgQueueManager.queue.size)
            assertEquals(-1, PlayQueueManager.activeIndex)
            assertEquals(-1, BgQueueManager.activeIndex)
        } finally {
            clearQueues()
        }
    }

    @Test
    fun testStockTransitionsSurviveARestart() {
        assertEquals("film_burn", SessionSerializer.serializeTransitionItem(File("film_burn")))
        assertEquals("wipe", SessionSerializer.serializeTransitionItem(File("stock/wipe.fs")))
        assertTrue(SessionSerializer.serializeTransitionItem(File("library/transitions/gone.lsdtrans")).endsWith("gone.lsdtrans"))
        try {
            // The middle one is how older sessions wrote a stock id.
            val old = File("wipe").absolutePath
            val session = sessionWithQueues().copy(
                transQueue = listOf("film_burn", old, "not_a_transition", "library/transitions/wipe.lsdtrans"), transActiveIndex = 1
            )
            val missing = SessionSerializer.restoreQueues(session) { it == "film_burn" || it == "wipe" }
            assertEquals(listOf("film_burn", "wipe"), TransitionQueueManager.queue.map { it.path })
            assertEquals(1, TransitionQueueManager.activeIndex)
            assertEquals(listOf("not_a_transition", "library/transitions/wipe.lsdtrans"), missing)
        } finally {
            clearQueues()
        }
    }

    @Test
    fun testRandomizeTriggerKeepsItsModulatorsButNotAnIdlePosition() {
        fun trigger() = ModulatableParameter(0f, minClamp = 0f, maxClamp = 1f, isRandomizeDisabled = true)
        val saved = trigger().apply {
            baseValue = 0.25f
            modulators.add(CvModulator(sourceId = "lfo", depth = 0.5f, subdivision = 16f))
        }
        val running = trigger()
        SessionSerializer.restoreRandomizeTrigger(running, saved.toDto())
        assertEquals(0.25f, running.baseValue)
        assertEquals(16f, running.modulators.single().subdivision)

        saved.modulators.clear()
        val idle = trigger()
        SessionSerializer.restoreRandomizeTrigger(idle, saved.toDto())
        assertEquals(0f, idle.baseValue, "an idle trigger above 0 would morph the restored picture")
        assertEquals(0f, idle.value)
    }

    @Test
    fun testSessionPathSerialization() {
        val root = File("library").absoluteFile
        val presetFile = File(root, "presets/MyPreset.lsd")
        
        val serialized = PresetManager.serializeSessionPath(presetFile)
        assertEquals("\${LIBRARY}/presets/MyPreset.lsd", serialized)
        
        val outsideFile = File("/tmp/some_other_place.lsd")
        val serializedOutside = PresetManager.serializeSessionPath(outsideFile)
        assertEquals(outsideFile.absolutePath.replace('\\', '/'), serializedOutside)
    }

    @Test
    fun testSessionPathResolution() {
        val root = File("library").absoluteFile
        val presetFile = File(root, "presets/MyPreset.lsd")
        presetFile.parentFile.mkdirs()
        presetFile.writeText("{}")
        
        val resolved = PresetManager.resolveSessionPath("presets/MyPreset.lsd")
        assertEquals(presetFile.absoluteFile, resolved?.absoluteFile)
        
        val outsideFile = File.createTempFile("outside", ".lsd")
        outsideFile.writeText("{}")
        
        val resolvedOutside = PresetManager.resolveSessionPath(outsideFile.absolutePath)
        assertEquals(outsideFile.absoluteFile, resolvedOutside?.absoluteFile)
        
        val missing = PresetManager.resolveSessionPath("missing/Preset.lsd")
        assertNull(missing)
        
        presetFile.delete()
        outsideFile.delete()
    }
    
    @Test
    fun testRestoredQueueUnresolvedItems() {
        PresetManager.sessionState = SessionState()
        val root = File("library").absoluteFile
        val presetFile = File(root, "presets/MyPreset.lsd")
        presetFile.parentFile.mkdirs()
        presetFile.writeText("{}")
        
        val result = PresetManager.resolveRestoredQueue(
            listOf("presets/MyPreset.lsd", "presets/MissingPreset.lsd"),
            activeIndex = 0
        )
        PresetManager.sessionState = PresetManager.sessionState.copy(unresolvedItems = result.unresolvedPaths)
        
        val unresolved = PresetManager.sessionState.unresolvedItems
        assertEquals(listOf("presets/MissingPreset.lsd"), unresolved)
        assertEquals(listOf("presets/MissingPreset.lsd"), result.unresolvedPaths)
        
        presetFile.delete()
    }

    @Test
    fun testCombinedQueueUnresolvedItems() {
        val root = File("library").absoluteFile
        val mainFile = File(root, "presets/ExistingMain.lsd").apply {
            parentFile.mkdirs()
            writeText("{}")
        }
        val bgFile = File(root, "presets/ExistingBg.lsd").apply {
            parentFile.mkdirs()
            writeText("{}")
        }

        val resMain = PresetManager.resolveRestoredQueue(
            listOf("presets/ExistingMain.lsd", "presets/MissingMain1.lsd"),
            activeIndex = 0
        )
        val resBg = PresetManager.resolveRestoredQueue(
            listOf("presets/ExistingBg.lsd", "presets/MissingBg1.lsd"),
            activeIndex = 0
        )

        val combined = (resMain.unresolvedPaths + resBg.unresolvedPaths).distinct()
        PresetManager.sessionState = PresetManager.sessionState.copy(unresolvedItems = combined)

        assertEquals(2, PresetManager.sessionState.unresolvedItems.size)
        assertTrue(PresetManager.sessionState.unresolvedItems.contains("presets/MissingMain1.lsd"))
        assertTrue(PresetManager.sessionState.unresolvedItems.contains("presets/MissingBg1.lsd"))

        mainFile.delete()
        bgFile.delete()
    }

    @Test
    fun testRestoredDeckMacroBanksClampedToDefaultKnobCount() {
        val dummyBank8 = MacroBank(knobs = List(8) { MacroControl(label = "KNOB ${it + 1}") })
        val mixer = io.mockk.mockk<Mixer>(relaxed = true)
        val tempSessionFile = File(PresetManager.LIBRARY_ROOT, "last_session.json")
        val backupContent = if (tempSessionFile.exists()) tempSessionFile.readText() else null
        // The relaxed mock mixer makes the restore throw after the banks load, so loadSession keeps the file as
        // last_session.json.unreadable-<time> in the real library; remove those copies again.
        val unreadableBefore = tempSessionFile.parentFile.list()?.filter { it.startsWith("last_session.json.unreadable") }?.toSet() ?: emptySet()

        try {
            val dummyParam = ParameterDto(0.5f, 0f, 1f, false, emptyList())
            val dummyDeck = DeckPresetDto(
                name = "Deck A",
                visualSourceType = "mandala",
                parameters = emptyMap(),
                globalAlpha = dummyParam,
                isEmpty = false
            )
            val dummyMixer = MixerDto(dummyParam, dummyParam, 0f)
            val sessionWith8KnobDecks = SessionStateDto(
                deckA = dummyDeck,
                deckB = dummyDeck.copy(name = "Deck B"),
                mixer = dummyMixer,
                queue = emptyList(),
                activeIndex = -1,
                isAutoVJEnabled = false,
                deckMacroBanks = mapOf(
                    MacroEngine.DECK_A to dummyBank8,
                    MacroEngine.DECK_B to dummyBank8,
                    MacroEngine.TRANS to dummyBank8
                )
            )
            tempSessionFile.parentFile.mkdirs()
            tempSessionFile.writeText(json.encodeToString(sessionWith8KnobDecks))

            SessionSerializer.loadSession(mixer)

            val deckABank = MacroEngine.getBank(MacroEngine.DECK_A)
            assertNotNull(deckABank)
            assertEquals(4, deckABank.knobs.size, "Deck A bank should be clamped to 4 knobs")

            val deckBBank = MacroEngine.getBank(MacroEngine.DECK_B)
            assertNotNull(deckBBank)
            assertEquals(4, deckBBank.knobs.size, "Deck B bank should be clamped to 4 knobs")

            val transBank = MacroEngine.getBank(MacroEngine.TRANS)
            assertNotNull(transBank)
            assertEquals(4, transBank.knobs.size, "TRANS bank should be clamped to 4 knobs")
        } finally {
            if (backupContent != null) {
                tempSessionFile.writeText(backupContent)
            } else {
                tempSessionFile.delete()
            }
            tempSessionFile.parentFile.listFiles { f -> f.name.startsWith("last_session.json.unreadable") && f.name !in unreadableBefore }?.forEach { it.delete() }
        }
    }
}

