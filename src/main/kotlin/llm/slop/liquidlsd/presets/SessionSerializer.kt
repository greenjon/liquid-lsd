package llm.slop.liquidlsd.presets

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import llm.slop.liquidlsd.models.*
import llm.slop.liquidlsd.rendering.Deck
import llm.slop.liquidlsd.rendering.Mixer
import mu.KotlinLogging
import java.io.File

object SessionSerializer {
    private val logger = KotlinLogging.logger {}

    private val sessionFile get() = File(PresetManager.LIBRARY_ROOT, "last_session.json")

    /**
     * Persists the active session, including the canonical per-deck/mixer/FX-bank macro banks, and returns once it is on
     * disk (the save at shutdown). The write goes through the preset IO thread after any autosave still queued there, so
     * an older autosave can never land on top of it.
     */
    fun saveSession(mixer: Mixer) {
        val content = encodeSession(mixer) ?: return
        try {
            PresetManager.presetIoExecutor.submit { writeSession(content) }.get()
        } catch (e: Exception) {
            logger.error(e) { "Failed to save session state" }
        }
    }

    /** The periodic autosave: the session is taken on the render thread (it reads live decks and banks) and written on the preset IO thread. */
    fun saveSessionLater(mixer: Mixer) {
        val content = encodeSession(mixer) ?: return
        PresetManager.presetIoExecutor.execute { writeSession(content) }
    }

    private fun writeSession(content: String) {
        try {
            val file = sessionFile
            file.parentFile?.mkdirs()
            llm.slop.liquidlsd.utils.AtomicFile.write(file, content)
            logger.info { "Successfully saved session state to ${file.name}" }
        } catch (e: Exception) {
            logger.error(e) { "Failed to save session state" }
        }
    }

