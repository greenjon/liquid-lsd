package llm.slop.liquidlsd.rendering

import llm.slop.liquidlsd.parameters.CvModulator
import llm.slop.liquidlsd.parameters.MeterType
import llm.slop.liquidlsd.parameters.ModulatableParameter
import llm.slop.liquidlsd.parameters.RandDriver
import llm.slop.liquidlsd.parameters.RandHold
import llm.slop.liquidlsd.parameters.RandSequence
import kotlin.math.PI
import kotlin.math.abs

enum class BoundaryTarget {
    READY_FOR_ONE,
    READY_FOR_ZERO
}

data class ModulatorSnapshot(
    var depth: Float = 0f,
    var subdivision: Float = 1f,
    var phaseOffset: Float = 0f,
    var slope: Float = 0.5f,
    var morph: Float = 0f,
    var hold: Float = 0f,
    var dcOffset: Float = 0f,
    var modSubdivision: Float = 1f,
    var modPhaseOffset: Float = 0f,
    var modSlope: Float = 0.5f,
    var modMorph: Float = 0f,
    var modHold: Float = 0f,
    var generatorModDepth: Float = 0f,
    var attackMs: Float = 0f,
    var decayMs: Float = 0f,
    var seqHold: Float = 1f,
    var seqSteps: List<Float> = emptyList()
) {
    fun copyFrom(mod: CvModulator) {
        depth = mod.depth
        subdivision = mod.subdivision
        phaseOffset = mod.phaseOffset
        slope = mod.slope
        morph = mod.morph
        hold = mod.hold
        dcOffset = mod.dcOffset
        modSubdivision = mod.modSubdivision
        modPhaseOffset = mod.modPhaseOffset
        modSlope = mod.modSlope
        modMorph = mod.modMorph
        modHold = mod.modHold
        generatorModDepth = mod.generatorModDepth
        attackMs = mod.attackMs
        decayMs = mod.decayMs
        seqHold = mod.seqHold
        seqSteps = mod.seqSteps
    }

    fun copyFrom(other: ModulatorSnapshot) {
        depth = other.depth
        subdivision = other.subdivision
        phaseOffset = other.phaseOffset
        slope = other.slope
        morph = other.morph
        hold = other.hold
        dcOffset = other.dcOffset
        modSubdivision = other.modSubdivision
        modPhaseOffset = other.modPhaseOffset
        modSlope = other.modSlope
        modMorph = other.modMorph
        modHold = other.modHold
        generatorModDepth = other.generatorModDepth
        attackMs = other.attackMs
        decayMs = other.decayMs
        seqHold = other.seqHold
        seqSteps = other.seqSteps
    }
}

data class ParameterSnapshot(
    var baseValue: Float = 0f,
    val modulators: MutableList<ModulatorSnapshot> = mutableListOf()
) {
    fun copyFrom(other: ParameterSnapshot) {
        baseValue = other.baseValue
        while (modulators.size < other.modulators.size) {
            modulators.add(ModulatorSnapshot())
        }
        while (modulators.size > other.modulators.size) {
            modulators.removeAt(modulators.size - 1)
        }
        for (i in 0 until other.modulators.size) {
            modulators[i].copyFrom(other.modulators[i])
        }
    }
}

class DeckMorphSnapshot {
    val parameters = mutableMapOf<ModulatableParameter, ParameterSnapshot>()

    /** Opaque note a genome source attaches to the genome it sampled (its lineage); travels with promotion copies. */
    var origin: Any? = null

    fun clear() {
        parameters.clear()
        origin = null
    }

    fun copyFrom(other: DeckMorphSnapshot) {
        origin = other.origin
        for ((param, otherSnap) in other.parameters) {
            var mySnap = parameters[param]
            if (mySnap == null) {
                mySnap = ParameterSnapshot()
                parameters[param] = mySnap
            }
            mySnap.copyFrom(otherSnap)
        }
    }
}

object MorphMath {
    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun shortestPathLerpAngle(a: Float, b: Float, t: Float): Float {
        val twoPi = (2.0 * PI).toFloat()
        var diff = (b - a) % twoPi
        if (diff < -PI.toFloat()) diff += twoPi
        if (diff > PI.toFloat()) diff -= twoPi
        var result = a + diff * t
        while (result < -PI.toFloat()) result += twoPi
        while (result > PI.toFloat()) result -= twoPi
        return result
    }

