package llm.slop.liquidlsd.models

import kotlinx.serialization.Serializable
import llm.slop.liquidlsd.parameters.*
import llm.slop.liquidlsd.rendering.*

@Serializable
data class ModulatorDto(
    val sourceId: String,
    val operator: String, // "ADD" or "MUL"
    val depth: Float,
    val bypassed: Boolean = false,
    val waveform: String = "SINE",
    val subdivision: Float = 1.0f,
    val phaseOffset: Float = 0.0f,
    val slope: Float = 0.5f,
    val lfoSpeedMode: String = "FAST",
    val genUnit: String = "TIME",
    val modGenUnit: String = "TIME",
    
    // Randomization bounds
    val depthMin: Float = depth,
    val depthMax: Float = depth,
    val subdivisionMin: Float = subdivision,
    val subdivisionMax: Float = subdivision,
    val phaseOffsetMin: Float = phaseOffset,
    val phaseOffsetMax: Float = phaseOffset,
    val slopeMin: Float = slope,
    val slopeMax: Float = slope,
    val randomizeDepth: Boolean = false,
    val randomizeSubdivision: Boolean = false,
    val randomizePhaseOffset: Boolean = false,
    val randomizeSlope: Boolean = false,

    // Advanced LFO fields
    val morph: Float = 0.0f,
    val morphMin: Float = 0.0f,
    val morphMax: Float = 0.0f,
    val randomizeMorph: Boolean = false,
    val hold: Float = 0.0f,
    val holdMin: Float = 0.0f,
    val holdMax: Float = 0.0f,
    val randomizeHold: Boolean = false,

    // DC Offset fields
    val dcOffset: Float = 0.0f,
    val dcOffsetMin: Float = 0.0f,
    val dcOffsetMax: Float = 0.0f,
    val randomizeDcOffset: Boolean = false,

    // Audio envelope follower fields
    val followerMode: String = "RAW",
    val attackMs: Float = 0.0f,
    val decayMs: Float = 0.0f,
    val attackMsMin: Float = 0.0f,
    val attackMsMax: Float = 0.0f,
    val decayMsMin: Float = 0.0f,
    val decayMsMax: Float = 0.0f,
    val randomizeAttackMs: Boolean = false,
    val randomizeDecayMs: Boolean = false,
    val invert: Boolean = false,

    // Step Sequencer fields
    val seqSteps: List<Float> = emptyList(),
    val seqStepCount: Int = 16,
    val seqHold: Float = 1.0f,
    val seqHoldMin: Float = 1.0f,
    val seqHoldMax: Float = 1.0f,
    val randomizeSeqHold: Boolean = false,
    val seqCurveSmooth: Boolean = false,
    val randomizeSeqSteps: Boolean = false,

    /** Range roll space ("ENDS" / "BASE_AMOUNT"); null in files saved before it existed (see [toDomain]). */
    val rollSpace: String? = null,
    val lfoMinRollMin: Float = 0f,
    val lfoMinRollMax: Float = 0f,
    val lfoMaxRollMin: Float = 0f,
    val lfoMaxRollMax: Float = 0f,
    val randomizeLfoMin: Boolean = false,
    val randomizeLfoMax: Boolean = false,

    val id: String? = null
) {
    /**
     * This DTO in the current schema. Files saved before [rollSpace] existed carry no roll space: their
     * LFO/audio range rolls were authored in the Min/Max editor, which kept the Min end's roll range in
     * dcOffsetMin/Max and the Max end's in depthMin/Max, so those move to the ENDS fields. Seq and MIDI
     * modulators were authored as Depth/Offset and become BASE_AMOUNT unchanged.
     */
    fun normalized(): ModulatorDto {
        if (rollSpace != null) return this
        return when (CvModulator.legacyRollSpace(sourceId)) {
            RollSpace.BASE_AMOUNT -> copy(rollSpace = RollSpace.BASE_AMOUNT.name)
            RollSpace.ENDS -> copy(
                rollSpace = RollSpace.ENDS.name,
                lfoMinRollMin = dcOffsetMin, lfoMinRollMax = dcOffsetMax, randomizeLfoMin = randomizeDcOffset,
                lfoMaxRollMin = depthMin, lfoMaxRollMax = depthMax, randomizeLfoMax = randomizeDepth,
                dcOffsetMin = dcOffset, dcOffsetMax = dcOffset, randomizeDcOffset = false,
                depthMin = depth, depthMax = depth, randomizeDepth = false
            )
        }
    }

    /** Same as [CvModulator.hasRangeVariation]. */
    val hasRangeVariation: Boolean
        get() {
            val n = normalized()
            return if (n.rollSpace == RollSpace.ENDS.name) n.endsVary
            else (n.randomizeDepth && n.depthMin != n.depthMax) || (n.randomizeDcOffset && n.dcOffsetMin != n.dcOffsetMax)
        }

    /** ENDS rolls can land on different depth/dcOffset values, so those are not compared for dirty state. */
    private val endsVary: Boolean
        get() = rollSpace == RollSpace.ENDS.name &&
            ((randomizeLfoMin && lfoMinRollMin != lfoMinRollMax) || (randomizeLfoMax && lfoMaxRollMin != lfoMaxRollMax))

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ModulatorDto) return false
        if (rollSpace == null || other.rollSpace == null) return normalized().equals(other.normalized())
        
        if (sourceId != other.sourceId) return false
        if (operator != other.operator) return false
        if (bypassed != other.bypassed) return false
        if (waveform != other.waveform) return false
        if (lfoSpeedMode != other.lfoSpeedMode) return false
        
        if (depthMin != other.depthMin) return false
        if (depthMax != other.depthMax) return false
        if (subdivisionMin != other.subdivisionMin) return false
        if (subdivisionMax != other.subdivisionMax) return false
        if (phaseOffsetMin != other.phaseOffsetMin) return false
        if (phaseOffsetMax != other.phaseOffsetMax) return false
        if (slopeMin != other.slopeMin) return false
        if (slopeMax != other.slopeMax) return false
        if (dcOffsetMin != other.dcOffsetMin) return false
        if (dcOffsetMax != other.dcOffsetMax) return false
        
        if (randomizeDepth != other.randomizeDepth) return false
        if (randomizeSubdivision != other.randomizeSubdivision) return false
        if (randomizePhaseOffset != other.randomizePhaseOffset) return false
        if (randomizeSlope != other.randomizeSlope) return false
        if (randomizeDcOffset != other.randomizeDcOffset) return false
        if (rollSpace != other.rollSpace) return false
        if (lfoMinRollMin != other.lfoMinRollMin) return false
        if (lfoMinRollMax != other.lfoMinRollMax) return false
        if (lfoMaxRollMin != other.lfoMaxRollMin) return false
        if (lfoMaxRollMax != other.lfoMaxRollMax) return false
        if (randomizeLfoMin != other.randomizeLfoMin) return false
        if (randomizeLfoMax != other.randomizeLfoMax) return false
        val eitherEndsVary = endsVary || other.endsVary
        
        // Exclude instantaneous values from equality check if they are subject to active randomization
        val isDepthRandom = (randomizeDepth && depthMin != depthMax) || depthMin != other.depthMin || depthMax != other.depthMax
        if (!isDepthRandom && !eitherEndsVary && depth != other.depth) return false
        
        val isSubRandom = (randomizeSubdivision && subdivisionMin != subdivisionMax) || subdivisionMin != other.subdivisionMin || subdivisionMax != other.subdivisionMax
        if (!isSubRandom && subdivision != other.subdivision) return false
        
        val isPhaseRandom = (randomizePhaseOffset && phaseOffsetMin != phaseOffsetMax) || phaseOffsetMin != other.phaseOffsetMin || phaseOffsetMax != other.phaseOffsetMax
        if (!isPhaseRandom && phaseOffset != other.phaseOffset) return false
        
        val isSlopeRandom = (randomizeSlope && slopeMin != slopeMax) || slopeMin != other.slopeMin || slopeMax != other.slopeMax
        if (!isSlopeRandom && slope != other.slope) return false
        
        val isDcRandom = (randomizeDcOffset && dcOffsetMin != dcOffsetMax) || dcOffsetMin != other.dcOffsetMin || dcOffsetMax != other.dcOffsetMax
        if (!isDcRandom && !eitherEndsVary && dcOffset != other.dcOffset) return false

        if (randomizeSeqSteps != other.randomizeSeqSteps) return false
        if (!randomizeSeqSteps && seqSteps != other.seqSteps) return false
        if (seqStepCount != other.seqStepCount) return false
        if (seqHoldMin != other.seqHoldMin) return false
        if (seqHoldMax != other.seqHoldMax) return false
        if (randomizeSeqHold != other.randomizeSeqHold) return false
        if (seqCurveSmooth != other.seqCurveSmooth) return false
        val isSeqHoldRandom = (randomizeSeqHold && seqHoldMin != seqHoldMax) || seqHoldMin != other.seqHoldMin || seqHoldMax != other.seqHoldMax
        if (!isSeqHoldRandom && seqHold != other.seqHold) return false

        return true
    }

    override fun hashCode(): Int {
        if (rollSpace == null) return normalized().hashCode()
        var result = sourceId.hashCode()
        result = 31 * result + operator.hashCode()
        result = 31 * result + bypassed.hashCode()
        result = 31 * result + waveform.hashCode()
        result = 31 * result + lfoSpeedMode.hashCode()
        
        result = 31 * result + depthMin.hashCode()
        result = 31 * result + depthMax.hashCode()
        result = 31 * result + subdivisionMin.hashCode()
        result = 31 * result + subdivisionMax.hashCode()
        result = 31 * result + phaseOffsetMin.hashCode()
        result = 31 * result + phaseOffsetMax.hashCode()
        result = 31 * result + slopeMin.hashCode()
        result = 31 * result + slopeMax.hashCode()
        result = 31 * result + dcOffsetMin.hashCode()
        result = 31 * result + dcOffsetMax.hashCode()

        result = 31 * result + randomizeDepth.hashCode()
        result = 31 * result + randomizeSubdivision.hashCode()
        result = 31 * result + randomizePhaseOffset.hashCode()
        result = 31 * result + randomizeSlope.hashCode()
        result = 31 * result + randomizeDcOffset.hashCode()
        result = 31 * result + rollSpace.hashCode()
        result = 31 * result + lfoMinRollMin.hashCode()
        result = 31 * result + lfoMinRollMax.hashCode()
        result = 31 * result + lfoMaxRollMin.hashCode()
        result = 31 * result + lfoMaxRollMax.hashCode()
        result = 31 * result + randomizeLfoMin.hashCode()
        result = 31 * result + randomizeLfoMax.hashCode()

        val isDepthRandom = randomizeDepth && depthMin != depthMax
        if (!isDepthRandom && !endsVary) result = 31 * result + depth.hashCode()
        
        val isSubRandom = randomizeSubdivision && subdivisionMin != subdivisionMax
        if (!isSubRandom) result = 31 * result + subdivision.hashCode()
        
        val isPhaseRandom = randomizePhaseOffset && phaseOffsetMin != phaseOffsetMax
        if (!isPhaseRandom) result = 31 * result + phaseOffset.hashCode()
        
        val isSlopeRandom = randomizeSlope && slopeMin != slopeMax
        if (!isSlopeRandom) result = 31 * result + slope.hashCode()
        
        val isDcRandom = randomizeDcOffset && dcOffsetMin != dcOffsetMax
        if (!isDcRandom && !endsVary) result = 31 * result + dcOffset.hashCode()

        result = 31 * result + randomizeSeqSteps.hashCode()
        if (!randomizeSeqSteps) result = 31 * result + seqSteps.hashCode()
        result = 31 * result + seqStepCount.hashCode()
        result = 31 * result + seqHoldMin.hashCode()
        result = 31 * result + seqHoldMax.hashCode()
        result = 31 * result + randomizeSeqHold.hashCode()
        result = 31 * result + seqCurveSmooth.hashCode()
        val isSeqHoldRandom = randomizeSeqHold && seqHoldMin != seqHoldMax
        if (!isSeqHoldRandom) result = 31 * result + seqHold.hashCode()
        
        return result
    }
}