    /** The session as JSON, or null (logged) when it can't be built. Render thread only. */
    private fun encodeSession(mixer: Mixer): String? {
        try {

            val deckADto = if (mixer.deckA.isEmpty) PresetManager.emptyDeckDto(mixer.deckA, mixer) else mixer.deckA.toDto(PresetManager.activePresetA ?: "Deck A")
            val deckBDto = if (mixer.deckB.isEmpty) PresetManager.emptyDeckDto(mixer.deckB, mixer) else mixer.deckB.toDto(PresetManager.activePresetB ?: "Deck B")
            val deckBGDto = if (mixer.deckBG.isEmpty) PresetManager.emptyDeckDto(mixer.deckBG, mixer) else mixer.deckBG.toDto(PresetManager.activePresetBG ?: "Deck BG")
            val deckPVDto = if (mixer.deckPV.isEmpty) PresetManager.emptyDeckDto(mixer.deckPV, mixer) else mixer.deckPV.toDto(PresetManager.activePresetPV ?: "Deck PV")
            
            val transSlot = mixer.transitionFilter?.takeIf { it.id.isNotEmpty() }?.let { trans ->
                FXSlotDto(
                    filterId = trans.id,
                    enabled = trans.enabled,
                    dryWet = trans.dryWet.toDto(),
                    parameters = trans.parameters.mapValues { it.value.toDto() }
                )
            }

            val mixerDto = MixerDto(
                crossfade = mixer.crossfade.toDto(),
                xfadeSpeed = mixer.xfadeSpeed.toDto(),
                queueNext = mixer.queueNext.toDto(),
                queuePrev = mixer.queuePrev.toDto(),
                bgQueueNext = mixer.bgQueueNext.toDto(),
                bgQueuePrev = mixer.bgQueuePrev.toDto(),
                transQueueNext = mixer.transQueueNext.toDto(),
                transQueuePrev = mixer.transQueuePrev.toDto(),
                fxQueueNext = mixer.fxQueueNext.toDto(),
                fxQueuePrev = mixer.fxQueuePrev.toDto(),
                fxBgQueueNext = mixer.fxBgQueueNext.toDto(),
                fxBgQueuePrev = mixer.fxBgQueuePrev.toDto(),
                tapTempo = mixer.tapTempo.toDto(),
                setPrev = mixer.setPrev.toDto(),
                setNext = mixer.setNext.toDto(),
                stylePrev = mixer.stylePrev.toDto(),
                styleNext = mixer.styleNext.toDto(),
                randDeckA = mixer.randDeckA.toDto(),
                randDeckB = mixer.randDeckB.toDto(),
                randDeckBG = mixer.randDeckBG.toDto(),
                randDeckPV = mixer.randDeckPV.toDto(),
                randAll = mixer.randAll.toDto(),
                levelA = mixer.levelA.toDto(),
                levelB = mixer.levelB.toDto(),
                levelBG = mixer.levelBG.toDto(),
                levelPV = mixer.levelPV.toDto(),
                masterLevel = mixer.masterLevel.toDto(),
                transitionSlot = transSlot,
                masterFxChain = mixer.masterFxChain.toFxChainDto(),
                masterFxChainSource = mixer.masterFxChain.sourceFile?.let { serializeSessionPath(it) },
                deckAFxChain = mixer.deckA.fxChain.toFxChainDto(),
                deckAFxChainSource = mixer.deckA.fxChain.sourceFile?.let { serializeSessionPath(it) },
                deckBFxChain = mixer.deckB.fxChain.toFxChainDto(),
                deckBFxChainSource = mixer.deckB.fxChain.sourceFile?.let { serializeSessionPath(it) },
                deckBGFxChain = mixer.deckBG.fxChain.toFxChainDto(),
                deckBGFxChainSource = mixer.deckBG.fxChain.sourceFile?.let { serializeSessionPath(it) },
                deckPVFxChain = mixer.deckPV.fxChain.toFxChainDto(),
                deckPVFxChainSource = mixer.deckPV.fxChain.sourceFile?.let { serializeSessionPath(it) },
                bypassedFxChains = sessionFxChains(mixer).filter { !it.second.enabled }.map { it.first }
            )

            val session = SessionStateDto(
                deckA = deckADto,
                deckB = deckBDto,
                deckBG = deckBGDto,
                deckPV = deckPVDto,
                mixer = mixerDto,
                queue = PlayQueueManager.queue.map { serializeSessionPath(it) },
                activeIndex = PlayQueueManager.activeIndex,
                isAutoVJEnabled = PlayQueueManager.isAutoVJEnabled,
                isRepeatEnabled = PlayQueueManager.isRepeatEnabled,
                isShuffleEnabled = PlayQueueManager.isShuffleEnabled,
                bgQueue = BgQueueManager.queue.map { serializeSessionPath(it) },
                bgActiveIndex = BgQueueManager.activeIndex,
                isAutoBGEnabled = BgQueueManager.isAutoBGEnabled,
                isBgRepeatEnabled = BgQueueManager.isRepeatEnabled,
                isBgShuffleEnabled = BgQueueManager.isShuffleEnabled,
                transQueue = TransitionQueueManager.queue.map { serializeTransitionItem(it) },
                transActiveIndex = TransitionQueueManager.activeIndex,
                isTransAutoAdvanceEnabled = TransitionQueueManager.isAutoAdvanceEnabled,
                isTransRepeatEnabled = TransitionQueueManager.isRepeatEnabled,
                isTransShuffleEnabled = TransitionQueueManager.isShuffleEnabled,
                fxQueue = FXQueueManager.queue.map { serializeSessionPath(it) },
                fxActiveIndex = FXQueueManager.activeIndex,
                isFxAutoEnabled = FXQueueManager.isAutoEnabled,
                isFxRepeatEnabled = FXQueueManager.isRepeatEnabled,
                isFxShuffleEnabled = FXQueueManager.isShuffleEnabled,
                fxBgQueue = FXBgQueueManager.queue.map { serializeSessionPath(it) },
                fxBgActiveIndex = FXBgQueueManager.activeIndex,
                isFxBgAutoEnabled = FXBgQueueManager.isAutoEnabled,
                isFxBgRepeatEnabled = FXBgQueueManager.isRepeatEnabled,
                isFxBgShuffleEnabled = FXBgQueueManager.isShuffleEnabled,
                loadedSet = ShowFiles.loaded(ShowKind.SET),
                loadedStyle = ShowFiles.loaded(ShowKind.STYLE),
                deckMacroBanks = llm.slop.liquidlsd.macro.MacroEngine.CANONICAL_BANK_IDS.associateWith {
                    llm.slop.liquidlsd.macro.MacroEngine.getBank(it) ?: llm.slop.liquidlsd.macro.MacroEngine.newBankFor(it)
                }
            )
            
            return PresetManager.json.encodeToString(session)
        } catch (e: Exception) {
            logger.error(e) { "Failed to save session state" }
            return null
        }
    }