    fun shortestPathLerpHue(a: Float, b: Float, t: Float): Float {
        var diff = (b - a) % 1f
        if (diff < -0.5f) diff += 1f
        if (diff > 0.5f) diff -= 1f
        var result = (a + diff * t) % 1f
        if (result < 0f) result += 1f
        return result
    }
}

/**
 * Manages the continuous morphing state between two snapshots (S0 and S1)
 * driven by a 0.0 .. 1.0 parameter value, with flip-flop boundary latching.
 */
/**
 * How a genome source picks the next morph target: [RANDOM] an unrelated new genome, [MUTATE] a drift away from the
 * state being left, [POOL] one of the kept offspring (Garden), [BREED] a crossover of two of them. Sources without a
 * genome ignore it (they always randomize per parameter).
 */
enum class SamplerStrategy { RANDOM, MUTATE, POOL, BREED }

/**
 * Optional capability of a visual source that owns a structured parameter set (a genome): it picks its own next
 * morph target instead of the generic per-parameter random draw, keeps discrete parameters out of the lerp, and
 * receives the A/B snapshots so it can cross-fade structure (e.g. variation ids) that cannot be interpolated.
 */
interface GenomeMorph {
    /**
     * Overwrite the base values of [target] for this source's parameters, starting from [from] (the state being left),
     * picking the genome the way [strategy] says. [fresh] = the target becomes the live state right now (an explicit
     * randomize), so anything outside the morph, such as the camera, should be set for it too.
     */
    fun sampleMorphTarget(from: DeckMorphSnapshot, target: DeckMorphSnapshot, random: kotlin.random.Random, strategy: SamplerStrategy, fresh: Boolean)

    /** True for parameters whose A/B values must not be lerped (the nearer end is used instead). */
    fun isDiscreteMorph(param: ModulatableParameter): Boolean

    /** Called after every morph update with the live snapshots (read-only) and the position [t] in 0..1. */
    fun onMorphUpdate(a: DeckMorphSnapshot, b: DeckMorphSnapshot, t: Float)

    /** Keeps what [deck] is playing (mid-morph, the nearer end) as a new offspring in the Garden; the saved preset file. */
    fun keep(deck: Deck): java.io.File
}

/** Largest per-frame step a turnaround may make up for (beyond it the wave is a flicker, not a glide). */
private const val MAX_TURNAROUND_STEP = 0.2f