@Serializable
data class ParameterDto(
    val baseValue: Float,
    val baseMin: Float,
    val baseMax: Float,
    val randomizeBase: Boolean,
    val modulators: List<ModulatorDto>,
    val mappedMidiId: String? = null,
    val midiMapMin: Float = 0f,
    val midiMapMax: Float = 1f
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ParameterDto) return false

        if (baseMin != other.baseMin) return false
        if (baseMax != other.baseMax) return false
        if (randomizeBase != other.randomizeBase) return false
        if (mappedMidiId != other.mappedMidiId) return false
        if (midiMapMin != other.midiMapMin) return false
        if (midiMapMax != other.midiMapMax) return false
        if (modulators != other.modulators) return false

        // Exclude instantaneous baseValue from equality check only if it is subject to active randomization
        val isRandomized = (randomizeBase && baseMin != baseMax) || baseMin != other.baseMin || baseMax != other.baseMax
        if (!isRandomized && baseValue != other.baseValue) return false

        return true
    }

    override fun hashCode(): Int {
        var result = baseMin.hashCode()
        result = 31 * result + baseMax.hashCode()
        result = 31 * result + randomizeBase.hashCode()
        result = 31 * result + (mappedMidiId?.hashCode() ?: 0)
        result = 31 * result + midiMapMin.hashCode()
        result = 31 * result + midiMapMax.hashCode()
        result = 31 * result + modulators.hashCode()

        val isRandomized = randomizeBase && baseMin != baseMax
        if (!isRandomized) result = 31 * result + baseValue.hashCode()
        return result
    }
}