    /**
     * Restores the active session, including registering all canonical per-deck/mixer/FX-bank macro
     * banks with [llm.slop.liquidlsd.macro.MacroEngine] -- independent of whether the Performance
     * panel or Column 3's MACROS tab is ever opened this run, since both read/write these
     * same resident banks directly (see [llm.slop.liquidlsd.macro.MacroEngine.CANONICAL_BANK_IDS]).
     */
    fun loadSession(mixer: Mixer) {
        try {
            val sessionFile = File(PresetManager.LIBRARY_ROOT, "last_session.json")
            if (!sessionFile.exists()) {
                logger.info { "No previous session file found. Initializing default state." }
                startEmpty(mixer)
                loadInitialPreset(mixer)
                return
            }
            val content = sessionFile.readText()
            val session = PresetManager.json.decodeFromString<SessionStateDto>(content)
            
            val mDto = session.mixer

            mixer.crossfade.applyDto(mDto.crossfade)
            mDto.levelA?.let { mixer.levelA.applyDto(it) }
            mDto.levelB?.let { mixer.levelB.applyDto(it) }
            mDto.levelBG?.let { mixer.levelBG.applyDto(it) }
            mDto.levelPV?.let { mixer.levelPV.applyDto(it) }
            if (mDto.masterLevel != null) {
                mixer.masterLevel.applyDto(mDto.masterLevel)
            } else if (mDto.masterAlpha != null) {
                mixer.masterLevel.applyDto(mDto.masterAlpha)
            }

            mixer.setTransition(null)
            mDto.transitionSlot?.let { transDto ->
                mixer.setTransition(transDto.filterId)
                mixer.transitionFilter?.let { trans ->
                    trans.enabled = transDto.enabled
                    trans.dryWet.applyDto(transDto.dryWet)
                    for ((key, paramDto) in transDto.parameters) {
                        trans.parameters[key]?.applyDto(paramDto)
                    }
                }
            }

            mixer.deckA.applyDto(session.deckA)
            mixer.deckB.applyDto(session.deckB)
            
            val bgDto = session.deckBG ?: PresetManager.emptyDeckDto(mixer.deckBG, mixer)
            mixer.deckBG.applyDto(bgDto)

            val pvDto = session.deckPV ?: PresetManager.emptyDeckDto(mixer.deckPV, mixer)
            mixer.deckPV.applyDto(pvDto)

            mDto.masterFxChain?.let { restoreFxChain(mixer.masterFxChain, it, mDto.masterFxChainSource) }
            mDto.deckAFxChain?.let { restoreFxChain(mixer.deckA.fxChain, it, mDto.deckAFxChainSource) }
            mDto.deckBFxChain?.let { restoreFxChain(mixer.deckB.fxChain, it, mDto.deckBFxChainSource) }
            mDto.deckBGFxChain?.let { restoreFxChain(mixer.deckBG.fxChain, it, mDto.deckBGFxChainSource) }
            mDto.deckPVFxChain?.let { restoreFxChain(mixer.deckPV.fxChain, it, mDto.deckPVFxChainSource) }
            for ((name, chain) in sessionFxChains(mixer)) chain.enabled = name !in mDto.bypassedFxChains

            mDto.xfadeSpeed?.let { mixer.xfadeSpeed.applyDto(it) }
            mDto.queueNext?.let { mixer.queueNext.applyDto(it) }
            mDto.queuePrev?.let { mixer.queuePrev.applyDto(it) }
            mDto.bgQueueNext?.let { mixer.bgQueueNext.applyDto(it) }
            mDto.bgQueuePrev?.let { mixer.bgQueuePrev.applyDto(it) }
            mDto.transQueueNext?.let { mixer.transQueueNext.applyDto(it) }
            mDto.transQueuePrev?.let { mixer.transQueuePrev.applyDto(it) }
            mDto.fxQueueNext?.let { mixer.fxQueueNext.applyDto(it) }
            mDto.fxQueuePrev?.let { mixer.fxQueuePrev.applyDto(it) }
            mDto.fxBgQueueNext?.let { mixer.fxBgQueueNext.applyDto(it) }
            mDto.fxBgQueuePrev?.let { mixer.fxBgQueuePrev.applyDto(it) }
            mDto.tapTempo?.let { mixer.tapTempo.applyDto(it) }
            mDto.setPrev?.let { mixer.setPrev.applyDto(it) }
            mDto.setNext?.let { mixer.setNext.applyDto(it) }
            mDto.stylePrev?.let { mixer.stylePrev.applyDto(it) }
            mDto.styleNext?.let { mixer.styleNext.applyDto(it) }
            mDto.randDeckA?.let { restoreRandomizeTrigger(mixer.randDeckA, it) }
            mDto.randDeckB?.let { restoreRandomizeTrigger(mixer.randDeckB, it) }
            mDto.randDeckBG?.let { restoreRandomizeTrigger(mixer.randDeckBG, it) }
            mDto.randDeckPV?.let { restoreRandomizeTrigger(mixer.randDeckPV, it) }
            mDto.randAll?.let { restoreRandomizeTrigger(mixer.randAll, it) }
            mixer.queueNext.baseValue = 0f
            mixer.queuePrev.baseValue = 0f
            mixer.bgQueueNext.baseValue = 0f
            mixer.bgQueuePrev.baseValue = 0f
            mixer.transQueueNext.baseValue = 0f
            mixer.transQueuePrev.baseValue = 0f
            mixer.fxQueueNext.baseValue = 0f
            mixer.fxQueuePrev.baseValue = 0f
            mixer.fxBgQueueNext.baseValue = 0f
            mixer.fxBgQueuePrev.baseValue = 0f
            mixer.tapTempo.baseValue = 0f
            mixer.setPrev.baseValue = 0f
            mixer.setNext.baseValue = 0f
            mixer.stylePrev.baseValue = 0f
            mixer.styleNext.baseValue = 0f
            mixer.syncQueueTriggerPrevValues()
            
            val allUnresolved = mutableListOf<String>()

            mDto.transitionSlot?.let { transDto ->
                if (transDto.filterId.isNotBlank() && !llm.slop.liquidlsd.rendering.isf.ISFTransitionRegistry.hasTransition(transDto.filterId)) {
                    allUnresolved.add("Transition filter not found: ${transDto.filterId}")
                }
            }
            val fxChainDtos = listOf(
                "Master FX" to mDto.masterFxChain, "Deck A FX" to mDto.deckAFxChain, "Deck B FX" to mDto.deckBFxChain,
                "Deck BG FX" to mDto.deckBGFxChain, "Deck PV FX" to mDto.deckPVFxChain
            )
            for ((chainLabel, chainDto) in fxChainDtos) {
                chainDto?.slots?.forEachIndexed { i, fxDto ->
                    if (fxDto != null && fxDto.filterId.isNotBlank() && llm.slop.liquidlsd.rendering.isf.ISFFilterRegistry.availableFilters.none { it.id == fxDto.filterId }) {
                        allUnresolved.add("$chainLabel${i + 1} filter not found: ${fxDto.filterId}")
                    }
                }
            }

            val deckDtos = listOf("A" to session.deckA, "B" to session.deckB, "BG" to bgDto, "PV" to pvDto)
            for ((deckName, dDto) in deckDtos) {
                if (!dDto.isEmpty && dDto.visualSourceType.isNotBlank() && dDto.visualSourceType != "mandala" && dDto.visualSourceType != "blank") {
                    val found = llm.slop.liquidlsd.rendering.VisualSourceRegistry.availableSources.any { it.id == dDto.visualSourceType }
                    if (!found) {
                        allUnresolved.add("Deck $deckName source not found: ${dDto.visualSourceType}")
                    }
                }
            }

            allUnresolved.addAll(restoreQueues(session))
            ShowFiles.restoreLoaded(session.loadedSet, session.loadedStyle)

            for (canonicalId in llm.slop.liquidlsd.macro.MacroEngine.CANONICAL_BANK_IDS) {
                val targetCount = llm.slop.liquidlsd.macro.MacroEngine.defaultKnobCountFor(canonicalId)
                val rawBank = session.deckMacroBanks[canonicalId]
                val bank = if (rawBank != null) {
                    if (canonicalId == llm.slop.liquidlsd.macro.MacroEngine.MASTER) {
                        llm.slop.liquidlsd.macro.MacroEngine.relabelLegacyMasterKnobs(rawBank)
                    }
                    if (rawBank.knobs.size != targetCount) {
                        val clampedKnobs = rawBank.knobs.take(targetCount).toMutableList()
                        while (clampedKnobs.size < targetCount) {
                            clampedKnobs.add(llm.slop.liquidlsd.macro.MacroControl(label = "KNOB ${clampedKnobs.size + 1}"))
                        }
                        rawBank.copy(knobs = clampedKnobs)
                    } else {
                        rawBank
                    }
                } else {
                    llm.slop.liquidlsd.macro.MacroEngine.newBankFor(canonicalId)
                }
                llm.slop.liquidlsd.macro.MacroEngine.registerBank(canonicalId, bank)
            }
            // After the banks are registered: setActive snapshots the live bank as the dirty baseline,
            // so a restored deck whose knobs are later edited counts as having unsaved changes.
            val presetFiles by lazy { presetFilesByName() }
            fun restoreActive(slot: DeckSlot, dto: DeckPresetDto) {
                // A deck whose source is missing was left empty by applyDto (and reported as unresolved above).
                if (dto.isEmpty || slot.deck(mixer).isEmpty) PresetManager.clearActive(slot)
                else {
                    val file = presetFileNamed(dto.name, presetFiles)
                    PresetManager.setActive(
                        slot, restoredPresetName(dto.name, slot, file != null),
                        slot.deck(mixer).toDto(dto.name, dto.tags).copy(presetNotes = dto.presetNotes, paramNotes = dto.paramNotes),
                        file
                    )
                }
            }
            restoreActive(DeckSlot.A, session.deckA)
            restoreActive(DeckSlot.B, session.deckB)
            restoreActive(DeckSlot.BG, bgDto)
            restoreActive(DeckSlot.PV, pvDto)
            // Refresh FX row knob labels/bindings against the chains actually restored above. Not
            // forced: FxMacroSync's ownership rule leaves any knob the user retargeted untouched.
            llm.slop.liquidlsd.macro.FxMacroSync.syncAll(mixer)
            llm.slop.liquidlsd.macro.TransitionMacroSync.sync(mixer)

            PresetManager.sessionState = PresetManager.sessionState.copy(unresolvedItems = allUnresolved.distinct())
            llm.slop.liquidlsd.midi.MidiMappingManager.invalidateBindings()
            llm.slop.liquidlsd.parameters.ParameterResolver.clearCache()
            logger.info { "Successfully loaded session state from ${sessionFile.name} (unresolved items: ${allUnresolved.size})" }
        } catch (e: Exception) {
            logger.error(e) { "Failed to load session state, falling back to empty" }
            llm.slop.liquidlsd.utils.AtomicFile.keepUnreadable(File(PresetManager.LIBRARY_ROOT, "last_session.json"), "the last session")
            startEmpty(mixer)
        }
    }

