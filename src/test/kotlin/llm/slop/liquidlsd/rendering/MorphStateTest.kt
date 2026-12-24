package llm.slop.liquidlsd.rendering

import llm.slop.liquidlsd.parameters.CvModulator
import llm.slop.liquidlsd.parameters.RandHold
import llm.slop.liquidlsd.parameters.RollSpace
import llm.slop.liquidlsd.parameters.MeterType
import llm.slop.liquidlsd.parameters.ModulatableParameter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MorphStateTest {

    @Test
    fun testShortestPathLerpAngle() {
        val pi = PI.toFloat()
        // Crossing the -PI / PI wrap
        val a = pi - 0.1f
        val b = -pi + 0.1f
        // The midpoint should be near PI / -PI
        val mid = MorphMath.shortestPathLerpAngle(a, b, 0.5f)
        assertTrue(abs(abs(mid) - pi) < 0.01f, "Expected midpoint near PI boundary but got $mid")

        // Standard lerp within [-PI, PI]
        val midStd = MorphMath.shortestPathLerpAngle(0f, 1f, 0.5f)
        assertEquals(0.5f, midStd, 0.0001f)
    }

    @Test
    fun testShortestPathLerpHue() {
        // Crossing 0 / 1 wrap
        val a = 0.9f
        val b = 0.1f
        val mid = MorphMath.shortestPathLerpHue(a, b, 0.5f)
        assertEquals(0.0f, mid, 0.0001f)

        // Standard hue lerp
        val midStd = MorphMath.shortestPathLerpHue(0.2f, 0.6f, 0.5f)
        assertEquals(0.4f, midStd, 0.0001f)
    }

    @Test
    fun testDeckMorphControllerInterpolation() {
        val param = ModulatableParameter(baseValue = 0.2f, minClamp = 0f, maxClamp = 1f, randomizeBase = true).apply {
            baseMin = 0.0f
            baseMax = 1.0f
        }
        val mod = CvModulator(
            sourceId = "lfo",
            depth = 0.3f,
            subdivision = 1.0f,
            rollSpace = RollSpace.BASE_AMOUNT,
            randomizeDepth = true,
            depthMin = 0.0f,
            depthMax = 1.0f
        )
        param.modulators.add(mod)

        val controller = DeckMorphController { listOf(param) }
        controller.initFromCurrentState()

        // Set explicit state values for verification
        val s0 = controller.state0.parameters[param]!!
        val s1 = controller.state1.parameters[param]!!
        s0.baseValue = 0.1f
        s0.modulators[0].depth = 0.2f
        s1.baseValue = 0.9f
        s1.modulators[0].depth = 0.8f

        // Evaluate at V = 0.0
        controller.update(0.0f)
        assertEquals(0.1f, param.baseValue, 0.0001f)
        assertEquals(0.2f, param.modulators[0].depth, 0.0001f)

        // Evaluate at V = 0.5
        controller.update(0.5f)
        assertEquals(0.5f, param.baseValue, 0.0001f)
        assertEquals(0.5f, param.modulators[0].depth, 0.0001f)

        // Evaluate at V = 1.0
        controller.update(1.0f)
        assertEquals(0.9f, param.baseValue, 0.0001f)
        assertEquals(0.8f, param.modulators[0].depth, 0.0001f)
    }

    @Test
    fun testFlipFlopBoundaryLatchingAndHysteresis() {
        val param = ModulatableParameter(baseValue = 0.5f, minClamp = 0f, maxClamp = 1f, randomizeBase = true).apply {
            baseMin = 0.0f
            baseMax = 1.0f
        }
        val controller = DeckMorphController { listOf(param) }
        controller.initFromCurrentState()

        assertEquals(BoundaryTarget.READY_FOR_ONE, controller.latchTarget)

        // Ascend to 0.99
        controller.update(0.995f)
        assertEquals(BoundaryTarget.READY_FOR_ZERO, controller.latchTarget)

        val s0ValAfterOne = controller.state0.parameters[param]!!.baseValue

        // Jitter near 1.0 should not re-roll state0 again
        controller.update(1.0f)
        controller.update(0.995f)
        assertEquals(BoundaryTarget.READY_FOR_ZERO, controller.latchTarget)
        assertEquals(s0ValAfterOne, controller.state0.parameters[param]!!.baseValue)

        // Descend to 0.01
        controller.update(0.005f)
        assertEquals(BoundaryTarget.READY_FOR_ONE, controller.latchTarget)

        val s1ValAfterZero = controller.state1.parameters[param]!!.baseValue

        // Jitter near 0.0 should not re-roll state1 again
        controller.update(0.0f)
        controller.update(0.005f)
        assertEquals(BoundaryTarget.READY_FOR_ONE, controller.latchTarget)
        assertEquals(s1ValAfterZero, controller.state1.parameters[param]!!.baseValue)
    }

    @Test
    fun fastTriangleAdvancesEvenWhenNoFrameHitsTheEnds() {
        // A triangle moving 1/16 per frame whose frames straddle the true ends, so the nearest ones are 0.969 and 0.031:
        // every half cycle must still pick a new state, A>B>C>D, not A>B>A>B.
        val param = ModulatableParameter(baseValue = 0.5f, minClamp = 0f, maxClamp = 1f, randomizeBase = true).apply {
            baseMin = 0.0f
            baseMax = 1.0f
        }
        val controller = DeckMorphController { listOf(param) }
        controller.initFromCurrentState()
        val up = (0..15).map { 0.03125f + it * 0.0625f }
        val cycle = up + up.reversed()
        var flips = 0
        var last = controller.latchTarget
        repeat(3) {
            for (v in cycle) {
                controller.update(v)
                if (controller.latchTarget != last) { flips++; last = controller.latchTarget }
            }
        }
        assertEquals(5, flips) // up, down, up, down, up (the third cycle's last trough comes on the next frame)
    }

    @Test
    fun slowKnobTurnBackBelowTheTopDoesNotAdvance() {
        val param = ModulatableParameter(baseValue = 0.5f, minClamp = 0f, maxClamp = 1f, randomizeBase = true).apply {
            baseMin = 0.0f
            baseMax = 1.0f
        }
        val controller = DeckMorphController { listOf(param) }
        controller.initFromCurrentState()
        for (v in listOf(0.5f, 0.7f, 0.9f, 0.95f, 0.9f, 0.6f)) controller.update(v)
        assertEquals(BoundaryTarget.READY_FOR_ONE, controller.latchTarget)
    }

    @Test
    fun testDeckMorphControllerRespectsRandomizeBaseDisabled() {
        val param = ModulatableParameter(baseValue = 0.35f, minClamp = 0f, maxClamp = 1f, randomizeBase = false)
        val controller = DeckMorphController { listOf(param) }
        controller.initFromCurrentState()

        // Explicitly set divergent state snapshots (simulating a previous roll)
        val s0 = controller.state0.parameters[param]!!
        val s1 = controller.state1.parameters[param]!!
        s0.baseValue = 0.1f
        s1.baseValue = 0.9f

        // When randomizeBase is false, update(v) must NOT overwrite param.baseValue
        controller.update(0.0f)
        assertEquals(0.35f, param.baseValue, 0.0001f)
        assertEquals(0.35f, s0.baseValue, 0.0001f)

        controller.update(0.5f)
        assertEquals(0.35f, param.baseValue, 0.0001f)

        controller.update(1.0f)
        assertEquals(0.35f, param.baseValue, 0.0001f)
        assertEquals(0.35f, s1.baseValue, 0.0001f)

        // User edits base value via slider: subsequent updates must preserve it
        param.baseValue = 0.72f
        controller.update(0.3f)
        assertEquals(0.72f, param.baseValue, 0.0001f)
        assertEquals(0.72f, controller.state0.parameters[param]!!.baseValue, 0.0001f)
        assertEquals(0.72f, controller.state1.parameters[param]!!.baseValue, 0.0001f)
    }

    @Test
    fun testDeckMorphControllerDisablingRandomizeMidMorph() {
        val param = ModulatableParameter(baseValue = 0.5f, minClamp = 0f, maxClamp = 1f, randomizeBase = true)
        val controller = DeckMorphController { listOf(param) }
        controller.initFromCurrentState()

        val s0 = controller.state0.parameters[param]!!
        val s1 = controller.state1.parameters[param]!!
        s0.baseValue = 0.2f
        s1.baseValue = 0.8f

        // Actively morphing while randomizeBase is true
        controller.update(0.5f)
        assertEquals(0.5f, param.baseValue, 0.0001f)

        // User toggles off randomization mid-morph in UI
        param.randomizeBase = false

        // Now updates to v must freeze the parameter at current value rather than morphing to 0.2 or 0.8
        controller.update(0.0f)
        assertEquals(0.5f, param.baseValue, 0.0001f)

        controller.update(1.0f)
        assertEquals(0.5f, param.baseValue, 0.0001f)

        // User adjusts slider to 0.42f
        param.baseValue = 0.42f
        controller.update(0.25f)
        assertEquals(0.42f, param.baseValue, 0.0001f)
    }

    @Test
    fun testDeckMorphControllerRespectsModulatorRandomizeFlags() {
        val param = ModulatableParameter(baseValue = 0.5f, minClamp = 0f, maxClamp = 1f, randomizeBase = true)
        val mod = CvModulator(
            sourceId = "lfo",
            depth = 0.4f,
            subdivision = 2.0f,
            slope = 0.5f,
            rollSpace = RollSpace.BASE_AMOUNT,
            randomizeDepth = true,
            randomizeSubdivision = false,
            randomizeSlope = false
        )
        param.modulators.add(mod)

        val controller = DeckMorphController { listOf(param) }
        controller.initFromCurrentState()

        val s0 = controller.state0.parameters[param]!!.modulators[0]
        val s1 = controller.state1.parameters[param]!!.modulators[0]
        s0.depth = 0.1f
        s0.subdivision = 8.0f // Stale/divergent value
        s0.slope = 0.1f
        s1.depth = 0.9f
        s1.subdivision = 16.0f // Stale/divergent value
        s1.slope = 0.9f

        controller.update(0.5f)

        // depth is randomized -> interpolated
        assertEquals(0.5f, mod.depth, 0.0001f)

        // subdivision and slope are NOT randomized -> preserved and snapshots synced
        assertEquals(2.0f, mod.subdivision, 0.0001f)
        assertEquals(0.5f, mod.slope, 0.0001f)
        assertEquals(2.0f, s0.subdivision, 0.0001f)
        assertEquals(2.0f, s1.subdivision, 0.0001f)
        assertEquals(0.5f, s0.slope, 0.0001f)
        assertEquals(0.5f, s1.slope, 0.0001f)
    }

    @Test
    fun testDeckMorphControllerUnidirectionalRampWrapAround() {
        val param = ModulatableParameter(baseValue = 0.2f, minClamp = 0f, maxClamp = 1f, randomizeBase = true).apply {
            baseMin = 0.0f
            baseMax = 1.0f
        }
        val controller = DeckMorphController { listOf(param) }
        controller.initFromCurrentState()

        val s0 = controller.state0.parameters[param]!!
        val s1 = controller.state1.parameters[param]!!
        s0.baseValue = 0.2f
        s1.baseValue = 0.8f

        // Ramp ascends: 0.0 -> 0.5 -> 0.99 -> 1.0
        controller.update(0.0f)
        assertEquals(0.2f, param.baseValue, 0.0001f)

        controller.update(0.5f)
        assertEquals(0.5f, param.baseValue, 0.0001f)

        controller.update(1.0f)
        assertEquals(0.8f, param.baseValue, 0.0001f)

        // Sawtooth drop from 1.0 to 0.0:
        // Must rotate state1 into state0, roll new state1, and evaluate at v = 0.0 to 0.8f (ZERO JUMP!)
        controller.update(0.0f)

        assertEquals(0.8f, controller.state0.parameters[param]!!.baseValue, 0.0001f)
        assertEquals(0.8f, param.baseValue, 0.0001f, "Expected seamless continuity at ramp reset without jump cut")

        // New target state1 has been sampled
        val nextTarget = controller.state1.parameters[param]!!.baseValue

        // Ramp climbs again towards the new target
        controller.update(0.5f)
        val expectedMid = 0.8f + (nextTarget - 0.8f) * 0.5f
        assertEquals(expectedMid, param.baseValue, 0.0001f)

        controller.update(1.0f)
        assertEquals(nextTarget, param.baseValue, 0.0001f)
    }

    @Test
    fun testDeckMorphControllerUnidirectionalRampDownWrapAround() {
        val param = ModulatableParameter(baseValue = 0.8f, minClamp = 0f, maxClamp = 1f, randomizeBase = true).apply {
            baseMin = 0.0f
            baseMax = 1.0f
        }
        val controller = DeckMorphController { listOf(param) }
        controller.initFromCurrentState()

        // Initialize and reach 1.0 so latchTarget is READY_FOR_ZERO for descent
        controller.update(1.0f)

        val s0 = controller.state0.parameters[param]!!
        val s1 = controller.state1.parameters[param]!!
        s0.baseValue = 0.2f
        s1.baseValue = 0.8f

        // Inverted ramp descends: 0.98 -> 0.5 -> 0.0
        controller.update(0.98f)
        assertEquals(0.8f * 0.98f + 0.2f * 0.02f, param.baseValue, 0.001f)

        controller.update(0.5f)
        assertEquals(0.5f, param.baseValue, 0.0001f)

        controller.update(0.0f)
        assertEquals(0.2f, param.baseValue, 0.0001f)

        // Ramp down wraps from 0.0 to 1.0:
        // Must rotate state0 into state1, roll new state0, and evaluate at v = 1.0 to 0.2f (ZERO JUMP!)
        controller.update(1.0f)

        assertEquals(0.2f, controller.state1.parameters[param]!!.baseValue, 0.0001f)
        assertEquals(0.2f, param.baseValue, 0.0001f, "Expected seamless continuity at reverse ramp reset without jump cut")
    }

    @Test
    fun vetoResamplesOnlyTheTargetEnd() {
        val p = ModulatableParameter(0.5f, randomizeBase = true).apply { baseMin = 0f; baseMax = 1f }
        val c = DeckMorphController { listOf(p) }
        c.vetoTarget()   // before initialisation: nothing happens, no crash
        c.update(0.2f)
        val a0 = c.state0.parameters[p]!!.baseValue
        val b0 = c.state1.parameters[p]!!.baseValue
        c.vetoTarget(kotlin.random.Random(1))
        assertEquals(a0, c.state0.parameters[p]!!.baseValue)   // heading to state1: state0 stays
        assertTrue(c.state1.parameters[p]!!.baseValue != b0)
        // after the top boundary the target is state0
        c.update(1.0f)
        val a1 = c.state0.parameters[p]!!.baseValue; val b1 = c.state1.parameters[p]!!.baseValue
        c.vetoTarget(kotlin.random.Random(2))
        assertEquals(b1, c.state1.parameters[p]!!.baseValue)
        assertTrue(c.state0.parameters[p]!!.baseValue != a1)
    }

    @Test
    fun steppedBaseDrawsEveryStepEvenly() {
        val param = ModulatableParameter(baseValue = 0f, minClamp = 0f, maxClamp = 3f, randomizeBase = true, steps = 4).apply {
            baseMin = 0f
            baseMax = 3f
        }
        val random = kotlin.random.Random(7)
        val counts = IntArray(4)
        repeat(4000) { counts[param.sampleBase(random).toInt()]++ }
        counts.forEach { assertTrue(it in 850..1150, "uneven steps: ${counts.toList()}") }
        // A range that reaches only some steps draws only those, as whole steps.
        param.baseMin = 0.6f
        param.baseMax = 2.2f
        repeat(200) { assertTrue(param.sampleBase(random) in setOf(1f, 2f)) }
    }

    @Test
    fun steppedBaseJumpsAtTheMidpointInsteadOfPassingThroughSteps() {
        val param = ModulatableParameter(baseValue = 0f, minClamp = 0f, maxClamp = 4f, randomizeBase = true, steps = 5).apply {
            baseMin = 0f
            baseMax = 4f
        }
        val controller = DeckMorphController { listOf(param) }
        controller.initFromCurrentState()
        controller.state0.parameters[param]!!.baseValue = 0f
        controller.state1.parameters[param]!!.baseValue = 4f
        controller.update(0.3f)
        assertEquals(0f, param.baseValue)
        controller.update(0.45f)
        assertEquals(0f, param.baseValue)
        controller.update(0.6f)
        assertEquals(4f, param.baseValue)
    }

    @Test
    fun randomizeWritesThroughTheDrivingKnob() {
        val param = ModulatableParameter(baseValue = 0.5f, minClamp = 0f, maxClamp = 1f, randomizeBase = true).apply {
            baseMin = 0.2f
            baseMax = 0.4f
        }
        var knob = 0.5f
        param.baseDriver = llm.slop.liquidlsd.parameters.BaseDriver { p, v -> knob = v; p.baseValue = v }
        param.randomizeBaseValue(kotlin.random.Random(3))
        assertTrue(param.baseValue in 0.2f..0.4f)
        assertEquals(param.baseValue, knob)

        val controller = DeckMorphController { listOf(param) }
        controller.forceRandomize(kotlin.random.Random(4))
        assertEquals(param.baseValue, knob)
        controller.update(0.5f)
        assertEquals(param.baseValue, knob)
    }

    // --- Holding a parameter out of the Rand morph ---

    private fun ranged(base: Float = 0.5f) = ModulatableParameter(baseValue = base, randomizeBase = true).apply { baseMin = 0f; baseMax = 1f }

    /** A slow triangle between 0 and 1, [frames] steps from [from]. */
    private fun wave(frame: Int, period: Int = 200): Float = (frame % period).let { if (it < period / 2) it * 2f / period else 2f - it * 2f / period }

    @Test
    fun aHeldParameterKeepsItsValueAcrossTurnsWhileOthersMove() {
        val held = ranged(); val free = ranged()
        val c = DeckMorphController { listOf(held, free) }
        for (f in 0..30) c.update(wave(f))
        held.setBaseByHand(0.77f)
        c.update(wave(30))
        assertEquals(1, c.heldCount)
        val before = free.baseValue
        var moved = 0f
        for (f in 31..700) {
            c.update(wave(f))
            assertEquals(0.77f, held.baseValue)
            moved = maxOf(moved, abs(free.baseValue - before))
        }
        assertTrue(moved > 0.01f, "the free parameter should keep morphing")
    }

    @Test
    fun aReleasedParameterStaysPutUntilTheTurnThenGlidesWithoutAJump() {
        val p = ranged()
        val c = DeckMorphController { listOf(p) }
        for (f in 0..30) c.update(wave(f))
        p.setBaseByHand(0.77f)
        c.update(wave(31))
        p.releaseToRand()
        for (f in 32..98) { c.update(wave(f)); assertEquals(0.77f, p.baseValue) }
        assertEquals(RandHold.RELEASING, p.randHold)
        var last = p.baseValue
        var travelled = 0f
        for (f in 99..199) {
            c.update(wave(f))
            assertTrue(abs(p.baseValue - last) < 0.05f, "jumped from $last to ${p.baseValue} at frame $f")
            travelled += abs(p.baseValue - last)
            last = p.baseValue
        }
        assertEquals(RandHold.NONE, p.randHold)
        assertTrue(travelled > 0.001f, "it should be morphing again")
    }

    @Test
    fun noHoldWithoutARunningMorphAndStoppingEndsHolds() {
        val p = ranged()
        val c = DeckMorphController { listOf(p) }
        p.setBaseByHand(0.3f)
        assertEquals(RandHold.NONE, p.randHold)
        c.update(0.2f)
        p.setBaseByHand(0.3f)
        assertEquals(RandHold.HELD, p.randHold)
        c.stop()
        assertEquals(RandHold.NONE, p.randHold)
        c.update(0.2f)
        assertEquals(RandHold.NONE, p.randHold, "a restarted Rand must not bring the hold back")
    }

    @Test
    fun theDieRollsAHeldParameterAndClearsTheHold() {
        val p = ranged()
        val c = DeckMorphController { listOf(p) }
        c.update(0.2f)
        p.setBaseByHand(0.77f)
        p.baseMin = 0.1f; p.baseMax = 0.2f
        c.forceRandomize()
        assertTrue(p.baseValue in 0.1f..0.2f)
        assertEquals(RandHold.NONE, p.randHold)
    }

    @Test
    fun aLoadDropsTheHoldAndKeepsTheLoadedValue() {
        val p = ranged()
        val c = DeckMorphController { listOf(p) }
        c.update(0.2f)
        p.setBaseByHand(0.77f)
        c.update(0.21f)
        p.baseValue = 0.1f // what the preset brings
        c.dropHolds()
        c.update(0.22f)
        assertEquals(RandHold.NONE, p.randHold)
        assertEquals(0.1f, p.baseValue, 0.0001f)
    }

    @Test
    fun aParameterWithoutARandomRangeIsNeverHeld() {
        val p = ModulatableParameter(baseValue = 0.5f)
        DeckMorphController { listOf(p) }.update(0.2f)
        p.setBaseByHand(0.3f)
        assertEquals(RandHold.NONE, p.randHold)
    }

    @Test
    fun aByHandSetKeepsARandomRange() {
        val p = ranged()
        p.setByHand(0.3f)
        assertEquals(0.3f, p.baseValue)
        assertEquals(0f, p.baseMin)
        assertEquals(1f, p.baseMax)
        val plain = ModulatableParameter(0.5f)
        plain.setByHand(0.3f)
        assertEquals(0.3f, plain.baseMin)
        assertEquals(0.3f, plain.baseMax)
    }

    @Test
    fun aHoldDoesNotComeBackOnAParameterThatWasOutOfTheListWhenRandStopped() {
        for (turnWhileOut in listOf(false, true)) {
            val p = ranged(); val other = ranged()
            val list = mutableListOf(p, other)
            val c = DeckMorphController { list }
            c.update(0.2f)
            p.setBaseByHand(0.77f)
            c.update(0.2f)
            list.remove(p) // a bypassed FX slot
            if (turnWhileOut) c.update(1.0f) // prunes its snapshot
            c.stop()
            c.update(0.2f)
            list.add(p)
            c.update(0.21f)
            assertEquals(RandHold.NONE, p.randHold, "turnWhileOut=$turnWhileOut")
        }
    }

    @Test
    fun aHoldDoesNotComeBackAfterRandomizeWasOffWhenRandStopped() {
        val p = ranged()
        val c = DeckMorphController { listOf(p) }
        c.update(0.2f)
        p.setBaseByHand(0.77f)
        p.randomizeBase = false
        c.update(0.21f)
        c.stop()
        p.randomizeBase = true
        c.update(0.2f)
        assertEquals(RandHold.NONE, p.randHold)
    }

    @Test
    fun aHoldSurvivesAnotherMorphStartingAndTheFirstStopping() {
        val p = ranged()
        val deck = DeckMorphController { listOf(p) }
        val all = DeckMorphController { listOf(p) }
        all.update(0.2f); all.stop() // an earlier run of All
        deck.update(0.2f)
        p.setBaseByHand(0.77f)
        deck.update(0.21f)
        all.update(0.2f)
        assertEquals(RandHold.HELD, p.randHold)
        assertEquals(0.77f, p.baseValue)
        deck.stop(); all.update(0.21f) // Mixer stops the deck morph instead of updating it
        assertEquals(RandHold.HELD, p.randHold)
    }

    @Test
    fun aRestartedRandBeginsFromTheCurrentValues() {
        val p = ranged()
        val c = DeckMorphController { listOf(p) }
        c.update(0.2f)
        c.state1.parameters[p]!!.baseValue = 0.9f
        c.stop()
        p.baseValue = 0.1f // edited while Rand was off
        c.update(0f)
        assertEquals(0.1f, p.baseValue, 0.0001f)

        c.stop()
        c.forceRandomize(kotlin.random.Random(1)) // a die while off, then another edit
        p.baseValue = 0.33f
        c.update(0f)
        assertEquals(0.33f, p.baseValue, 0.0001f)
    }

    @Test
    fun replacedParametersLeaveTheSnapshotsAtATurnAndAtALoad() {
        val kept = ranged()
        val list = mutableListOf(kept, ranged())
        val c = DeckMorphController { list }
        c.update(0.2f)
        list[1] = ranged()
        c.update(1.0f)
        assertEquals(list.toSet(), c.state0.parameters.keys)
        assertEquals(list.toSet(), c.state1.parameters.keys)
        list[1] = ranged()
        c.dropHolds()
        assertTrue(c.state0.parameters.keys.all { it in list })
        assertTrue(c.state1.parameters.keys.all { it in list })
    }

    @Test
    fun aBypassedParameterReturnsWithoutAJump() {
        val p = ranged(); val other = ranged()
        val list = mutableListOf(p, other)
        val c = DeckMorphController { list }
        c.update(0.3f)
        list.remove(p)
        c.update(1.0f) // turn: p is pruned
        val left = p.baseValue
        list.add(p)
        c.update(0.98f)
        assertEquals(left, p.baseValue, 0.0001f)
    }

    @Test
    fun aLoadOrResetKeepsTheHoldsItDoesNotTouch() {
        val source = ranged(); val fx = ranged()
        val c = DeckMorphController { listOf(source, fx) }
        c.update(0.2f)
        source.setBaseByHand(0.77f); fx.setBaseByHand(0.66f)
        c.dropHolds(keepHolds = listOf(fx))
        assertEquals(RandHold.NONE, source.randHold)
        assertEquals(RandHold.HELD, fx.randHold)
        source.setBaseByHand(0.77f)
        c.restart(keepHolds = listOf(fx))
        assertEquals(RandHold.NONE, source.randHold)
        assertEquals(RandHold.HELD, fx.randHold)
        for (v in listOf(0.5f, 1f, 0.5f, 0f)) c.update(v)
        assertEquals(0.66f, fx.baseValue, "the effect stays under the hand for whole waves")
    }

    @Test
    fun aDeckDropsOnlyTheHoldsOnWhatChanged() {
        fun heldAfter(source: Boolean, fx: Boolean): List<Boolean> {
            val knob = ranged(); val zoom = ranged(); val effect = ranged()
            val all = listOf(knob, effect, zoom)
            val morph = DeckMorphController { all }
            val randAll = DeckMorphController { all }
            val deck = io.mockk.mockk<Deck>()
            io.mockk.every { deck.morphController } returns morph
            io.mockk.every { deck.getAllRandomizableParameters() } returns all
            io.mockk.every { deck.fxRandomizableParameters() } returns listOf(effect)
            io.mockk.every { deck.dropHolds(any(), any(), any()) } answers { callOriginal() }
            morph.update(0.2f)
            all.forEach { it.setBaseByHand(0.7f) }
            deck.dropHolds(source, fx, randAll)
            return all.map { it.randHold == RandHold.HELD }
        }
        assertEquals(listOf(false, true, false), heldAfter(source = true, fx = false), "a preset keeps the effect's hold")
        assertEquals(listOf(true, false, true), heldAfter(source = false, fx = true), "an FX copy keeps the source's")
        assertEquals(listOf(false, false, false), heldAfter(source = true, fx = true))
    }

    @Test
    fun aLoadAlsoForgetsTheHeldParametersInRandAll() {
        val zoom = ranged(); val otherDeck = ranged()
        val deck = DeckMorphController { listOf(zoom) }
        val all = DeckMorphController { listOf(zoom, otherDeck) }
        all.update(0.2f)
        zoom.setBaseByHand(0.77f)
        otherDeck.setBaseByHand(0.66f)
        all.update(0.21f)
        zoom.baseValue = 0.1f // what the preset brings
        deck.dropHolds(all)
        all.update(0.22f)
        assertEquals(0.1f, zoom.baseValue, 0.0001f)
        assertEquals(RandHold.HELD, otherDeck.randHold, "another deck keeps its holds")
        assertEquals(0.66f, otherDeck.baseValue)
    }
}