@Serializable
data class DeckPresetDto(
    val version: Int = 1,
    val name: String,
    val tags: List<String> = emptyList(),
    val visualSourceType: String, // e.g., "Mandala" or "Mandelbulb"
    val serverName: String = "",
    val parameters: Map<String, ParameterDto>, // Visual source params
    /** Deck framing: `viewZoom` and `viewRotateZ` (older presets also carry unused 3D-view keys, ignored). */
    val viewParameters: Map<String, ParameterDto> = emptyMap(),
    val globalAlpha: ParameterDto? = null,
    val isEmpty: Boolean = false,
    val presetNotes: String = "",             // User notes for this preset
    val paramNotes: Map<String, String> = emptyMap(), // Per-parameter notes keyed by paramKey
    val macroBank: llm.slop.liquidlsd.macro.MacroBank? = null,
    /** How an evolving source picks its next morph target (SamplerStrategy name). Null = not saved: the deck keeps its current setting. */
    val samplerStrategy: String? = null,
    /** Custom palette of a [llm.slop.liquidlsd.rendering.CustomPaletteSource] (the Fractal Flame: 256 colours, base64 of 768 RGB bytes). Null = the procedural default. */
    val palette: String? = null
)

@Serializable
data class FXSlotDto(
    val filterId: String,
    val enabled: Boolean = true,
    val dryWet: ParameterDto,
    val parameters: Map<String, ParameterDto> = emptyMap(),
    // Metaknob state is baked (snapshotted) at save time, not re-resolved from the live auto-bind
    // engine on load -- if the shader's binding is later customized, already-saved slots keep the
    // binding they were saved with until explicitly re-saved.
    val metaKnob: ParameterDto? = null,
    val metaBinding: llm.slop.liquidlsd.rendering.isf.FxMetaBindingDto? = null,
    val metaBindings: List<llm.slop.liquidlsd.rendering.isf.FxMetaBindingDto>? = null,
    // Order of the parameters on the focus-mode knobs; null = authored order. Baked at save time like the bindings.
    val knobLayout: List<String>? = null
)