    /** Puts back all five queues as they were saved, without loading anything onto a deck. Returns the entries whose file is gone. */
    internal fun restoreQueues(
        session: SessionStateDto,
        isStockTransition: (String) -> Boolean = llm.slop.liquidlsd.rendering.isf.ISFTransitionRegistry::hasTransition
    ): List<String> {
        val ab = resolveRestoredQueue(session.queue, session.activeIndex)
        PlayQueueManager.restoreSessionQueue(
            ab.files, ab.activeIndex, session.isAutoVJEnabled, session.isRepeatEnabled, session.isShuffleEnabled
        )
        val bg = resolveRestoredQueue(session.bgQueue, session.bgActiveIndex)
        BgQueueManager.restoreSessionQueue(
            bg.files, bg.activeIndex, session.isAutoBGEnabled, session.isBgRepeatEnabled, session.isBgShuffleEnabled
        )
        val trans = resolveRestoredQueue(session.transQueue, session.transActiveIndex) { resolveTransitionItem(it, isStockTransition) }
        TransitionQueueManager.restoreSessionQueue(
            trans.files, trans.activeIndex, session.isTransAutoAdvanceEnabled, session.isTransRepeatEnabled, session.isTransShuffleEnabled
        )
        val fx = resolveRestoredQueue(session.fxQueue, session.fxActiveIndex)
        FXQueueManager.restoreSaved(fx.files, fx.activeIndex, session.isFxRepeatEnabled, session.isFxShuffleEnabled)
        FXQueueManager.isAutoEnabled = session.isFxAutoEnabled
        val fxBg = resolveRestoredQueue(session.fxBgQueue, session.fxBgActiveIndex)
        FXBgQueueManager.restoreSaved(fxBg.files, fxBg.activeIndex, session.isFxBgRepeatEnabled, session.isFxBgShuffleEnabled)
        FXBgQueueManager.isAutoEnabled = session.isFxBgAutoEnabled
        return listOf(ab, bg, trans, fx, fxBg).flatMap { it.unresolvedPaths }
    }