class DeckMorphController(
    private val sourceProvider: () -> Any? = { null },
    private val paramsProvider: () -> List<ModulatableParameter>
) : RandDriver {
    /** True while the Rand trigger drives this morph, from the first [update] until [stop]. */
    @Volatile
    override var running: Boolean = false
        private set

    override var runStamp: Long = 0L
        private set

    /**
     * The Rand trigger went idle: the morph lets go, holds against it end, and its states are forgotten so the next
     * run starts from what is on screen then. Cheap to call every frame.
     */
    fun stop() {
        if (!running) return
        running = false
        heldCount = 0
        // The snapshot keys also cover parameters that left the list during the run (a bypassed FX slot).
        for (param in state0.parameters.keys) if (param.randDriver === this) param.randHoldState = RandHold.NONE
        for (param in paramsProvider()) if (param.randDriver === this) param.randHoldState = RandHold.NONE
        forgetStates()
    }

    private fun forgetStates() {
        state0.clear()
        state1.clear()
        isInitialized = false
    }

    /**
     * The deck was reset: a running morph carries on from the new values, a stopped one starts over when it next runs.
     * Holds end, except on [keepHolds], which the reset did not touch.
     */
    fun restart(keepHolds: Collection<ModulatableParameter> = emptyList()) {
        val params = paramsProvider()
        for (param in params) if (param !in keepHolds) param.randHoldState = RandHold.NONE
        if (running) initFrom(params, joinRun = false) else {
            forgetStates()
        }
    }

    /**
     * [param] joins this run: a hold taken before the run started ends, unless another morph that was already running
     * then still drives it.
     */
    private fun joinRun(param: ModulatableParameter) {
        if (param.randHoldState == RandHold.NONE || param.holdStamp > runStamp) return
        val other = param.randDriver
        if (other != null && other !== this && other.running && other.runStamp < param.holdStamp) return
        param.randHoldState = RandHold.NONE
    }

    /** Hands every held parameter back; each rejoins at the wave's next turn. */
    fun releaseHolds() {
        for (param in paramsProvider()) param.releaseToRand()
    }

    /**
     * Ends every hold at once for a load. The held value is dropped from both ends of the morph, so the next [update]
     * starts those parameters from what was loaded instead of writing the old value over it. [alsoIn] is another morph
     * over the same parameters (Rand All), which forgets the same ones. [keepHolds] are the parameters the load left
     * alone: a hand keeps those. Also prunes the states of replaced parameters.
     */
    fun dropHolds(alsoIn: DeckMorphController? = null, keepHolds: Collection<ModulatableParameter> = emptyList()) {
        val params = paramsProvider()
        for (param in params) {
            if (param.randHoldState == RandHold.NONE || param in keepHolds) continue
            param.randHoldState = RandHold.NONE
            forget(param)
            alsoIn?.forget(param)
        }
        prune(params)
    }

    private fun forget(param: ModulatableParameter) {
        state0.parameters.remove(param)
        state1.parameters.remove(param)
    }

    /** Drops snapshots of parameters no longer in [params], so loads do not pile up. Call at a turn or a load, not per frame. */
    private fun prune(params: List<ModulatableParameter>) {
        val live = HashSet(params)
        state0.parameters.keys.retainAll(live)
        state1.parameters.keys.retainAll(live)
    }

    /** How many parameters a hand holds, as of the last [update] (or [countHolds]). */
    var heldCount: Int = 0
        private set

    /** Recounts [heldCount] over [params], this morph's parameters, when a caller has the list at hand anyway. */
    internal fun countHolds(params: List<ModulatableParameter>) {
        var held = 0
        for (i in params.indices) if (params[i].randHold == RandHold.HELD) held++
        heldCount = held
    }

    private fun genome(): GenomeMorph? = sourceProvider() as? GenomeMorph

    /** How genome sources pick the next target (see [SamplerStrategy]); the default keeps the drift behaviour. */
    var strategy: SamplerStrategy = SamplerStrategy.MUTATE

    val state0 = DeckMorphSnapshot()
    val state1 = DeckMorphSnapshot()

    var latchTarget: BoundaryTarget = BoundaryTarget.READY_FOR_ONE
        private set

    var isInitialized: Boolean = false
        private set

    var hasPrevV: Boolean = false
        private set
    var prevV: Float = 0.5f
        private set

    /**
     * Resets previous tracking state (e.g. on full re-init or forceRandomize).
     */
    fun resetTracking() {
        hasPrevV = false
        prevV = 0.5f
        prevDelta = 0f
    }

    /** The last frame's step (v - previous v), so a turnaround just short of 0 or 1 can count as reaching it. */
    private var prevDelta: Float = 0f

    /**
     * Initializes state0 and state1 from current parameter values.
     */
    fun initFromCurrentState() {
        val params = paramsProvider()
        for (param in params) param.randHoldState = RandHold.NONE
        initFrom(params, joinRun = false)
    }

    /** [joinRun] ends the holds taken before this run started; without it the holds stay as they are. */
    private fun initFrom(params: List<ModulatableParameter>, joinRun: Boolean) {
        state0.clear()
        state1.clear()
        for (param in params) {
            if (joinRun) joinRun(param)
            val snap0 = ParameterSnapshot(param.baseValue)
            val snap1 = ParameterSnapshot(param.baseValue)
            for (mod in param.modulators) {
                val modSnap0 = ModulatorSnapshot().apply { copyFrom(mod) }
                val modSnap1 = ModulatorSnapshot().apply { copyFrom(mod) }
                snap0.modulators.add(modSnap0)
                snap1.modulators.add(modSnap1)
            }
            state0.parameters[param] = snap0
            state1.parameters[param] = snap1
        }
        latchTarget = BoundaryTarget.READY_FOR_ONE
        isInitialized = true
        resetTracking()
    }

    /**
     * Samples a randomized state into the target snapshot buffer using constrained bounds.
     */
    fun sampleNewState(
        target: DeckMorphSnapshot,
        random: kotlin.random.Random = llm.slop.liquidlsd.utils.DeterministicRandom.rng,
        fresh: Boolean = false,
        strategy: SamplerStrategy = this.strategy
    ) {
        val params = paramsProvider()
        for (param in params) {
            var paramSnap = target.parameters[param]
            if (paramSnap == null) {
                paramSnap = ParameterSnapshot()
                target.parameters[param] = paramSnap
            }

            // Randomize base value if enabled
            val newBase = if (param.randomizeBase && param.randHold != RandHold.HELD) {
                param.sampleBase(random)
            } else {
                param.baseValue
            }
            paramSnap.baseValue = newBase

            // Ensure modulator list size matches
            val modCount = param.modulators.size
            while (paramSnap.modulators.size < modCount) {
                paramSnap.modulators.add(ModulatorSnapshot())
            }
            while (paramSnap.modulators.size > modCount) {
                paramSnap.modulators.removeAt(paramSnap.modulators.size - 1)
            }

            // Randomize active modulator values
            for (i in 0 until modCount) {
                val mod = param.modulators[i]
                val modSnap = paramSnap.modulators[i]
                val randomized = mod.randomizeActiveValues(random, seqBipolar = param.minClamp < 0f)
                modSnap.copyFrom(randomized)
            }
        }
        // The state being left is the other snapshot.
        genome()?.sampleMorphTarget(if (target === state0) state1 else state0, target, random, strategy, fresh)
        // A genome source writes every parameter; a held one keeps the value under the hand.
        for (param in params) if (param.randHold == RandHold.HELD) target.parameters[param]?.baseValue = param.baseValue
    }

    /** [sampleNewState] at the wave's turn: parameters waiting to rejoin the morph do so with this target. */
    private fun sampleAtTurn(target: DeckMorphSnapshot) {
        sampleNewState(target)
        val params = paramsProvider()
        for (param in params) if (param.randHoldState == RandHold.RELEASING) param.randHoldState = RandHold.NONE
        prune(params)
    }

    /**
     * Applies continuous morphing based on normalized parameter value [v] in [0.0, 1.0].
     * Handles boundary crossing latch updates, unidirectional wrap-around rotation, and in-place interpolation.
     */
    fun update(vRaw: Float) {
        val v = vRaw.coerceIn(0f, 1f)
        if (!running) runStamp = RandSequence.next()
        running = true

        if (!isInitialized) {
            initFrom(paramsProvider(), joinRun = true)
            sampleNewState(state1)
            prevV = v
            hasPrevV = true
        }

        // Check for unidirectional wrap-around (e.g. Sawtooth ramp or beatPhase)
        if (hasPrevV) {
            val delta = v - prevV
            if (prevV >= 0.7f && v <= 0.3f && delta < -0.4f) {
                // Forward ramp wrap-around (e.g. 1.0 -> 0.0):
                // We reached state1 at the top of the ramp.
                // Promote state1 to become state0, and sample fresh target into state1.
                state0.copyFrom(state1)
                sampleAtTurn(state1)
                latchTarget = BoundaryTarget.READY_FOR_ONE
            } else if (prevV <= 0.3f && v >= 0.7f && delta > 0.4f) {
                // Reverse ramp wrap-around (e.g. 0.0 -> 1.0):
                // We reached state0 at the bottom of the ramp.
                // Promote state0 to become state1, and sample fresh target into state0.
                state1.copyFrom(state0)
                sampleAtTurn(state0)
                latchTarget = BoundaryTarget.READY_FOR_ZERO
            } else {
                // Standard bidirectional ping-pong boundary crossing state machine. A fast wave (a triangle of a beat
                // or two) moves several percent per frame, so the frame nearest its peak often lands short of 0.99 and
                // the morph would bounce between the same two states. A turnaround that came within about half a frame
                // step of the end counts as reaching it: sampled frames straddle the true peak, so the nearest one is
                // at most half a step short (0.6 allows for frame jitter; a hand on a knob moves too slowly to trip it).
                val tolerance = 0.6f * maxOf(abs(prevDelta), abs(delta)).coerceAtMost(MAX_TURNAROUND_STEP)
                val peakedNearOne = prevDelta > 0f && delta < 0f && prevV + tolerance >= 0.99f
                val troughedNearZero = prevDelta < 0f && delta > 0f && prevV - tolerance <= 0.01f
                if (latchTarget == BoundaryTarget.READY_FOR_ONE && (v >= 0.99f || peakedNearOne)) {
                    latchTarget = BoundaryTarget.READY_FOR_ZERO
                    sampleAtTurn(state0)
                } else if (latchTarget == BoundaryTarget.READY_FOR_ZERO && (v <= 0.01f || troughedNearZero)) {
                    latchTarget = BoundaryTarget.READY_FOR_ONE
                    sampleAtTurn(state1)
                }
            }
            // Wraps are jumps, not slopes: they must not read as a turnaround next frame.
            prevDelta = if (abs(delta) > 0.4f) 0f else if (delta != 0f) delta else prevDelta
        } else {
            if (latchTarget == BoundaryTarget.READY_FOR_ONE && v >= 0.99f) {
                latchTarget = BoundaryTarget.READY_FOR_ZERO
                sampleAtTurn(state0)
            } else if (latchTarget == BoundaryTarget.READY_FOR_ZERO && v <= 0.01f) {
                latchTarget = BoundaryTarget.READY_FOR_ONE
                sampleAtTurn(state1)
            }
        }

        prevV = v
        hasPrevV = true

        // Apply interpolation
        val genome = genome()
        val params = paramsProvider()
        var held = 0
        for (param in params) {
            var snap0 = state0.parameters[param]
            if (snap0 == null || state1.parameters[param] == null) joinRun(param)
            if (snap0 == null) {
                snap0 = ParameterSnapshot(param.baseValue)
                state0.parameters[param] = snap0
            }
            var snap1 = state1.parameters[param]
            if (snap1 == null) {
                snap1 = ParameterSnapshot(param.baseValue)
                state1.parameters[param] = snap1
            }

            // 1. Interpolate base value if enabled
            if (param.randomizeBase) param.randDriver = this else if (param.randDriver === this) param.randDriver = null
            if (param.randHold == RandHold.HELD) held++
            if (param.randomizeBase && param.randHold == RandHold.NONE) {
                val lerpedBase = when {
                    // A stepped parameter jumps at the midpoint instead of passing through every step in between.
                    param.isStepped || genome?.isDiscreteMorph(param) == true -> if (v < 0.5f) snap0.baseValue else snap1.baseValue
                    param.isAngle -> MorphMath.shortestPathLerpAngle(snap0.baseValue, snap1.baseValue, v)
                    param.meterType == MeterType.ENDLESS -> MorphMath.shortestPathLerpHue(snap0.baseValue, snap1.baseValue, v)
                    else -> MorphMath.lerp(snap0.baseValue, snap1.baseValue, v)
                }
                param.writeBase(lerpedBase)
            } else {
                // Randomization off, or a hand holds it: both ends follow the live value, so rejoining never jumps
                snap0.baseValue = param.baseValue
                snap1.baseValue = param.baseValue
            }

            // Ensure snapshot modulator lists match current modulators
            val modCount = param.modulators.size
            while (snap0.modulators.size < modCount) {
                val idx = snap0.modulators.size
                snap0.modulators.add(ModulatorSnapshot().apply { copyFrom(param.modulators[idx]) })
            }
            while (snap1.modulators.size < modCount) {
                val idx = snap1.modulators.size
                snap1.modulators.add(ModulatorSnapshot().apply { copyFrom(param.modulators[idx]) })
            }
            while (snap0.modulators.size > modCount) {
                snap0.modulators.removeAt(snap0.modulators.size - 1)
            }
            while (snap1.modulators.size > modCount) {
                snap1.modulators.removeAt(snap1.modulators.size - 1)
            }

            // 2. Interpolate modulator fields in-place for active randomized fields only
            for (i in 0 until modCount) {
                val mod = param.modulators[i]
                val m0 = snap0.modulators[i]
                val m1 = snap1.modulators[i]

                if (mod.rollsDepth) {
                    mod.depth = MorphMath.lerp(m0.depth, m1.depth, v)
                } else {
                    m0.depth = mod.depth
                    m1.depth = mod.depth
                }

                if (mod.randomizeSubdivision) {
                    mod.subdivision = MorphMath.lerp(m0.subdivision, m1.subdivision, v)
                } else {
                    m0.subdivision = mod.subdivision
                    m1.subdivision = mod.subdivision
                }

                if (mod.randomizePhaseOffset) {
                    mod.phaseOffset = MorphMath.lerp(m0.phaseOffset, m1.phaseOffset, v)
                } else {
                    m0.phaseOffset = mod.phaseOffset
                    m1.phaseOffset = mod.phaseOffset
                }

                if (mod.randomizeSlope) {
                    mod.slope = MorphMath.lerp(m0.slope, m1.slope, v)
                } else {
                    m0.slope = mod.slope
                    m1.slope = mod.slope
                }

                if (mod.randomizeMorph) {
                    mod.morph = MorphMath.lerp(m0.morph, m1.morph, v)
                } else {
                    m0.morph = mod.morph
                    m1.morph = mod.morph
                }

                if (mod.randomizeHold) {
                    mod.hold = MorphMath.lerp(m0.hold, m1.hold, v)
                } else {
                    m0.hold = mod.hold
                    m1.hold = mod.hold
                }

                if (mod.rollsDcOffset) {
                    mod.dcOffset = MorphMath.lerp(m0.dcOffset, m1.dcOffset, v)
                } else {
                    m0.dcOffset = mod.dcOffset
                    m1.dcOffset = mod.dcOffset
                }

                if (mod.randomizeModSubdivision) {
                    mod.modSubdivision = MorphMath.lerp(m0.modSubdivision, m1.modSubdivision, v)
                } else {
                    m0.modSubdivision = mod.modSubdivision
                    m1.modSubdivision = mod.modSubdivision
                }

                if (mod.randomizeModPhaseOffset) {
                    mod.modPhaseOffset = MorphMath.lerp(m0.modPhaseOffset, m1.modPhaseOffset, v)
                } else {
                    m0.modPhaseOffset = mod.modPhaseOffset
                    m1.modPhaseOffset = mod.modPhaseOffset
                }

                if (mod.randomizeModSlope) {
                    mod.modSlope = MorphMath.lerp(m0.modSlope, m1.modSlope, v)
                } else {
                    m0.modSlope = mod.modSlope
                    m1.modSlope = mod.modSlope
                }

                if (mod.randomizeModMorph) {
                    mod.modMorph = MorphMath.lerp(m0.modMorph, m1.modMorph, v)
                } else {
                    m0.modMorph = mod.modMorph
                    m1.modMorph = mod.modMorph
                }

                if (mod.randomizeModHold) {
                    mod.modHold = MorphMath.lerp(m0.modHold, m1.modHold, v)
                } else {
                    m0.modHold = mod.modHold
                    m1.modHold = mod.modHold
                }

                if (mod.randomizeGeneratorModDepth) {
                    mod.generatorModDepth = MorphMath.lerp(m0.generatorModDepth, m1.generatorModDepth, v)
                } else {
                    m0.generatorModDepth = mod.generatorModDepth
                    m1.generatorModDepth = mod.generatorModDepth
                }

                if (mod.randomizeAttackMs) {
                    mod.attackMs = MorphMath.lerp(m0.attackMs, m1.attackMs, v)
                } else {
                    m0.attackMs = mod.attackMs
                    m1.attackMs = mod.attackMs
                }

                if (mod.randomizeDecayMs) {
                    mod.decayMs = MorphMath.lerp(m0.decayMs, m1.decayMs, v)
                } else {
                    m0.decayMs = mod.decayMs
                    m1.decayMs = mod.decayMs
                }

                if (mod.randomizeSeqHold) {
                    mod.seqHold = MorphMath.lerp(m0.seqHold, m1.seqHold, v)
                } else {
                    m0.seqHold = mod.seqHold
                    m1.seqHold = mod.seqHold
                }

                if (mod.randomizeSeqSteps && m0.seqSteps.size == m1.seqSteps.size) {
                    mod.seqSteps = List(m0.seqSteps.size) { MorphMath.lerp(m0.seqSteps[it], m1.seqSteps[it], v) }
                } else if (!mod.randomizeSeqSteps) {
                    m0.seqSteps = mod.seqSteps
                    m1.seqSteps = mod.seqSteps
                }
            }
        }
        heldCount = held
        genome?.onMorphUpdate(state0, state1, v)
    }

    /**
     * Veto: throw away the state the morph is heading to and sample another one with the current strategy. The other
     * end stays, so the next cycle starts from where it was; the live blend jumps to the new target at the current
     * position (a deliberate skip, not a fade). No-op before the controller has been initialised.
     */
    fun vetoTarget(random: kotlin.random.Random = llm.slop.liquidlsd.utils.DeterministicRandom.rng) {
        if (!isInitialized) return
        sampleNewState(if (latchTarget == BoundaryTarget.READY_FOR_ONE) state1 else state0, random)
    }

    /**
     * Forces an immediate randomization roll (e.g. on manual UI trigger).
     */
    fun forceRandomize(random: kotlin.random.Random = llm.slop.liquidlsd.utils.DeterministicRandom.rng) {
        // A is a brand-new genome (a random one unless the strategy draws from the Garden); B follows the strategy
        // The die rolls everything, held or not.
        for (param in paramsProvider()) param.randHoldState = RandHold.NONE
        val startStrategy = if (strategy == SamplerStrategy.POOL || strategy == SamplerStrategy.BREED) strategy else SamplerStrategy.RANDOM
        sampleNewState(state0, random, fresh = true, strategy = startStrategy)
        sampleNewState(state1, random)
        latchTarget = BoundaryTarget.READY_FOR_ONE
        // Rolled while stopped, these states would be stale by the time a run starts.
        isInitialized = running
        resetTracking()
        val params = paramsProvider()
        for (param in params) {
            val snap0 = state0.parameters[param] ?: continue
            val snap1 = state1.parameters[param]
            if (param.randomizeBase) {
                param.writeBase(snap0.baseValue)
            } else {
                snap0.baseValue = param.baseValue
                snap1?.baseValue = param.baseValue
            }
            val minModCount = minOf(snap0.modulators.size, param.modulators.size)
            for (i in 0 until minModCount) {
                val mod = param.modulators[i]
                val m0 = snap0.modulators[i]
                val m1 = snap1?.modulators?.getOrNull(i)

                if (mod.rollsDepth) mod.depth = m0.depth else { m0.depth = mod.depth; m1?.depth = mod.depth }
                if (mod.randomizeSubdivision) mod.subdivision = m0.subdivision else { m0.subdivision = mod.subdivision; m1?.subdivision = mod.subdivision }
                if (mod.randomizePhaseOffset) mod.phaseOffset = m0.phaseOffset else { m0.phaseOffset = mod.phaseOffset; m1?.phaseOffset = mod.phaseOffset }
                if (mod.randomizeSlope) mod.slope = m0.slope else { m0.slope = mod.slope; m1?.slope = mod.slope }
                if (mod.randomizeMorph) mod.morph = m0.morph else { m0.morph = mod.morph; m1?.morph = mod.morph }
                if (mod.randomizeHold) mod.hold = m0.hold else { m0.hold = mod.hold; m1?.hold = mod.hold }
                if (mod.rollsDcOffset) mod.dcOffset = m0.dcOffset else { m0.dcOffset = mod.dcOffset; m1?.dcOffset = mod.dcOffset }
                if (mod.randomizeModSubdivision) mod.modSubdivision = m0.modSubdivision else { m0.modSubdivision = mod.modSubdivision; m1?.modSubdivision = mod.modSubdivision }
                if (mod.randomizeModPhaseOffset) mod.modPhaseOffset = m0.modPhaseOffset else { m0.modPhaseOffset = mod.modPhaseOffset; m1?.modPhaseOffset = mod.modPhaseOffset }
                if (mod.randomizeModSlope) mod.modSlope = m0.modSlope else { m0.modSlope = mod.modSlope; m1?.modSlope = mod.modSlope }
                if (mod.randomizeModMorph) mod.modMorph = m0.modMorph else { m0.modMorph = mod.modMorph; m1?.modMorph = mod.modMorph }
                if (mod.randomizeModHold) mod.modHold = m0.modHold else { m0.modHold = mod.modHold; m1?.modHold = mod.modHold }
                if (mod.randomizeGeneratorModDepth) mod.generatorModDepth = m0.generatorModDepth else { m0.generatorModDepth = mod.generatorModDepth; m1?.generatorModDepth = mod.generatorModDepth }
                if (mod.randomizeAttackMs) mod.attackMs = m0.attackMs else { m0.attackMs = mod.attackMs; m1?.attackMs = mod.attackMs }
                if (mod.randomizeDecayMs) mod.decayMs = m0.decayMs else { m0.decayMs = mod.decayMs; m1?.decayMs = mod.decayMs }
                if (mod.randomizeSeqHold) mod.seqHold = m0.seqHold else { m0.seqHold = mod.seqHold; m1?.seqHold = mod.seqHold }
                if (mod.randomizeSeqSteps) mod.seqSteps = m0.seqSteps else { m0.seqSteps = mod.seqSteps; m1?.seqSteps = mod.seqSteps }
            }
        }
    }
}