@Serializable
data class MixerDto(
    val crossfade: ParameterDto,
    val masterAlpha: ParameterDto? = null,
    val blendMode: Float? = null,
    val bloom: ParameterDto? = null,
    val xfadeSpeed: ParameterDto? = null,
    val queueNext: ParameterDto? = null,
    val queuePrev: ParameterDto? = null,
    val bgQueueNext: ParameterDto? = null,
    val bgQueuePrev: ParameterDto? = null,
    val transQueueNext: ParameterDto? = null,
    val transQueuePrev: ParameterDto? = null,
    val fxQueueNext: ParameterDto? = null,
    val fxQueuePrev: ParameterDto? = null,
    val fxBgQueueNext: ParameterDto? = null,
    val fxBgQueuePrev: ParameterDto? = null,
    val tapTempo: ParameterDto? = null,
    val setPrev: ParameterDto? = null,
    val setNext: ParameterDto? = null,
    val stylePrev: ParameterDto? = null,
    val styleNext: ParameterDto? = null,
    val randDeckA: ParameterDto? = null,
    val randDeckB: ParameterDto? = null,
    val randDeckBG: ParameterDto? = null,
    val randDeckPV: ParameterDto? = null,
    val randAll: ParameterDto? = null,
    val levelA: ParameterDto? = null,
    val levelB: ParameterDto? = null,
    val levelBG: ParameterDto? = null,
    val levelPV: ParameterDto? = null,
    val masterLevel: ParameterDto? = null,
    val transitionSlot: FXSlotDto? = null,
    val masterFxChain: FXChainDto? = null,
    val masterFxChainSource: String? = null,
    val deckAFxChain: FXChainDto? = null,
    val deckAFxChainSource: String? = null,
    val deckBFxChain: FXChainDto? = null,
    val deckBFxChainSource: String? = null,
    val deckBGFxChain: FXChainDto? = null,
    val deckBGFxChainSource: String? = null,
    val deckPVFxChain: FXChainDto? = null,
    val deckPVFxChainSource: String? = null,
    /** FX chains switched off (FX ON dark) when the session was saved: "Master", "Deck A", ... A session-only state, not in chain files. */
    val bypassedFxChains: List<String> = emptyList()
)