    /**
     * Restores a Randomize trigger. Its value is a morph position, so a base left above 0 with no modulator running would
     * start a morph on the first frame and change the restored picture: it goes back to 0. Under a modulator the base is
     * part of the motion and is kept.
     */
    internal fun restoreRandomizeTrigger(param: llm.slop.liquidlsd.parameters.ModulatableParameter, dto: ParameterDto) {
        param.applyDto(dto)
        if (!param.hasActiveModulator()) {
            param.baseValue = 0f
            param.value = 0f
        }
    }

    /** A transition queue entry: a stock transition is its shader id, which has no file; anything else is a path. */
    internal fun serializeTransitionItem(file: File): String =
        if (!file.extension.equals("lsdtrans", ignoreCase = true) && !file.isFile) TransitionOps.stockIdFor(file)
        else serializeSessionPath(file)

    /** Reverses [serializeTransitionItem]. Sessions from before it wrote a stock id as a path in the working directory. */
    internal fun resolveTransitionItem(entry: String, isStockTransition: (String) -> Boolean): File? {
        resolveSessionPath(entry)?.takeIf { it.isFile }?.let { return it }
        val file = File(entry)
        if (file.extension.equals("lsdtrans", ignoreCase = true)) return null
        return TransitionOps.stockIdFor(file).takeIf(isStockTransition)?.let { File(it) }
    }

