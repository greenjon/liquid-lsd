package llm.slop.liquidlsd.rendering

import llm.slop.liquidlsd.models.FXChainDto
import llm.slop.liquidlsd.models.FXSlotDto
import llm.slop.liquidlsd.models.TransitionPresetDto
import llm.slop.liquidlsd.models.applyDto
import llm.slop.liquidlsd.models.toDto
import llm.slop.liquidlsd.parameters.ModulatableParameter
import llm.slop.liquidlsd.parameters.MeterType

import llm.slop.liquidlsd.parameters.ParameterOwner
import llm.slop.liquidlsd.rendering.isf.ISFFilter
import llm.slop.liquidlsd.rendering.isf.ISFFilterRegistry

/**
 * Manages the blending of two Decks (Deck A and Deck B) into a master output FBO.
 * Provides controls for crossfade, master alpha, and blending mode.
 */
class Mixer(
    val deckA: Deck,
    val deckB: Deck,
    val deckBG: Deck,
    val deckPV: Deck,
    var width: Int = 1920,
    var height: Int = 1080
) : ParameterOwner, llm.slop.liquidlsd.control.CrossfadeControl {

    // The master FBO where the final output result is rendered
    var masterFBO = FBO(width, height)

    // FBO for intermediate transition rendering pass when an ISF transition is active
    var blendFBO = FBO(width, height)

    // Intermediate FBO for pre-FX composite output (Deck A + Deck B composited over Deck BG)
    var masterCompositeFBO = FBO(width, height)

    // Master FX: one post-crossfader chain of 3 serial slots, same model as each deck's fxChain
    val masterFxChain = FxChain("Master FX")

    val masterFxSlots: Array<ISFFilter?>
        get() = masterFxChain.slots

    /** Every FX chain the mixer owns: Master, then Deck A, B, BG and PV. */
    val fxChains: List<FxChain>
        get() = listOf(masterFxChain, deckA.fxChain, deckB.fxChain, deckBG.fxChain, deckPV.fxChain)

    // Ping-pong pair for the Master FX chain's slots, plus its dry/wet-blended output:
    var masterFxPingFBO = FBO(width, height)
    var masterFxPongFBO = FBO(width, height)
    var masterFxOutFBO = FBO(width, height)

    // Active ISF transition filter for crossfading
    var transitionFilter: ISFFilter? = null
    private var lastMode: Int = 4


    /**
     * Sets the active ISF transition filter.
     * Passing null or an empty string resets to the default linear crossfade transition.
     */
    fun setTransition(id: String?) {
        transitionFilter?.dispose()
        val transId = if (!id.isNullOrBlank()) id else "linear_crossfade"
        val filter = llm.slop.liquidlsd.rendering.isf.ISFTransitionRegistry.createTransition(transId)
        transitionFilter = filter
        llm.slop.liquidlsd.macro.TransitionMacroSync.sync(this)
    }

    /**
     * Applies a transition preset DTO to the active transition filter.
     */
    fun applyTransitionPreset(dto: TransitionPresetDto) {
        setTransition(dto.slot.filterId)
        transitionFilter?.let { trans ->
            trans.enabled = dto.slot.enabled
            trans.dryWet.applyDto(dto.slot.dryWet)
            for ((key, paramDto) in dto.slot.parameters) {
                trans.parameters[key]?.applyDto(paramDto)
            }
        }
        // setTransition synced before the preset's parameter values landed; refresh the knob positions.
        llm.slop.liquidlsd.macro.TransitionMacroSync.sync(this)
    }

    fun resize(newWidth: Int, newHeight: Int) {
        if (width == newWidth && height == newHeight) return
        width = newWidth
        height = newHeight
        masterFBO.dispose()
        masterFBO = FBO(width, height)
        masterFBO.clear(0f, 0f, 0f, 0f)

        blendFBO.dispose()
        blendFBO = FBO(width, height)
        blendFBO.clear(0f, 0f, 0f, 0f)

        masterCompositeFBO.dispose()
        masterCompositeFBO = FBO(width, height)
        masterCompositeFBO.clear(0f, 0f, 0f, 0f)

        masterFxPingFBO.dispose()
        masterFxPongFBO.dispose()
        masterFxOutFBO.dispose()

        masterFxPingFBO = FBO(width, height)
        masterFxPongFBO = FBO(width, height)
        masterFxOutFBO = FBO(width, height)

        masterFxPingFBO.clear(0f, 0f, 0f, 0f)
        masterFxPongFBO.clear(0f, 0f, 0f, 0f)
        masterFxOutFBO.clear(0f, 0f, 0f, 0f)

        deckA.resize(newWidth, newHeight)
        deckB.resize(newWidth, newHeight)
        deckBG.resize(newWidth, newHeight)
        deckPV.resize(newWidth, newHeight)
    }

    fun toMasterFxSlotDto(slotIndex: Int): FXSlotDto? = masterFxChain.toFxSlotDto(slotIndex)

    fun applyMasterFxSlot(slotIndex: Int, dto: FXSlotDto) = masterFxChain.applyFxSlot(slotIndex, dto)

    fun clearMasterFxSlot(slotIndex: Int) = masterFxChain.clearFxSlot(slotIndex)

    fun applyMasterFxChain(dto: FXChainDto) = masterFxChain.applyFxChain(dto)

    fun toMasterFxChainDto(name: String, tags: List<String> = emptyList()): FXChainDto =
        masterFxChain.toFxChainDto(name, tags)

    // Blend parameters
    val crossfade = ModulatableParameter(-1.0f, minClamp = -1.0f, maxClamp = 1.0f, meterType = MeterType.BIPOLAR) // -1.0 = Deck A, 1.0 = Deck B
    val xfadeSpeed = ModulatableParameter(5.0f, minClamp = 0.1f, maxClamp = 30.0f)
 
    init {
        setTransition("linear_crossfade")
        loadDefaultFxChains()
    }

    private val chainJson = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    /**
     * Loads the starter FX chains: "warmth" on Master FX, and a distinct bundled
     * chain on each deck. Reads from the user's library first, falling back to the bundled copy.
     */
    fun loadDefaultFxChains() {
        // Loaded as their own baseline (and from their library file when there is one), so a fresh chain is clean.
        fun loadChain(fileName: String, chain: FxChain) {
            val file = java.io.File(llm.slop.liquidlsd.ui.FileSystemManager.getFxChainsRoot(), fileName)
            if (file.exists()) {
                try {
                    chain.applyFxChain(chainJson.decodeFromString<FXChainDto>(file.readText()), file, isBaseline = true)
                } catch (e: Exception) {
                }
                return
            }
            val stream = Mixer::class.java.classLoader.getResourceAsStream("default_fx_chains/$fileName") ?: return
            try {
                val text = stream.bufferedReader().use { it.readText() }
                chain.applyFxChain(chainJson.decodeFromString<FXChainDto>(text), isBaseline = true)
            } catch (e: Exception) {
            }
        }

        loadChain("warmth.lsdfxchain", masterFxChain)
        loadChain("mercury.lsdfxchain", deckA.fxChain)
        loadChain("chrome.lsdfxchain", deckB.fxChain)
        loadChain("hyperspace.lsdfxchain", deckBG.fxChain)
        loadChain("prism.lsdfxchain", deckPV.fxChain)

        llm.slop.liquidlsd.macro.FxMacroSync.syncAll(this)
    }

    // Channel level multiplier faders (0.0 to 1.0) -- modulatable so they're macro/CV-bindable
    // from the Performance panel, e.g. as the FX page's per-deck alpha row.
    val levelA = ModulatableParameter(1.0f, minClamp = 0.0f, maxClamp = 1.0f)
    val levelB = ModulatableParameter(1.0f, minClamp = 0.0f, maxClamp = 1.0f)
    val levelBG = ModulatableParameter(1.0f, minClamp = 0.0f, maxClamp = 1.0f)
    val levelPV = ModulatableParameter(1.0f, minClamp = 0.0f, maxClamp = 1.0f)
    val masterLevel = ModulatableParameter(1.0f, minClamp = 0.0f, maxClamp = 1.0f)

    /** The level faders (deck alphas, preview dimmer, master) by parameter path. */
    private fun levelFor(path: String): ModulatableParameter? = when (path) {
        "Mixer/levelA" -> levelA
        "Mixer/levelB" -> levelB
        "Mixer/levelBG" -> levelBG
        "Mixer/levelPV" -> levelPV
        "Mixer/masterLevel" -> masterLevel
        else -> null
    }

    /**
     * A person moved a level fader in the UI (slider, wheel, reset). Like [onCrossfadeManualTakeover]: the manual
     * value wins over non-MIDI modulation, and MIDI/OSC soft-takeover mappings on the fader must pick it up
     * again rather than jump. A macro knob bound to the fader follows via [MacroEngine]'s level mirror.
     */
    fun setLevelByUser(path: String, value: Float) {
        val param = levelFor(path) ?: return
        param.setBaseByHand(value)
        if (param.modulators.any { !it.sourceId.startsWith("midi_cc_") && !it.bypassed }) {
            val updated = param.modulators.map { if (!it.sourceId.startsWith("midi_cc_")) it.copy(bypassed = true) else it }
            param.modulators.clear()
            param.modulators.addAll(updated)
        }
        llm.slop.liquidlsd.midi.MidiMappingManager.rearmTakeover(path)
        llm.slop.liquidlsd.osc.OscMappingManager.rearmTakeoverForPath(path)
    }

    @Volatile override var targetCrossfade = -1.0f
    override var isAutoFading = false
    override val crossfadeBase: Float get() = crossfade.baseValue
    /**
     * The one by-hand write of the crossfader (slider, snaps, TRANS knob 1, touch console): Rand lets go of it.
     * Auto-fade, Auto-VJ, restores and the morph write [crossfade] directly.
     */
    override fun setCrossfade(value: Float) = crossfade.setByHand(value)

    /**
     * Mutes all non-MIDI modulators on the crossfader (e.g. when Auto-VJ or auto-fading starts).
     */
    override fun muteCrossfadeNonMidiCv() {
        val hasActiveNonMidiMods = crossfade.modulators.any { !it.sourceId.startsWith("midi_cc_") && !it.bypassed }
        if (hasActiveNonMidiMods) {
            val updated = crossfade.modulators.map { mod ->
                if (!mod.sourceId.startsWith("midi_cc_")) mod.copy(bypassed = true) else mod
            }
            crossfade.modulators.clear()
            crossfade.modulators.addAll(updated)
        }
    }

    /**
     * Called when the user manually interacts with the crossfader (via mouse or MIDI).
     * Disarms Auto-VJ, halts active auto-fade transitions, and mutes all non-MIDI CV modulators on crossfade.
     */
    override fun onCrossfadeManualTakeover() {
        llm.slop.liquidlsd.presets.PlayQueueManager.isAutoVJEnabled = false
        isAutoFading = false
        muteCrossfadeNonMidiCv()
    }

    /**
     * Called when any CV modulator on the crossfader is unmuted or activated.
     * Snaps crossfade.baseValue to 0.0f (unbiased center) so modulation oscillates symmetrically between decks.
     */
    fun onCrossfadeCvUnmuted() {
        crossfade.baseValue = 0.0f
        if (!crossfade.randomizeBase) {
            crossfade.baseMin = 0.0f
            crossfade.baseMax = 0.0f
        }
        targetCrossfade = 0.0f
    }

    val queuePrev = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f).apply {
        modulatorFilter = { mod ->
            llm.slop.liquidlsd.presets.PlayQueueManager.isAutoVJEnabled || mod.sourceId.startsWith("midi_cc_")
        }
    }
    val queueNext = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f).apply {
        modulatorFilter = { mod ->
            llm.slop.liquidlsd.presets.PlayQueueManager.isAutoVJEnabled || mod.sourceId.startsWith("midi_cc_")
        }
    }

    val bgQueuePrev = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f).apply {
        modulatorFilter = { mod ->
            llm.slop.liquidlsd.presets.BgQueueManager.isAutoBGEnabled || mod.sourceId.startsWith("midi_cc_")
        }
    }
    val bgQueueNext = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f).apply {
        modulatorFilter = { mod ->
            llm.slop.liquidlsd.presets.BgQueueManager.isAutoBGEnabled || mod.sourceId.startsWith("midi_cc_")
        }
    }

    val transQueuePrev = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f).apply {
        modulatorFilter = { mod ->
            llm.slop.liquidlsd.presets.TransitionQueueManager.isAutoAdvanceEnabled || mod.sourceId.startsWith("midi_cc_")
        }
    }
    val transQueueNext = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f).apply {
        modulatorFilter = { mod ->
            llm.slop.liquidlsd.presets.TransitionQueueManager.isAutoAdvanceEnabled || mod.sourceId.startsWith("midi_cc_")
        }
    }

    val fxQueuePrev = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f).apply {
        modulatorFilter = { mod ->
            llm.slop.liquidlsd.presets.FXQueueManager.isAutoEnabled || mod.sourceId.startsWith("midi_cc_")
        }
    }
    val fxQueueNext = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f).apply {
        modulatorFilter = { mod ->
            llm.slop.liquidlsd.presets.FXQueueManager.isAutoEnabled || mod.sourceId.startsWith("midi_cc_")
        }
    }

    val fxBgQueuePrev = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f).apply {
        modulatorFilter = { mod ->
            llm.slop.liquidlsd.presets.FXBgQueueManager.isAutoEnabled || mod.sourceId.startsWith("midi_cc_")
        }
    }
    val fxBgQueueNext = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f).apply {
        modulatorFilter = { mod ->
            llm.slop.liquidlsd.presets.FXBgQueueManager.isAutoEnabled || mod.sourceId.startsWith("midi_cc_")
        }
    }

    /** Step to the previous / next Set and Style ([llm.slop.liquidlsd.presets.ShowFiles]); a MIDI CC or OSC drives them besides a click. */
    val setPrev = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f, isRandomizeDisabled = true).apply {
        modulatorFilter = { mod -> mod.sourceId.startsWith("midi_cc_") }
    }
    val setNext = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f, isRandomizeDisabled = true).apply {
        modulatorFilter = { mod -> mod.sourceId.startsWith("midi_cc_") }
    }
    val stylePrev = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f, isRandomizeDisabled = true).apply {
        modulatorFilter = { mod -> mod.sourceId.startsWith("midi_cc_") }
    }
    val styleNext = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f, isRandomizeDisabled = true).apply {
        modulatorFilter = { mod -> mod.sourceId.startsWith("midi_cc_") }
    }

    val tapTempo = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f, isRandomizeDisabled = true).apply {
        modulatorFilter = { mod -> mod.sourceId.startsWith("midi_cc_") }
    }

    val randDeckA = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f, isRandomizeDisabled = true)
    val randDeckB = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f, isRandomizeDisabled = true)
    val randDeckBG = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f, isRandomizeDisabled = true)
    val randDeckPV = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f, isRandomizeDisabled = true)
    val randAll = ModulatableParameter(0.0f, minClamp = 0f, maxClamp = 1f, isRandomizeDisabled = true)

    companion object {
        /** Parameter-path prefix for [masterFxChain], the Master counterpart of "Deck A/FX". */
        const val MASTER_FX_PREFIX = "Master/FX"
        const val FORBIDDEN_RANDOMIZE_TOOLTIP = "It is forbidden to randomize the randomizer. Chaos would ensue."
        val RANDOMIZER_PARAM_KEYS = setOf(
            "Mixer/randDeckA",
            "Mixer/randDeckB",
            "Mixer/randDeckBG",
            "Mixer/randDeckPV",
            "Mixer/randAll"
        )

        fun isRandomizerParameter(paramKey: String): Boolean = paramKey in RANDOMIZER_PARAM_KEYS

        /**
         * A trigger parameter's level for the rising-edge polls below. MIDI and OSC set [ModulatableParameter.baseValue]
         * between two [update] calls (MIDI before this frame's, OSC after the polls, so it is seen a frame later), and
         * the poll then clears the base; reading only `value` (last evaluated) lost every press that arrived that way.
         */
        internal fun triggerLevel(p: ModulatableParameter) = maxOf(p.value, p.baseValue)
    }

    private var prevQueuePrevVal = 0.0f
    private var prevQueueNextVal = 0.0f
    private var prevBgQueuePrevVal = 0.0f
    private var prevBgQueueNextVal = 0.0f
    private var prevTransQueuePrevVal = 0.0f
    private var prevFxQueuePrevVal = 0.0f
    private var prevFxQueueNextVal = 0.0f
    private var prevFxBgQueuePrevVal = 0.0f
    private var prevFxBgQueueNextVal = 0.0f
    private var prevTransQueueNextVal = 0.0f
    private var prevTapTempoVal = 0.0f
    private var prevSetPrevVal = 0.0f
    private var prevSetNextVal = 0.0f
    private var prevStylePrevVal = 0.0f
    private var prevStyleNextVal = 0.0f
    private var lastUpdateTimeNs: Long = System.nanoTime()

    /** Adds [deck]'s parameters and recounts its held ones, which only Rand All morphs while the deck's Rand is off. */
    private fun addDeckParameters(list: MutableList<ModulatableParameter>, deck: Deck) {
        val params = deck.getAllRandomizableParameters()
        deck.morphController.countHolds(params)
        list.addAll(params)
    }

    fun getAllMixerRandomizableParameters(): List<ModulatableParameter> {
        val list = mutableListOf<ModulatableParameter>()
        addDeckParameters(list, deckA)
        addDeckParameters(list, deckB)
        addDeckParameters(list, deckBG)
        addDeckParameters(list, deckPV)
        if (masterFxChain.enabled) {
            list.add(masterFxChain.dryWet)
            list.addAll(masterFxChain.slotRandomizableParameters())
        }
        list.add(crossfade)
        list.add(masterLevel)
        return list
    }

    val morphControllerAll = DeckMorphController(paramsProvider = ::getAllMixerRandomizableParameters)

    override fun getParameterPaths(prefix: String): List<Pair<String, ModulatableParameter>> {
        val list = mutableListOf<Pair<String, ModulatableParameter>>()
        
        list.add("$prefix/crossfade" to crossfade)
        list.add("$prefix/levelA" to levelA)
        list.add("$prefix/levelB" to levelB)
        list.add("$prefix/levelBG" to levelBG)
        list.add("$prefix/levelPV" to levelPV)
        list.add("$prefix/masterLevel" to masterLevel)
        list.add("$prefix/xfadeSpeed" to xfadeSpeed)
        list.add("$prefix/queuePrev" to queuePrev)
        list.add("$prefix/queueNext" to queueNext)
        list.add("$prefix/bgQueuePrev" to bgQueuePrev)
        list.add("$prefix/bgQueueNext" to bgQueueNext)
        list.add("$prefix/transQueuePrev" to transQueuePrev)
        list.add("$prefix/transQueueNext" to transQueueNext)
        list.add("$prefix/fxQueuePrev" to fxQueuePrev)
        list.add("$prefix/fxQueueNext" to fxQueueNext)
        list.add("$prefix/fxBgQueuePrev" to fxBgQueuePrev)
        list.add("$prefix/fxBgQueueNext" to fxBgQueueNext)
        list.add("$prefix/tapTempo" to tapTempo)
        list.add("$prefix/setPrev" to setPrev)
        list.add("$prefix/setNext" to setNext)
        list.add("$prefix/stylePrev" to stylePrev)
        list.add("$prefix/styleNext" to styleNext)
        list.add("$prefix/randDeckA" to randDeckA)
        list.add("$prefix/randDeckB" to randDeckB)
        list.add("$prefix/randDeckBG" to randDeckBG)
        list.add("$prefix/randDeckPV" to randDeckPV)
        list.add("$prefix/randAll" to randAll)

        transitionFilter?.let { filter ->
            list.addAll(filter.getParameterPaths("$prefix/Transition"))
        }

        // Master FX paths use the literal "Master/FX" prefix, mirroring each deck's "Deck X/FX" --
        // not $prefix, unlike everything else here, which is genuinely Mixer-owned.
        list.addAll(masterFxChain.getParameterPaths(MASTER_FX_PREFIX))

        list.addAll(deckA.getParameterPaths("Deck A"))
        list.addAll(deckB.getParameterPaths("Deck B"))
        list.addAll(deckBG.getParameterPaths("Deck BG"))
        list.addAll(deckPV.getParameterPaths("Deck PV"))

        return list
    }

    fun randomizeDeckA() {
        deckA.randomizeModulators()
    }

    fun randomizeDeckB() {
        deckB.randomizeModulators()
    }

    fun randomizeDeckBG() {
        deckBG.randomizeModulators()
    }

    fun randomizeDeckPV() {
        deckPV.randomizeModulators()
    }

    fun randomizeAll() {
        deckA.randomizeModulators()
        deckB.randomizeModulators()
        deckBG.randomizeModulators()
        deckPV.randomizeModulators()
        listOf(crossfade, masterLevel).forEach { param ->
            val randomized = param.modulators.map { it.randomizeActiveValues(seqBipolar = param.minClamp < 0f) }
            param.modulators.clear()
            param.modulators.addAll(randomized)
            param.randomizeBaseValue()
        }
        morphControllerAll.forceRandomize()
        randomizeTransition()
    }

    /**
     * The transition die (and part of Rand All): rolls each transition input that ships a random range inside that range,
     * moving the TRANS knob that drives it. A jump, not a morph: a transition only shows while it fades. Everything else
     * (and `progress`) keeps its value, so a roll can't break the at-rest limits a fade relies on.
     */
    fun randomizeTransition(random: kotlin.random.Random = llm.slop.liquidlsd.utils.DeterministicRandom.rng) {
        transitionFilter?.randomizeTransitionInputs(random)
    }

    /**
     * Evaluates mixer parameters and background queue transitions.
     */
    fun update() {
        val deltaTime = if (llm.slop.liquidlsd.utils.TimeSource.isSimulated) {
            llm.slop.liquidlsd.utils.TimeSource.getDeltaTimeSec().toFloat()
        } else {
            val now = llm.slop.liquidlsd.utils.TimeSource.getTimeNanos()
            val dt = (now - lastUpdateTimeNs) / 1_000_000_000f
            lastUpdateTimeNs = now
            dt
        }

        if (isAutoFading) {
            val current = crossfade.baseValue
            if (kotlin.math.abs(current - targetCrossfade) < 0.001f) {
                crossfade.baseValue = targetCrossfade
                isAutoFading = false
            } else {
                val durationSec = xfadeSpeed.value.coerceAtLeast(0.1f)
                val step = 2.0f * deltaTime / durationSec
                if (current < targetCrossfade) {
                    crossfade.baseValue = (current + step).coerceAtMost(targetCrossfade)
                } else {
                    crossfade.baseValue = (current - step).coerceAtLeast(targetCrossfade)
                }
            }
        }

        // Update BG Queue transitions
        llm.slop.liquidlsd.presets.BgQueueManager.update(this, deltaTime)
        llm.slop.liquidlsd.presets.FXQueueManager.tickAuto(deltaTime, isQueueModulated(fxQueueNext, fxQueuePrev))
        llm.slop.liquidlsd.presets.FXBgQueueManager.tickAuto(deltaTime, isQueueModulated(fxBgQueueNext, fxBgQueuePrev))

        crossfade.evaluate()
        levelA.evaluate()
        levelB.evaluate()
        levelBG.evaluate()
        levelPV.evaluate()
        masterLevel.evaluate()
        xfadeSpeed.evaluate()
        queuePrev.evaluate()
        queueNext.evaluate()
        bgQueuePrev.evaluate()
        bgQueueNext.evaluate()
        transQueuePrev.evaluate()
        transQueueNext.evaluate()
        fxQueuePrev.evaluate()
        fxQueueNext.evaluate()
        fxBgQueuePrev.evaluate()
        fxBgQueueNext.evaluate()
        tapTempo.evaluate()
        setPrev.evaluate()
        setNext.evaluate()
        stylePrev.evaluate()
        styleNext.evaluate()
        randDeckA.evaluate()
        randDeckB.evaluate()
        randDeckBG.evaluate()
        randDeckPV.evaluate()
        randAll.evaluate()

        transitionFilter?.update()
        masterFxChain.update()

        // Continuous random morphing evaluation — zero-allocation check
        val isModA = randDeckA.hasActiveModulator() || randDeckA.value > 0.0001f
        if (isModA) {
            deckA.morphController.update(randDeckA.value)
        } else deckA.morphController.stop()
        val isModB = randDeckB.hasActiveModulator() || randDeckB.value > 0.0001f
        if (isModB) {
            deckB.morphController.update(randDeckB.value)
        } else deckB.morphController.stop()
        val isModBG = randDeckBG.hasActiveModulator() || randDeckBG.value > 0.0001f
        if (isModBG) {
            deckBG.morphController.update(randDeckBG.value)
        } else deckBG.morphController.stop()
        val isModPV = randDeckPV.hasActiveModulator() || randDeckPV.value > 0.0001f
        if (isModPV) {
            deckPV.morphController.update(randDeckPV.value)
        } else deckPV.morphController.stop()
        val isModAll = randAll.hasActiveModulator() || randAll.value > 0.0001f
        if (isModAll) {
            morphControllerAll.update(randAll.value)
        } else morphControllerAll.stop()
    }

    /**
     * Evaluates if either A/B queue parameter crossed the 0.5 threshold since the last frame.
     * Returns +1 if queueNext was triggered, -1 if queuePrev was triggered, or 0.
     * [cvDrives] is Auto-VJ: off, modulation on the parameters is ignored and only presses step the queue.
     */
    fun pollQueueAdvance(cvDrives: Boolean = true): Int {
        val nextVal = triggerLevel(queueNext)
        val prevVal = triggerLevel(queuePrev)

        // With [cvDrives] off (Auto off) only a press counts: MIDI, OSC or the UI writing the base, not modulation.
        var delta = 0
        if (prevQueueNextVal < 0.5f && nextVal >= 0.5f && (cvDrives || queueNext.baseValue >= 0.5f)) {
            delta += 1
        }
        if (prevQueuePrevVal < 0.5f && prevVal >= 0.5f && (cvDrives || queuePrev.baseValue >= 0.5f)) {
            delta -= 1
        }

        prevQueueNextVal = nextVal
        prevQueuePrevVal = prevVal

        if (queueNext.baseValue != 0f) queueNext.baseValue = 0f
        if (queuePrev.baseValue != 0f) queuePrev.baseValue = 0f

        return delta
    }

    /**
     * Evaluates if either BG queue parameter crossed the 0.5 threshold since the last frame.
     * Returns +1 if bgQueueNext was triggered, -1 if bgQueuePrev was triggered, or 0.
     * [cvDrives] is Auto BG: off, modulation on the parameters is ignored and only presses step the queue.
     */
    fun pollBgQueueAdvance(cvDrives: Boolean = true): Int {
        val nextVal = triggerLevel(bgQueueNext)
        val prevVal = triggerLevel(bgQueuePrev)

        // With [cvDrives] off (Auto off) only a press counts: MIDI, OSC or the UI writing the base, not modulation.
        var delta = 0
        if (prevBgQueueNextVal < 0.5f && nextVal >= 0.5f && (cvDrives || bgQueueNext.baseValue >= 0.5f)) {
            delta += 1
        }
        if (prevBgQueuePrevVal < 0.5f && prevVal >= 0.5f && (cvDrives || bgQueuePrev.baseValue >= 0.5f)) {
            delta -= 1
        }

        prevBgQueueNextVal = nextVal
        prevBgQueuePrevVal = prevVal

        if (bgQueueNext.baseValue != 0f) bgQueueNext.baseValue = 0f
        if (bgQueuePrev.baseValue != 0f) bgQueuePrev.baseValue = 0f

        return delta
    }

    /**
     * Evaluates if either Transition queue parameter crossed the 0.5 threshold since the last frame.
     * Returns +1 if transQueueNext was triggered, -1 if transQueuePrev was triggered, or 0.
     */
    fun pollTransQueueAdvance(): Int {
        val nextVal = triggerLevel(transQueueNext)
        val prevVal = triggerLevel(transQueuePrev)

        var delta = 0
        if (prevTransQueueNextVal < 0.5f && nextVal >= 0.5f) {
            delta += 1
        }
        if (prevTransQueuePrevVal < 0.5f && prevVal >= 0.5f) {
            delta -= 1
        }

        prevTransQueueNextVal = nextVal
        prevTransQueuePrevVal = prevVal

        if (transQueueNext.baseValue != 0f) transQueueNext.baseValue = 0f
        if (transQueuePrev.baseValue != 0f) transQueuePrev.baseValue = 0f

        return delta
    }

    /** Whether modulation sets a queue's pace: an active modulator on one of its triggers. A learned MIDI control is a press, not a pace. */
    fun isQueueModulated(next: ModulatableParameter, prev: ModulatableParameter): Boolean = hasPace(next) || hasPace(prev)

    private fun hasPace(p: ModulatableParameter): Boolean {
        for (i in p.modulators.indices) {
            val m = p.modulators[i]
            if (!m.bypassed && !m.sourceId.startsWith("midi_cc_")) return true
        }
        return false
    }

    /** Rising-edge poll of the A/B FX queue pair: +1 next, -1 prev, 0 none. [cvDrives] is its Auto: off, only presses step it. */
    fun pollFxQueueAdvance(cvDrives: Boolean = true): Int {
        val nextVal = triggerLevel(fxQueueNext)
        val prevVal = triggerLevel(fxQueuePrev)
        var delta = 0
        if (prevFxQueueNextVal < 0.5f && nextVal >= 0.5f && (cvDrives || fxQueueNext.baseValue >= 0.5f)) delta += 1
        if (prevFxQueuePrevVal < 0.5f && prevVal >= 0.5f && (cvDrives || fxQueuePrev.baseValue >= 0.5f)) delta -= 1
        prevFxQueueNextVal = nextVal
        prevFxQueuePrevVal = prevVal
        if (fxQueueNext.baseValue != 0f) fxQueueNext.baseValue = 0f
        if (fxQueuePrev.baseValue != 0f) fxQueuePrev.baseValue = 0f
        return delta
    }

    /** Rising-edge poll of the BG FX queue pair: +1 next, -1 prev, 0 none. [cvDrives] is its Auto: off, only presses step it. */
    fun pollFxBgQueueAdvance(cvDrives: Boolean = true): Int {
        val nextVal = triggerLevel(fxBgQueueNext)
        val prevVal = triggerLevel(fxBgQueuePrev)
        var delta = 0
        if (prevFxBgQueueNextVal < 0.5f && nextVal >= 0.5f && (cvDrives || fxBgQueueNext.baseValue >= 0.5f)) delta += 1
        if (prevFxBgQueuePrevVal < 0.5f && prevVal >= 0.5f && (cvDrives || fxBgQueuePrev.baseValue >= 0.5f)) delta -= 1
        prevFxBgQueueNextVal = nextVal
        prevFxBgQueuePrevVal = prevVal
        if (fxBgQueueNext.baseValue != 0f) fxBgQueueNext.baseValue = 0f
        if (fxBgQueuePrev.baseValue != 0f) fxBgQueuePrev.baseValue = 0f
        return delta
    }

    /** Rising-edge poll of the Set pair: +1 next, -1 prev, 0 none. */
    fun pollSetStep(): Int {
        val nextVal = triggerLevel(setNext)
        val prevVal = triggerLevel(setPrev)
        var delta = 0
        if (prevSetNextVal < 0.5f && nextVal >= 0.5f) delta += 1
        if (prevSetPrevVal < 0.5f && prevVal >= 0.5f) delta -= 1
        prevSetNextVal = nextVal
        prevSetPrevVal = prevVal
        if (setNext.baseValue != 0f) setNext.baseValue = 0f
        if (setPrev.baseValue != 0f) setPrev.baseValue = 0f
        return delta
    }

    /** Rising-edge poll of the Style pair: +1 next, -1 prev, 0 none. */
    fun pollStyleStep(): Int {
        val nextVal = triggerLevel(styleNext)
        val prevVal = triggerLevel(stylePrev)
        var delta = 0
        if (prevStyleNextVal < 0.5f && nextVal >= 0.5f) delta += 1
        if (prevStylePrevVal < 0.5f && prevVal >= 0.5f) delta -= 1
        prevStyleNextVal = nextVal
        prevStylePrevVal = prevVal
        if (styleNext.baseValue != 0f) styleNext.baseValue = 0f
        if (stylePrev.baseValue != 0f) stylePrev.baseValue = 0f
        return delta
    }

    /**
     * Evaluates if the tapTempo parameter crossed the 0.5 threshold on a rising edge since last frame.
     * Returns true if triggered.
     */
    fun pollTapTempo(): Boolean {
        val nextVal = triggerLevel(tapTempo)
        val triggered = prevTapTempoVal < 0.5f && nextVal >= 0.5f
        prevTapTempoVal = nextVal
        if (tapTempo.baseValue != 0f) tapTempo.baseValue = 0f
        return triggered
    }

    /**
     * Synchronizes current queue trigger parameter values into edge-detection trackers.
     * Prevents false 0->1 trigger edge detection on startup / session load.
     */
    fun syncQueueTriggerPrevValues() {
        queueNext.evaluate()
        queuePrev.evaluate()
        bgQueueNext.evaluate()
        bgQueuePrev.evaluate()
        transQueueNext.evaluate()
        transQueuePrev.evaluate()
        fxQueueNext.evaluate()
        fxQueuePrev.evaluate()
        fxBgQueueNext.evaluate()
        fxBgQueuePrev.evaluate()
        tapTempo.evaluate()
        setPrev.evaluate()
        setNext.evaluate()
        stylePrev.evaluate()
        styleNext.evaluate()
        prevQueueNextVal = queueNext.value
        prevQueuePrevVal = queuePrev.value
        prevBgQueueNextVal = bgQueueNext.value
        prevBgQueuePrevVal = bgQueuePrev.value
        prevTransQueueNextVal = transQueueNext.value
        prevTransQueuePrevVal = transQueuePrev.value
        prevFxQueueNextVal = fxQueueNext.value
        prevFxQueuePrevVal = fxQueuePrev.value
        prevFxBgQueueNextVal = fxBgQueueNext.value
        prevFxBgQueuePrevVal = fxBgQueuePrev.value
        prevTapTempoVal = tapTempo.value
        prevSetPrevVal = setPrev.value
        prevSetNextVal = setNext.value
        prevStylePrevVal = stylePrev.value
        prevStyleNextVal = styleNext.value
    }

    /**
     * Disposes the master FBO, master composite FBO, FX slots, and transition filter resources.
     */
    fun dispose() {
        masterFBO.dispose()
        blendFBO.dispose()
        masterCompositeFBO.dispose()
        masterFxPingFBO.dispose()
        masterFxPongFBO.dispose()
        masterFxOutFBO.dispose()
        masterFxChain.dispose()
        transitionFilter?.dispose()
    }
}