@Serializable
data class SessionStateDto(
    val version: Int = 6,
    val deckA: DeckPresetDto,
    val deckB: DeckPresetDto,
    val deckBG: DeckPresetDto? = null,
    val deckPV: DeckPresetDto? = null,
    val mixer: MixerDto,
    val queue: List<String>,
    val activeIndex: Int,
    val isAutoVJEnabled: Boolean,
    val isRepeatEnabled: Boolean = false,
    val isShuffleEnabled: Boolean = false,
    val bgQueue: List<String> = emptyList(),
    val bgActiveIndex: Int = -1,
    val isAutoBGEnabled: Boolean = false,
    val isBgRepeatEnabled: Boolean = false,
    val isBgShuffleEnabled: Boolean = false,
    val transQueue: List<String> = emptyList(),
    val transActiveIndex: Int = -1,
    val isTransAutoAdvanceEnabled: Boolean = true,
    val isTransRepeatEnabled: Boolean = false,
    val isTransShuffleEnabled: Boolean = false,
    val fxQueue: List<String> = emptyList(),
    val fxActiveIndex: Int = -1,
    val isFxAutoEnabled: Boolean = false,
    val isFxRepeatEnabled: Boolean = false,
    val isFxShuffleEnabled: Boolean = false,
    val fxBgQueue: List<String> = emptyList(),
    val fxBgActiveIndex: Int = -1,
    val isFxBgAutoEnabled: Boolean = false,
    val isFxBgRepeatEnabled: Boolean = false,
    val isFxBgShuffleEnabled: Boolean = false,
    /** Names of the Set and Style in use (ShowFiles), so the Library still shows them after a restart. */
    val loadedSet: String? = null,
    val loadedStyle: String? = null,
    // The canonical per-deck/mixer/FX-bank MacroBanks (see MacroEngine.CANONICAL_BANK_IDS), keyed by
    // their canonical bank id. Absent/empty on session files saved before this field existed, or
    // missing an individual key -- SessionSerializer.loadSession falls back to an empty bank for
    // any canonical id not present, so old files still load cleanly.
    val deckMacroBanks: Map<String, llm.slop.liquidlsd.macro.MacroBank> = emptyMap()
)