    internal fun serializeSessionPath(file: File): String {
        val rootPath = PresetManager.LIBRARY_ROOT.absolutePath
        return if (file.absolutePath.startsWith(rootPath + File.separator)) {
            "\${LIBRARY}" + file.absolutePath.substring(rootPath.length).replace('\\', '/')
        } else {
            file.absolutePath.replace('\\', '/')
        }
    }

    /** Every FX chain with the name [MixerDto.bypassedFxChains] stores it under. */
    private fun sessionFxChains(mixer: Mixer) = listOf(
        "Master" to mixer.masterFxChain, "Deck A" to mixer.deckA.fxChain, "Deck B" to mixer.deckB.fxChain,
        "Deck BG" to mixer.deckBG.fxChain, "Deck PV" to mixer.deckPV.fxChain
    )

    /**
     * Restores a session's FX chain. The chain's baseline is the file it came from as that file is now, so a chain the
     * session holds unchanged is clean on launch and one edited before quitting still shows unsaved. No file, no baseline.
     */
    private fun restoreFxChain(chain: llm.slop.liquidlsd.rendering.FxChain, dto: FXChainDto, sourcePath: String?) {
        val source = sourcePath?.let { resolveSessionPath(it) }
        chain.applyFxChain(dto, source, isBaseline = false)
        chain.baselineDto = source?.let { f ->
            runCatching { PresetManager.json.decodeFromString<FXChainDto>(f.readText()) }.getOrNull()
        }
    }

