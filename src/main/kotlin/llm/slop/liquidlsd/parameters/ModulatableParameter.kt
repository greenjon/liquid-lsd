package llm.slop.liquidlsd.parameters

import llm.slop.liquidlsd.cv.CvHistoryBuffer
import llm.slop.liquidlsd.cv.evaluateModulator
import llm.slop.liquidlsd.cv.CVRegistry
import llm.slop.liquidlsd.ui.UITheme
import java.util.concurrent.CopyOnWriteArrayList

enum class MeterType {
    MONOPOLAR, BIPOLAR, ENDLESS, DISCRETE
}

/**
 * A parameter that can be modulated by a base value and multiple CV sources.
 * Keeps a sliding history of its evaluated values.
 */
class ModulatableParameter(
    var baseValue: Float = 0.0f,
    val historySize: Int = 600,
    val minClamp: Float = 0.0f,
    val maxClamp: Float = 1.0f,
    randomizeBase: Boolean = false,
    val meterType: MeterType = if (minClamp < 0f) MeterType.BIPOLAR else MeterType.MONOPOLAR,
    val explicitIsAngle: Boolean = false,
    val isRandomizeDisabled: Boolean = false,
    /** Number of discrete values spaced evenly over [minClamp]..[maxClamp]; null (or < 2) means continuous. */
    val steps: Int? = null,
    /** Optional display names for the steps, index 0 = [minClamp]. */
    val labels: List<String>? = null
) {
    var randomizeBase: Boolean = if (isRandomizeDisabled) false else randomizeBase
        get() = if (isRandomizeDisabled) false else field
        set(value) { field = if (isRandomizeDisabled) false else value }
    val isAngle: Boolean
        get() = explicitIsAngle || isPiRange(minClamp, maxClamp)
    val modulators = CopyOnWriteArrayList<CvModulator>()

    /**
     * Non-null while a Metaknob link (an ISF meta-binding, which a Super Knob link also drives) owns
     * [baseValue]; refreshed every frame by the owning filter. Macro bindings and MIDI/OSC mappings
     * on such a parameter are suspended, because the meta-binding would overwrite them.
     */
    @Volatile
    var metaDrivenBy: String? = null

    /** The link and Metaknob behind [metaDrivenBy], so an edit of this value can be run backwards onto the knob (see KnobDrive). */
    @Volatile
    var metaDrivenBinding: llm.slop.liquidlsd.rendering.isf.FxMetaBinding? = null
    @Volatile
    var metaDrivenKnob: ModulatableParameter? = null

    /**
     * Non-null while a macro knob drives [baseValue]; set by MacroEngine when it resolves its bindings. A randomize
     * writes through it ([writeBase]) so the knob moves too, instead of being overwritten by the knob next frame.
     */
    @Volatile
    var baseDriver: BaseDriver? = null

    /** The Rand morph that last wrote this parameter's base value; only counts while it is [RandDriver.running]. */
    @Volatile
    var randDriver: RandDriver? = null

    /** Whether a hand holds this parameter out of the Rand morph. Read [randHold], which is NONE while no morph runs. */
    @Volatile
    internal var randHoldState: RandHold = RandHold.NONE

    /** When the hold was last taken, on [RandSequence]; a morph run that started later does not inherit it. */
    internal var holdStamp = 0L

    val randHold: RandHold
        get() = if (randDriver?.running == true) randHoldState else RandHold.NONE

    /**
     * A person moved this parameter: a running Rand morph lets go of its base value until [releaseToRand]. Does nothing
     * while no morph drives it. Every by-hand write calls this; the morph, a restore and undo must not.
     */
    fun holdFromRand() {
        if (randDriver?.running == true && metaDrivenBy == null) {
            randHoldState = RandHold.HELD
            holdStamp = RandSequence.next()
        }
    }

    /** Hands a held parameter back: it stays put until the wave next turns, then glides on from there. */
    fun releaseToRand() {
        if (randHoldState == RandHold.HELD) randHoldState = RandHold.RELEASING
    }

    /** Sets the base value by hand (see [holdFromRand]). */
    fun setBaseByHand(v: Float) {
        baseValue = v
        holdFromRand()
    }
    val history = CvHistoryBuffer(historySize)

    /**
     * Allocation-free check for active modulators on the hot render path.
     * Iterates by index to avoid allocating a COWIterator from [modulators].
     */
    fun hasActiveModulator(): Boolean {
        val size = modulators.size
        for (i in 0 until size) {
            if (!modulators[i].bypassed) return true
        }
        return false
    }

    val defaultValue: Float = baseValue
    var baseMin: Float = baseValue
    var baseMax: Float = baseValue

    val scopeTimebases: MutableMap<String, ScopeTimebase> = mutableMapOf()

    fun getScopeTimebase(scopeKey: String = "default"): ScopeTimebase {
        val stored = scopeTimebases[scopeKey]
        if (stored != null) return stored
        return if (scopeKey == "lfo" || scopeKey == "default") ScopeTimebase.AUTO else ScopeTimebase.TEN_SEC
    }

    fun setScopeTimebase(scopeKey: String = "default", timebase: ScopeTimebase) {
        scopeTimebases[scopeKey] = timebase
    }

    var scopeTimebase: ScopeTimebase
        get() = getScopeTimebase("default")
        set(value) { setScopeTimebase("default", value) }

    /**
     * Resolves the effective timebase duration and division interval for a specific scope/tab.
     * In AUTO mode, derives the timebase from the first active LFO modulator's period,
     * or uses [defaultWhenNoLfo] (default: 10s).
     */
    fun resolveEffectiveTimebase(
        scopeKey: String = "default",
        defaultWhenNoLfo: ScopeTimebase = ScopeTimebase.TEN_SEC
    ): Pair<Float, Float> {
        val selectedTb = getScopeTimebase(scopeKey)
        if (selectedTb != ScopeTimebase.AUTO) {
            return Pair(selectedTb.durationSec, selectedTb.divSec)
        }
        val firstLfo = modulators.firstOrNull { !it.bypassed && (it.sourceId == "lfo" || it.sourceId == "beatPhase" || it.sourceId == "sampleAndHold") }
        if (firstLfo == null) {
            return Pair(defaultWhenNoLfo.durationSec, defaultWhenNoLfo.divSec)
        }
        val bpm = llm.slop.liquidlsd.cv.CVRegistry.get("bpm").coerceAtLeast(1f)
        val periodSec = when (firstLfo.sourceId) {
            "beatPhase", "sampleAndHold" -> firstLfo.subdivision * (60.0f / bpm)
            "lfo" -> {
                when (firstLfo.genUnit) {
                    GenUnit.TIME -> firstLfo.subdivision
                    GenUnit.BEAT -> firstLfo.subdivision * (60.0f / bpm)
                    GenUnit.FRAME -> firstLfo.subdivision / llm.slop.liquidlsd.cv.CVRegistry.getTargetFps()
                }
            }
            else -> 10.0f
        }
        val targetWindow = periodSec * 2.0f
        val matchingTier = when {
            targetWindow <= 2.0f -> ScopeTimebase.ONE_SEC
            targetWindow <= 25.0f -> ScopeTimebase.TEN_SEC
            targetWindow <= 250.0f -> ScopeTimebase.HUNDRED_SEC
            targetWindow <= 2000.0f -> ScopeTimebase.FIFTEEN_MIN
            targetWindow <= 25000.0f -> ScopeTimebase.TWO_POINT_FIVE_HOURS
            else -> ScopeTimebase.TWENTY_FOUR_HOURS
        }
        return Pair(matchingTier.durationSec, matchingTier.divSec)
    }

    @Volatile
    var modulatorFilter: ((CvModulator) -> Boolean)? = null

    @Deprecated("Use global MIDI mapping profiles instead")
    var mappedMidiId: String? = null
    @Deprecated("Use global MIDI mapping profiles instead")
    var midiMapMin: Float = 0f
    @Deprecated("Use global MIDI mapping profiles instead")
    var midiMapMax: Float = 1f

    var value: Float = baseValue
        internal set

    /** Keeps this parameter's seconds- and frame-clocked LFOs and sequencers continuous when their period changes. */
    val clockAnchors = llm.slop.liquidlsd.cv.ClockAnchors()

    fun reset() {
        baseValue = defaultValue
        baseMin = defaultValue
        baseMax = defaultValue
        randomizeBase = false
        @Suppress("DEPRECATION")
        mappedMidiId = null
        @Suppress("DEPRECATION")
        midiMapMin = 0f
        @Suppress("DEPRECATION")
        midiMapMax = 1f
        modulators.clear()
    }

    /**
     * Randomizes the static baseValue within the [baseMin, baseMax] range.
     */
    fun randomizeBaseValue(random: kotlin.random.Random = llm.slop.liquidlsd.utils.DeterministicRandom.rng) {
        if (isRandomizeDisabled || !randomizeBase) return
        writeBase(sampleBase(random))
    }

    /**
     * A random base value in [baseMin]..[baseMax]. On a stepped parameter every step the range snaps to is equally
     * likely (a uniform draw would give the two end steps half a share each).
     */
    fun sampleBase(random: kotlin.random.Random): Float {
        if (baseMin == baseMax) return baseMin
        val n = steps
        if (n != null && n >= 2) {
            val stepSize = (maxClamp - minClamp) / (n - 1)
            if (stepSize > 0f) {
                val lo = Math.round((minOf(baseMin, baseMax) - minClamp) / stepSize).coerceIn(0, n - 1)
                val hi = Math.round((maxOf(baseMin, baseMax) - minClamp) / stepSize).coerceIn(0, n - 1)
                return minClamp + random.nextInt(lo, hi + 1) * stepSize
            }
        }
        return random.nextFloat() * (baseMax - baseMin) + baseMin
    }

    /** Sets [baseValue] through the macro knob that drives it, when one does ([baseDriver]), so the two stay linked. */
    fun writeBase(v: Float) {
        val driver = baseDriver
        if (driver != null && metaDrivenBy == null) driver.drive(this, v) else baseValue = v
    }

    companion object {
        /** True for a range of about -pi..pi (authors write 3.1, 3.14, 3.141, 3.142...): an angle in radians. */
        fun isPiRange(min: Float, max: Float): Boolean = min in -3.2f..-3.1f && max in 3.1f..3.2f

        /** Meter for a parameter built from ISF data: [MeterType.DISCRETE] when it has a step set, else the usual polarity default. */
        fun defaultMeter(minClamp: Float, steps: Int?): MeterType = when {
            steps != null && steps >= 2 -> MeterType.DISCRETE
            minClamp < 0f -> MeterType.BIPOLAR
            else -> MeterType.MONOPOLAR
        }
    }

    /** True when the parameter takes discrete values ([steps] of at least 2). */
    val isStepped: Boolean get() = (steps ?: 0) >= 2

    /**
     * Rounds [v] to the nearest step when this parameter is stepped; otherwise returns it unchanged.
     */
    fun snap(v: Float): Float {
        val n = steps ?: return v
        if (n < 2) return v
        val stepSize = (maxClamp - minClamp) / (n - 1)
        if (stepSize <= 0f) return v
        val index = Math.round((v - minClamp) / stepSize).coerceIn(0, n - 1)
        return minClamp + index * stepSize
    }

    /**
     * Calculates the final value by combining the base value with all active modulators.
     * Called once per frame prior to rendering.
     */
    fun evaluate(): Float {
        var hasActive = false
        val size = modulators.size
        for (i in 0 until size) {
            val mod = modulators[i]
            val isAllowed = modulatorFilter?.invoke(mod) ?: true
            if (isAllowed && !mod.bypassed && (CVRegistry.exists(mod.sourceId) || mod.sourceId.startsWith("midi_cc_"))) {
                hasActive = true
                break
            }
        }

        if (!hasActive) {
            value = snap(baseValue.coerceIn(minClamp, maxClamp))
            history.add(value)
            return value
        }

        var result = baseValue
        val isBipolar = minClamp < 0f
        val range = maxClamp - minClamp
        val addScalar = if (isBipolar) range / 2.0f else range

        for (i in 0 until size) {
            val mod = modulators[i]
            val isAllowed = modulatorFilter?.invoke(mod) ?: true
            if (!isAllowed || mod.bypassed || !(CVRegistry.exists(mod.sourceId) || mod.sourceId.startsWith("midi_cc_"))) {
                continue
            }
            if (mod.sourceId == "seq" && !UITheme.sequencerEnabled) {
                continue
            }
            if (mod.sourceId.startsWith("midi_cc_") && !UITheme.midiEnabled) {
                continue
            }
            val finalCv = evaluateModulator(mod, clockAnchors)
            val depth = mod.depth
            // Same shape for every source and target: cv * depth + dcOffset, so the LFO Min/Max slider
            // (see CvModulator.getLfoMin) is exact regardless of the parameter's polarity.
            val rawModAmount = mod.lfoShape(finalCv)
            
            val scalar = if (mod.operator == ModulationOperator.ADD) addScalar else 1.0f
            val modAmount = rawModAmount * scalar

            result = when (mod.operator) {
                ModulationOperator.ADD -> result + modAmount
                ModulationOperator.MUL -> result * (1.0f + modAmount)
                ModulationOperator.SCALE -> result * (1.0f - depth + modAmount)
            }
        }

        // Clamp the final parameter output to configured clamp range
        value = snap(result.coerceIn(minClamp, maxClamp))
        history.add(value)
        return value
    }

    /**
     * Directly updates the base value (e.g. from UI sliders).
     */
    fun set(newValue: Float) {
        baseValue = newValue
        baseMin = newValue
        baseMax = newValue
    }

    /**
     * A hand on an on-screen control whose value Rand may also be driving: [set], except that a random range stays as
     * it is (collapsing it would leave Rand nothing to roll after the hand-back), and Rand lets go.
     */
    fun setByHand(newValue: Float) {
        if (randomizeBase) baseValue = newValue else set(newValue)
        holdFromRand()
    }

    /**
     * Creates a deep clone of this parameter.
     */
    fun clone(): ModulatableParameter {
        val copy = ModulatableParameter(
            baseValue = this.baseValue,
            historySize = this.historySize,
            minClamp = this.minClamp,
            maxClamp = this.maxClamp,
            randomizeBase = this.randomizeBase,
            meterType = this.meterType,
            explicitIsAngle = this.explicitIsAngle,
            steps = this.steps,
            labels = this.labels
        )
        copy.baseMin = this.baseMin
        copy.baseMax = this.baseMax
        copy.scopeTimebases.putAll(this.scopeTimebases)
        copy.modulatorFilter = this.modulatorFilter
        copy.modulators.addAll(this.modulators.map { it.copy(id = llm.slop.liquidlsd.utils.DeterministicRandom.uuid()) })
        @Suppress("DEPRECATION")
        copy.mappedMidiId = this.mappedMidiId
        @Suppress("DEPRECATION")
        copy.midiMapMin = this.midiMapMin
        @Suppress("DEPRECATION")
        copy.midiMapMax = this.midiMapMax
        return copy
    }
}

/** Who has a parameter's base value while Rand runs: the morph (NONE), a hand (HELD), or the morph again from the wave's next turn (RELEASING). */
enum class RandHold { NONE, HELD, RELEASING }

/** A morph that writes base values continuously (see [ModulatableParameter.randDriver]). */
interface RandDriver {
    val running: Boolean

    /** When the current (or last) run started, on [RandSequence]. */
    val runStamp: Long
}

/** Orders Rand runs against holds, so a hold made in an earlier run can be told apart. */
internal object RandSequence {
    private val counter = java.util.concurrent.atomic.AtomicLong()
    fun next(): Long = counter.incrementAndGet()
}

/** Whatever owns a parameter's base value and must move with it (a macro knob, see [ModulatableParameter.baseDriver]). */
fun interface BaseDriver {
    fun drive(param: ModulatableParameter, value: Float)
}