@Serializable
data class PlaylistDto(
    val version: Int = 1,
    val name: String,
    val items: List<String> // List of .lsd file names (relative to library/presets)
)

// --- Extension Converters ---

fun CvModulator.toDto(): ModulatorDto = ModulatorDto(
    sourceId = sourceId,
    operator = operator.name,
    depth = depth,
    bypassed = bypassed,
    waveform = waveform.name,
    subdivision = subdivision,
    phaseOffset = phaseOffset,
    slope = slope,
    lfoSpeedMode = lfoSpeedMode.name,
    genUnit = genUnit.name,
    modGenUnit = modGenUnit.name,
    depthMin = depthMin,
    depthMax = depthMax,
    subdivisionMin = subdivisionMin,
    subdivisionMax = subdivisionMax,
    phaseOffsetMin = phaseOffsetMin,
    phaseOffsetMax = phaseOffsetMax,
    slopeMin = slopeMin,
    slopeMax = slopeMax,
    randomizeDepth = randomizeDepth,
    randomizeSubdivision = randomizeSubdivision,
    randomizePhaseOffset = randomizePhaseOffset,
    randomizeSlope = randomizeSlope,
    morph = morph,
    morphMin = morphMin,
    morphMax = morphMax,
    randomizeMorph = randomizeMorph,
    hold = hold,
    holdMin = holdMin,
    holdMax = holdMax,
    randomizeHold = randomizeHold,
    dcOffset = dcOffset,
    dcOffsetMin = dcOffsetMin,
    dcOffsetMax = dcOffsetMax,
    randomizeDcOffset = randomizeDcOffset,
    followerMode = followerMode.name,
    attackMs = attackMs,
    decayMs = decayMs,
    attackMsMin = attackMsMin,
    attackMsMax = attackMsMax,
    decayMsMin = decayMsMin,
    decayMsMax = decayMsMax,
    randomizeAttackMs = randomizeAttackMs,
    randomizeDecayMs = randomizeDecayMs,
    invert = invert,
    seqSteps = seqSteps,
    seqStepCount = seqStepCount,
    seqHold = seqHold,
    seqHoldMin = seqHoldMin,
    seqHoldMax = seqHoldMax,
    randomizeSeqHold = randomizeSeqHold,
    seqCurveSmooth = seqCurveSmooth,
    randomizeSeqSteps = randomizeSeqSteps,
    rollSpace = rollSpace.name,
    lfoMinRollMin = lfoMinRollMin,
    lfoMinRollMax = lfoMinRollMax,
    lfoMaxRollMin = lfoMaxRollMin,
    lfoMaxRollMax = lfoMaxRollMax,
    randomizeLfoMin = randomizeLfoMin,
    randomizeLfoMax = randomizeLfoMax,
    id = id
)

fun ModulatorDto.toDomain(): CvModulator = normalized().toDomainNormalized()