    internal fun resolveSessionPath(path: String): File? {
        if (path.startsWith("\${LIBRARY}")) {
            val relative = path.substring("\${LIBRARY}".length).removePrefix("/")
            val f = File(PresetManager.LIBRARY_ROOT, relative)
            return if (f.exists()) f else null
        }
        val relativeInLib = File(PresetManager.LIBRARY_ROOT, path)
        if (relativeInLib.exists()) return relativeInLib
        val f = File(path)
        return if (f.exists()) f else null
    }

    /**
     * The saved queue with the missing files taken out. A playing item that is gone hands over to the next one left; a queue
     * that had not started (-1) stays that way, so its first item is still the next to play.
     */
    internal fun resolveRestoredQueue(
        paths: List<String>,
        activeIndex: Int,
        resolve: (String) -> File? = { p -> resolveSessionPath(p)?.takeIf { it.exists() } }
    ): PresetManager.RestoredQueueState {
        val resolvedFiles = mutableListOf<File>()
        var resolvedActiveIndex = -1
        val unresolvedPaths = mutableListOf<String>()

        for ((idx, pathStr) in paths.withIndex()) {
            val f = resolve(pathStr)
            if (f != null) {
                resolvedFiles.add(f)
                if (idx == activeIndex) {
                    resolvedActiveIndex = resolvedFiles.size - 1
                } else if (activeIndex >= 0 && idx > activeIndex && resolvedActiveIndex == -1) {
                    resolvedActiveIndex = resolvedFiles.size - 1
                }
            } else {
                unresolvedPaths.add(pathStr)
            }
        }
        if (activeIndex >= 0 && resolvedActiveIndex == -1 && resolvedFiles.isNotEmpty()) {
            resolvedActiveIndex = 0
        }
        return PresetManager.RestoredQueueState(resolvedFiles, resolvedActiveIndex, unresolvedPaths)
    }