private fun ModulatorDto.toDomainNormalized(): CvModulator = CvModulator(
    sourceId = sourceId,
    operator = ModulationOperator.valueOf(operator),
    depth = depth,
    bypassed = bypassed,
    waveform = Waveform.valueOf(waveform),
    subdivision = subdivision,
    phaseOffset = phaseOffset,
    slope = slope,
    lfoSpeedMode = LfoSpeedMode.valueOf(lfoSpeedMode),
    genUnit = GenUnit.valueOf(genUnit),
    modGenUnit = GenUnit.valueOf(modGenUnit),
    depthMin = depthMin,
    depthMax = depthMax,
    subdivisionMin = subdivisionMin,
    subdivisionMax = subdivisionMax,
    phaseOffsetMin = phaseOffsetMin,
    phaseOffsetMax = phaseOffsetMax,
    slopeMin = slopeMin,
    slopeMax = slopeMax,
    randomizeDepth = randomizeDepth,
    randomizeSubdivision = randomizeSubdivision,
    randomizePhaseOffset = randomizePhaseOffset,
    randomizeSlope = randomizeSlope,
    morph = morph,
    morphMin = morphMin,
    morphMax = morphMax,
    randomizeMorph = randomizeMorph,
    hold = hold,
    holdMin = holdMin,
    holdMax = holdMax,
    randomizeHold = randomizeHold,
    dcOffset = dcOffset,
    dcOffsetMin = dcOffsetMin,
    dcOffsetMax = dcOffsetMax,
    randomizeDcOffset = randomizeDcOffset,
    followerMode = try { AudioFollowerMode.valueOf(followerMode) } catch (_: Exception) { AudioFollowerMode.RAW },
    attackMs = attackMs,
    decayMs = decayMs,
    attackMsMin = attackMsMin,
    attackMsMax = attackMsMax,
    decayMsMin = decayMsMin,
    decayMsMax = decayMsMax,
    randomizeAttackMs = randomizeAttackMs,
    randomizeDecayMs = randomizeDecayMs,
    invert = invert,
    seqSteps = if (seqSteps.isEmpty()) List(32) { 0.0f } else seqSteps,
    seqStepCount = seqStepCount,
    seqHold = seqHold,
    seqHoldMin = seqHoldMin,
    seqHoldMax = seqHoldMax,
    randomizeSeqHold = randomizeSeqHold,
    seqCurveSmooth = seqCurveSmooth,
    randomizeSeqSteps = randomizeSeqSteps,
    rollSpace = rollSpace?.let { runCatching { RollSpace.valueOf(it) }.getOrNull() } ?: RollSpace.ENDS,
    lfoMinRollMin = lfoMinRollMin,
    lfoMinRollMax = lfoMinRollMax,
    lfoMaxRollMin = lfoMaxRollMin,
    lfoMaxRollMax = lfoMaxRollMax,
    randomizeLfoMin = randomizeLfoMin,
    randomizeLfoMax = randomizeLfoMax,
    id = id ?: llm.slop.liquidlsd.utils.DeterministicRandom.uuid()
)

@Suppress("DEPRECATION")
fun ModulatableParameter.toDto(): ParameterDto = ParameterDto(
    baseValue = baseValue,
    baseMin = baseMin,
    baseMax = baseMax,
    randomizeBase = randomizeBase,
    modulators = modulators.map { it.toDto() },
    mappedMidiId = mappedMidiId,
    midiMapMin = midiMapMin,
    midiMapMax = midiMapMax
)

@Suppress("DEPRECATION")
fun ModulatableParameter.applyDto(dto: ParameterDto) {
    this.baseValue = dto.baseValue
    this.baseMin = dto.baseMin
    this.baseMax = dto.baseMax
    this.randomizeBase = dto.randomizeBase
    this.mappedMidiId = dto.mappedMidiId
    this.midiMapMin = dto.midiMapMin
    this.midiMapMax = dto.midiMapMax
    
    // Safety check for CopyOnWriteArrayList: clear and addAll
    this.modulators.clear()
    this.modulators.addAll(oneLfoPerParameter(dto.modulators.map { it.toDomain() }))
    this.value = dto.baseValue
}

/**
 * A parameter has one LFO modulator; its own LFO 2 section modulates it. Presets from the two-LFO-column
 * days can still carry a second "lfo" modulator, which no view shows on its own but which cell and VAL
 * unmute would switch back on. Keep the first live one (else the first) and drop the rest.
 */
internal fun oneLfoPerParameter(mods: List<CvModulator>): List<CvModulator> {
    val lfos = mods.filter { it.sourceId == "lfo" }
    if (lfos.size < 2) return mods
    val keep = lfos.firstOrNull { !it.bypassed } ?: lfos.first()
    return mods.filter { it.sourceId != "lfo" || it === keep }
}

fun Deck.toDto(name: String, tags: List<String> = emptyList()): DeckPresetDto {
    val sourceName = when (val s = source) {
        is llm.slop.liquidlsd.rendering.DynamicVisualSource -> s.id
        is llm.slop.liquidlsd.rendering.ExternalVideoSource -> s.id
        else -> "mandala"
    }
    val extServerName = (source as? llm.slop.liquidlsd.rendering.ExternalVideoSource)?.serverName ?: ""
    
    val paramsMap = source.parameters.mapValues { it.value.toDto() }
    
    val viewParamsMap = mapOf(
        "viewZoom" to viewZoom.toDto(),
        "viewRotateZ" to viewRotateZ.toDto()
    )

    return DeckPresetDto(
        name = name,
        tags = tags,
        visualSourceType = sourceName,
        serverName = extServerName,
        parameters = paramsMap,
        viewParameters = viewParamsMap,
        globalAlpha = source.globalAlpha.toDto(),
        isEmpty = isEmpty,
        samplerStrategy = morphController.strategy.takeIf { it != llm.slop.liquidlsd.rendering.SamplerStrategy.MUTATE }?.name,
        palette = (source as? llm.slop.liquidlsd.rendering.CustomPaletteSource)?.customPalette?.let { java.util.Base64.getEncoder().encodeToString(it) }
    )
}

/**
 * Rebuilds the deck from [dto]: a fresh clone of the preset's source from [llm.slop.liquidlsd.rendering.VisualSourceRegistry]
 * with the saved values applied.
 * @return false when the preset's source isn't loaded: the deck is then left empty rather than showing another
 * generator under the preset's name. [llm.slop.liquidlsd.presets.DeckOps] checks first, so a manual load never gets here.
 */
fun Deck.applyDto(dto: DeckPresetDto): Boolean {
    val matchedSource = if (dto.isEmpty) null else llm.slop.liquidlsd.rendering.VisualSourceRegistry.find(dto.visualSourceType)
    if (matchedSource == null) {
        reset()
        llm.slop.liquidlsd.rendering.VisualSourceRegistry.find("mandala")?.let { source = it.clone() }
        return dto.isEmpty
    }
    this.isEmpty = false
    dto.samplerStrategy?.let { name ->
        llm.slop.liquidlsd.rendering.SamplerStrategy.entries.firstOrNull { it.name == name }?.let { morphController.strategy = it }
    }
    source = matchedSource.clone()
    
    (source as? llm.slop.liquidlsd.rendering.ExternalVideoSource)?.serverName = dto.serverName
    
    val dynObj = source as? llm.slop.liquidlsd.rendering.DynamicVisualSource
    if (dynObj != null) {
        dynObj.parameters.values.forEach { it.reset() }
        for ((key, paramDto) in dto.parameters) {
            dynObj.parameters[key]?.applyDto(paramDto)
        }
        dynObj.update()
    }
    // A clone starts without a palette, but a preset without one must also not keep a previous deck's.
    (source as? llm.slop.liquidlsd.rendering.CustomPaletteSource)?.customPalette =
        dto.palette?.let { runCatching { java.util.Base64.getDecoder().decode(it) }.getOrNull() }

    // Framing: defaults, then the preset's values if it has them
    viewZoom.reset()
    viewRotateZ.reset()
    dto.viewParameters["viewZoom"]?.let { viewZoom.applyDto(it) }
    dto.viewParameters["viewRotateZ"]?.let { viewRotateZ.applyDto(it) }

    // Apply global parameters
    source.globalAlpha.reset()
    dto.globalAlpha?.let { source.globalAlpha.applyDto(it) }
    return true
}