    fun startEmpty(mixer: Mixer) {
        mixer.deckA.applyDto(PresetManager.emptyDeckDto(mixer.deckA, mixer))
        mixer.deckB.applyDto(PresetManager.emptyDeckDto(mixer.deckB, mixer))
        mixer.deckBG.applyDto(PresetManager.emptyDeckDto(mixer.deckBG, mixer))
        mixer.deckPV.applyDto(PresetManager.emptyDeckDto(mixer.deckPV, mixer))
        
        mixer.crossfade.baseValue = -1f
        mixer.levelA.baseValue = 1f
        mixer.levelB.baseValue = 1f
        mixer.levelBG.baseValue = 0f
        mixer.levelPV.baseValue = 1f
        mixer.masterLevel.baseValue = 1f

        DeckSlot.values().forEach { PresetManager.clearActive(it) }
        PresetManager.activePresetMtimeA = null
        PresetManager.activePresetMtimeB = null
        PresetManager.activePresetMtimeBG = null
        PresetManager.activePresetMtimePV = null

        PlayQueueManager.restoreSessionQueue(emptyList(), -1, false, true, false)
        BgQueueManager.restoreSessionQueue(emptyList(), -1, false, true, false)
        TransitionQueueManager.restoreSessionQueue(emptyList(), -1, false, true, false)
        FXQueueManager.restoreSaved(emptyList(), -1, repeat = false, shuffle = false)
        FXBgQueueManager.restoreSaved(emptyList(), -1, repeat = false, shuffle = false)
        FXQueueManager.isAutoEnabled = false
        FXBgQueueManager.isAutoEnabled = false
        for (canonicalId in llm.slop.liquidlsd.macro.MacroEngine.CANONICAL_BANK_IDS) {
            llm.slop.liquidlsd.macro.MacroEngine.registerBank(canonicalId, llm.slop.liquidlsd.macro.MacroEngine.newBankFor(canonicalId))
        }
        PresetManager.sessionState = SessionState()
        ShowFiles.restoreLoaded(null, null)
        llm.slop.liquidlsd.midi.MidiMappingManager.invalidateBindings()
        llm.slop.liquidlsd.parameters.ParameterResolver.clearCache()
        // loadDefaultFxChains() also pre-populates every FX row's knobs (Super Knob + 3 Metaknobs)
        // via FxMacroSync, so a fresh install is ready to play. Must run after the canonical
        // MacroBank registration above -- registering later would silently discard those bindings.
        // Only for fresh/empty sessions: a restored session's tuned bindings are never touched here.
        mixer.loadDefaultFxChains()
        llm.slop.liquidlsd.macro.TransitionMacroSync.sync(mixer)
    }

    /**
     * First run (no saved session): a factory preset on every deck, so the app opens playing rather than blank. The FX
     * chains are already on (Mixer.loadDefaultFxChains). Light sources only, so a modest GPU keeps up; a preset the
     * user has deleted is skipped.
     */
    internal val FIRST_RUN_PRESETS = listOf(
        DeckSlot.A to "groove-mandala.lsd",
        DeckSlot.B to "tunnel-synthwave.lsd",
        DeckSlot.BG to "ambient-tides.lsd",
        DeckSlot.PV to "julia-groove.lsd",
    )

    private fun loadInitialPreset(@Suppress("UNUSED_PARAMETER") mixer: Mixer) {
        val root = llm.slop.liquidlsd.ui.FileSystemManager.getPresetsRoot()
        for ((slot, name) in FIRST_RUN_PRESETS) {
            val file = File(root, name)
            if (file.exists()) DeckOps.request(slot, DeckChange.Preset(file), LoadOrigin.QUEUE)
        }
    }

    /**
     * The session saves a deck with no preset under its label ("Deck A"), which is not a preset name to show or save over.
     * A real preset of that name, which has a file, is left alone.
     */
    internal fun restoredPresetName(name: String, slot: DeckSlot, hasFile: Boolean): String? =
        if (!hasFile && name == "Deck ${slot.name}") null else name

    /** The saved preset called [name] in [index], so Save after a restart writes it where it lives; null when there is none, or several. */
    internal fun presetFileNamed(name: String, index: Map<String, List<File>>): File? = index["$name.lsd"]?.singleOrNull()

    /** Every `.lsd` file under [root] by file name, read in one walk for all four decks. */
    internal fun presetFilesByName(root: File = File(PresetManager.LIBRARY_ROOT, "presets")): Map<String, List<File>> =
        if (!root.isDirectory) emptyMap()
        else root.walkTopDown().filter { it.isFile && it.name.endsWith(".lsd") }.groupBy { it.name }
}
