package llm.slop.liquidlsd.macro

import llm.slop.liquidlsd.parameters.CvModulator
import llm.slop.liquidlsd.parameters.ModulatableParameter
import llm.slop.liquidlsd.parameters.ModulatorPropertyAccessor
import llm.slop.liquidlsd.parameters.ParameterResolver
import llm.slop.liquidlsd.parameters.RandHold
import mu.KotlinLogging
import llm.slop.liquidlsd.rendering.Deck
import llm.slop.liquidlsd.rendering.FxChain
import llm.slop.liquidlsd.rendering.Mixer

/**
 * Runs the Macro Controls evaluation pipeline once per frame, prior to any deck's
 * update()/evaluate() (see proposal §3.2). Mirrors the resolved-binding-cache pattern used by
 * [llm.slop.liquidlsd.midi.MidiMappingManager] (see its `resolvedBindings`/`bindingsDirty`,
 * `rebuildResolvedBindings()`, and `update()`): bindings are re-resolved against live
 * [ModulatableParameter]/[CvModulator] instances only when dirty, and the hot per-frame loop
 * walks a plain `Array` with an indexed for-loop to stay allocation-free.
 *
 * Holds one [MacroBank] per scope, keyed by a canonical bank id. The canonical ids
 * ([CANONICAL_BANK_IDS]) are always-resident banks that the Perform view's 4×4 Matrix (rows,
 * Edit-row macro strips) and the hardware controller read and write directly. [GLOBAL] is the one bank not scoped to a deck or
 * section: its knobs may bind to any parameter. Registration and persistence is handled entirely by
 * [llm.slop.liquidlsd.presets.SessionSerializer]. Other keys are still supported generically for
 * anything that registers its own bank.
 */
object MacroEngine {
    private val logger = KotlinLogging.logger {}
    private val lock = Any()

    const val DECK_A = "deckA"
    const val DECK_B = "deckB"
    const val DECK_BG = "deckBG"
    const val DECK_PV = "deckPV"
    const val DECK_A_FX = "deckA_fx"
    const val DECK_B_FX = "deckB_fx"
    const val DECK_BG_FX = "deckBG_fx"
    const val DECK_PV_FX = "deckPV_fx"
    const val TRANS = "masterTransition"
    const val MASTER = "master"
    // MASTER_FX is the Master FX chain's row, auto-bound by FxMacroSync to "Master/FX/..." exactly like
    // the deck FX banks.
    const val MASTER_FX = "masterFx"
    // GLOBAL: free, non-section-scoped knobs (see MacroLearnState.sectionFor) -- one knob can drive
    // parameters on several decks at once. Currently 0 knobs: the Clock row's 4 knobs were removed for v1.0
    // and a configurable "global knobs" row is planned for v1.1. The bank stays registered so that work (and
    // old sessions/OSC/MIDI mappings, which just find no knobs) needs no migration.
    const val GLOBAL = "global"

    /** The always-resident per-deck/mixer/FX-bank bank ids, in display order. */
    val CANONICAL_BANK_IDS = listOf(
        DECK_A, DECK_B, DECK_BG, DECK_PV,
        DECK_A_FX, DECK_B_FX, DECK_BG_FX, DECK_PV_FX,
        TRANS, MASTER, MASTER_FX, GLOBAL
    )

    /** The canonical bank id for [deck] on [mixer], or null if not recognized. */
    fun deckBankIdFor(deck: Deck, mixer: Mixer): String? = when {
        deck === mixer.deckA -> DECK_A
        deck === mixer.deckB -> DECK_B
        deck === mixer.deckBG -> DECK_BG
        deck === mixer.deckPV -> DECK_PV
        else -> null
    }

    /**
     * Knob count for a freshly auto-vivified bank. All canonical banks ([CANONICAL_BANK_IDS]) hold 4 knobs,
     * conforming to the 4-column performance grid, except [GLOBAL], which is empty for now (see [GLOBAL]).
     */
    fun defaultKnobCountFor(bankId: String?): Int = if (bankId == GLOBAL) 0 else 4

    private val LEGACY_MASTER_LABELS = mapOf(
        "ALPHA A" to ("Mixer/levelA" to "LEVEL A"),
        "ALPHA B" to ("Mixer/levelB" to "LEVEL B"),
        "ALPHA BG" to ("Mixer/levelBG" to "LEVEL BG")
    )

    /**
     * Renames the old default MASTER knob labels ("ALPHA A/B/BG") to "LEVEL ...". A knob is only relabelled when
     * its first binding targets the matching Mixer level, so labels the user edited are never touched.
     */
    fun relabelLegacyMasterKnobs(bank: MacroBank): MacroBank {
        for (knob in bank.knobs) {
            val (target, newLabel) = LEGACY_MASTER_LABELS[knob.label] ?: continue
            if (knob.bindings.firstOrNull()?.parameterId == target) knob.label = newLabel
        }
        return bank
    }

    /** Builds a fresh, correctly-sized, blank-labeled or pre-bound default bank for [bankId]. */
    fun newBankFor(bankId: String?): MacroBank = when (bankId) {
        MASTER -> MacroBank(
            knobs = listOf(
                MacroControl(
                    label = "LEVEL A",
                    value = 1.0f,
                    bindings = mutableListOf(
                        MacroBinding(
                            parameterId = "Mixer/levelA",
                            targetType = MacroTargetType.PARAM_BASE_VALUE,
                            minVal = 0.0f,
                            maxVal = 1.0f
                        )
                    )
                ),
                MacroControl(
                    label = "LEVEL B",
                    value = 1.0f,
                    bindings = mutableListOf(
                        MacroBinding(
                            parameterId = "Mixer/levelB",
                            targetType = MacroTargetType.PARAM_BASE_VALUE,
                            minVal = 0.0f,
                            maxVal = 1.0f
                        )
                    )
                ),
                MacroControl(
                    label = "LEVEL BG",
                    value = 0.0f,
                    bindings = mutableListOf(
                        MacroBinding(
                            parameterId = "Mixer/levelBG",
                            targetType = MacroTargetType.PARAM_BASE_VALUE,
                            minVal = 0.0f,
                            maxVal = 1.0f
                        )
                    )
                ),
                MacroControl(
                    label = "MASTER",
                    value = 1.0f,
                    bindings = mutableListOf(
                        MacroBinding(
                            parameterId = "Mixer/masterLevel",
                            targetType = MacroTargetType.PARAM_BASE_VALUE,
                            minVal = 0.0f,
                            maxVal = 1.0f
                        )
                    )
                )
            )
        )
        else -> MacroBank(knobs = List(defaultKnobCountFor(bankId)) { MacroControl(label = "KNOB ${it + 1}") })
    }

    private val banks = LinkedHashMap<String?, MacroBank>()

    /**
     * Bumped whenever a bank is replaced or loaded wholesale (register/unregister, preset or default install),
     * as opposed to edited by hand. `ui/MacroUndoTracker` treats a bump as "not a user edit": it re-baselines
     * instead of recording an undo step.
     */
    @Volatile
    var bankReplaceEpoch: Long = 0L
        private set

    fun noteBankReplaced() { bankReplaceEpoch++ }

    /** Registers (or replaces) the bank for [unitInstanceId] and invalidates the resolved cache. */
    fun registerBank(unitInstanceId: String?, bank: MacroBank) {
        synchronized(lock) {
            banks[unitInstanceId] = bank
        }
        noteBankReplaced()
        invalidate()
    }

    /** Removes the bank for [unitInstanceId] and invalidates the resolved cache. */
    fun unregisterBank(unitInstanceId: String?) {
        synchronized(lock) {
            banks.remove(unitInstanceId)
        }
        noteBankReplaced()
        invalidate()
    }

    /** Returns the bank for [unitInstanceId], or null if not registered. */
    fun getBank(unitInstanceId: String?): MacroBank? {
        synchronized(lock) {
            return banks[unitInstanceId]
        }
    }

    /**
     * Returns the canonical bank whose deck prefix matches the first path segment of
     * [parameterPath] (e.g. "Deck A/fbZoom" -> [DECK_A], "Deck PV/..." -> [DECK_PV],
     * anything else including "Mixer/..." -> [TRANS]). Auto-registers an empty bank the first
     * time a given canonical id is requested, so callers never see a missing bank.
     */
    fun bankForParamPath(parameterPath: String): MacroBank {
        val key = canonicalIdForDeckLabel(parameterPath.substringBefore('/', parameterPath))
        synchronized(lock) {
            return banks.getOrPut(key) { newBankFor(key) }
        }
    }

    /** Maps a deck label (e.g. "Deck A", or a full path's leading segment) to its canonical bank id. */
    fun canonicalIdForDeckLabel(deckLabel: String): String = when (deckLabel) {
        "Deck A", DECK_A -> DECK_A
        "Deck B", DECK_B -> DECK_B
        "Deck BG", DECK_BG -> DECK_BG
        "Deck PV", DECK_PV -> DECK_PV
        "Deck A FX", "Deck A/FX", DECK_A_FX -> DECK_A_FX
        "Deck B FX", "Deck B/FX", DECK_B_FX -> DECK_B_FX
        "Deck BG FX", "Deck BG/FX", DECK_BG_FX -> DECK_BG_FX
        "Deck PV FX", "Deck PV/FX", DECK_PV_FX -> DECK_PV_FX
        "Master", "MST", MASTER -> MASTER
        "TRANS", "Transition", TRANS -> TRANS
        "Master FX", "Master/FX", MASTER_FX -> MASTER_FX
        "Global", "GLB", GLOBAL -> GLOBAL
        else -> TRANS
    }

    /** Reverse lookup: the key a given bank instance is registered under, or null if unregistered. */
    fun keyForBank(bank: MacroBank): String? {
        synchronized(lock) {
            return banks.entries.find { it.value === bank }?.key
        }
    }


    /** Finds which bank (and optional unitInstanceId) contains the given control ID. */
    fun findBankForControl(controlId: String): Pair<String?, MacroBank>? {
        synchronized(lock) {
            for ((unitId, bank) in banks) {
                if (bank.knobs.any { it.id == controlId }) {
                    return Pair(unitId, bank)
                }
            }
        }
        return null
    }

    /**
     * Resolves the "Macro/&lt;bankId&gt;/knob_N" MIDI mapping path for [control] within [bank],
     * matching the format [llm.slop.liquidlsd.midi.MidiMappingManager.onMidiEvent] dispatches
     * against. Returns null if [bank] isn't currently registered or [control] isn't found in it.
     */
    fun midiPathFor(bank: MacroBank, control: MacroControl): String? {
        val bankId = keyForBank(bank) ?: return null
        val knobIdx = bank.knobs.indexOf(control)
        if (knobIdx < 0) return null
        return "Macro/$bankId/knob_${knobIdx + 1}"
    }

    @Volatile
    private var bindingsDirty = true

    /**
     * Marks the resolved-binding cache dirty so it is rebuilt on the next [tick].
     *
     * Known Phase 1 limitation: [registerBank] calls this automatically, but mutating the
     * `bindings` list of a [MacroControl] that belongs to an *already-registered* bank (e.g. the
     * Learn Mode UI in a later phase appending a new [MacroBinding]) does **not** automatically
     * invalidate the cache — there is no change-detection on the mutable list. Callers that mutate
     * bindings in place must call [invalidate] themselves afterwards.
     */
    fun invalidate() {
        bindingsDirty = true
        baseBindingCache = java.util.concurrent.ConcurrentHashMap()
    }

    // paramKey -> base-value bindings targeting it. Replaced wholesale (never cleared in place) so a
    // reader racing an invalidate can only write into the discarded map.
    @Volatile
    private var baseBindingCache = java.util.concurrent.ConcurrentHashMap<String, List<MacroBindingInfo>>()

    /**
     * Cached, allocation-free-on-hit lookup of every macro binding that drives [paramKey]'s base value,
     * for per-cell-per-frame UI use (param grid arcs). Invalidated by [invalidate] and on rebuild.
     */
    fun baseBindingInfos(paramKey: String): List<MacroBindingInfo> {
        val cache = baseBindingCache
        return cache.getOrPut(paramKey) {
            findBindingInfos(null, paramKey).filter { it.binding.targetType == MacroTargetType.PARAM_BASE_VALUE }
        }
    }

    /**
     * The enabled binding that drives [paramKey]'s *base value*, or null. Unlike
     * [findPrimaryBindingInfo] (which matches any binding on the parameter, including modulator
     * properties) this is what "is the base value locked by a macro?" means.
     */
    fun findBaseBindingInfo(paramKey: String): MacroBindingInfo? = baseBindingInfos(paramKey).firstOrNull()

    /**
     * The enabled binding that currently drives the target a slider edits: the parameter's base
     * value when [propertyName] is null, else that modulator property. Nothing the user sets
     * on a locked target (slider, MIDI, OSC) survives [tick], which rewrites it every frame.
     */
    fun lockingBindingInfo(paramKey: String, modulatorId: String?, propertyName: String?): MacroBindingInfo? =
        if (propertyName == null) findBaseBindingInfo(paramKey)
        else findPrimaryBindingInfo(null, paramKey, modulatorId, propertyName)

    /**
     * True when a macro binding drives the target of a MIDI/OSC mapping path
     * (`<param>` or `<param>:mod/<modulator id>/<property>`). Such mappings are suspended:
     * [tick] would overwrite whatever they write every frame, and soft takeover would chase the
     * macro-driven value. They resume as soon as the binding is removed or disabled.
     */
    @Volatile
    private var lastMixer: Mixer? = null

    /** Name of the Metaknob link that owns [parameterId]'s base value, or null. Needs one [tick] to have run. */
    fun metaOwnerOf(parameterId: String): String? =
        lastMixer?.let { ParameterResolver.findParameterByPath(it, parameterId) }?.metaDrivenBy

    /** The macro knob driving the Metaknob that owns [paramKey]'s base value (sibling `Meta` path), or null if the Metaknob isn't macro-bound. */
    fun metaKnobBindingInfo(paramKey: String): MacroBindingInfo? =
        findBaseBindingInfo(paramKey.substringBeforeLast('/') + "/Meta")

    fun isMappingTargetLocked(mappingPath: String): Boolean {
        if (!mappingPath.contains(":mod/")) return findBaseBindingInfo(mappingPath) != null
        val base = mappingPath.substringBefore(":mod/")
        val rem = mappingPath.substringAfter(":mod/")
        return findBindingsTargeting(null, base, rem.substringBefore("/"), rem.substringAfter("/")).isNotEmpty()
    }

    /** Why a mapping is suspended (macro knob or Metaknob link), for the caption in the mapping tables; null if active. */
    fun mappingSuspendReason(mappingPath: String): String? {
        val info = if (!mappingPath.contains(":mod/")) findBaseBindingInfo(mappingPath) else {
            val rem = mappingPath.substringAfter(":mod/")
            findPrimaryBindingInfo(null, mappingPath.substringBefore(":mod/"), rem.substringBefore("/"), rem.substringAfter("/"))
        }
        if (info != null) return "driven by ${info.controlName} [${info.badgeLabel}]"
        if (!mappingPath.contains(":mod/")) metaOwnerOf(mappingPath)?.let { return "driven by $it" }
        return null
    }

    private class ResolvedBinding(
        val control: MacroControl,
        val binding: MacroBinding,
        val param: ModulatableParameter
    )

    @Volatile
    private var resolvedBindings: Array<ResolvedBinding> = emptyArray()

    private fun rebuildResolvedBindings(mixer: Mixer) {
        // A slot reload replaces the filter instance behind an unchanged path; a stale cached parameter would swallow the knob.
        llm.slop.liquidlsd.parameters.ParameterResolver.clearCache()
        val list = ArrayList<ResolvedBinding>()
        val snapshot = synchronized(lock) { banks.values.toTypedArray() }
        for (bank in snapshot) {
            resolveControls(bank.knobs, mixer, list)
        }
        // The first enabled base binding of a parameter drives it (as findBaseBindingInfo reports); randomize writes through it.
        for (rb in resolvedBindings) rb.param.baseDriver = null
        for (rb in list) {
            if (rb.binding.targetType == MacroTargetType.PARAM_BASE_VALUE && rb.param.baseDriver == null) {
                rb.param.baseDriver = KnobDrive.driver(rb.control, rb.binding)
            }
        }
        resolvedBindings = list.toTypedArray()
        baseBindingCache = java.util.concurrent.ConcurrentHashMap()
        bindingsDirty = false
    }

    /**
     * A person moved [control] (Twister, mouse, MIDI, OSC): a running Rand morph lets go of every parameter it drives.
     * Call after each by-hand write of the knob; see [ModulatableParameter.holdFromRand].
     */
    fun touchedByHand(control: MacroControl) = forEachBaseTarget(control) { it.holdFromRand() }

    /** Hands [control]'s held parameters back to the Rand morph; false when it held none (a tap then does its usual job). */
    fun releaseToRand(control: MacroControl): Boolean {
        if (randHoldOf(control) != RandHold.HELD) return false
        forEachBaseTarget(control) { it.releaseToRand() }
        return true
    }

    /** Whether a hand holds any parameter [control] drives out of the Rand morph. */
    fun randHoldOf(control: MacroControl): RandHold {
        var result = RandHold.NONE
        forEachBaseTarget(control) {
            val hold = it.randHold
            if (hold == RandHold.HELD || result == RandHold.NONE) result = hold
        }
        return result
    }

    private inline fun forEachBaseTarget(control: MacroControl, action: (ModulatableParameter) -> Unit) {
        val bindings = resolvedBindings
        for (i in bindings.indices) {
            val rb = bindings[i]
            if (rb.control === control && rb.binding.targetType == MacroTargetType.PARAM_BASE_VALUE) action(rb.param)
        }
    }

    /**
     * One-time upgrade of a pre-id binding: pins its saved list position to the modulator's stable
     * id (modulators without a saved id received one on load) and rewrites the control's binding.
     */
    private fun migrateLegacyModulatorIndex(control: MacroControl, binding: MacroBinding, param: ModulatableParameter): MacroBinding {
        val legacy = binding.modulatorIndex ?: return binding
        if (binding.modulatorId != null) return binding.copy(modulatorIndex = null).also { replaceBinding(control, binding, it) }
        val id = param.modulators.getOrNull(legacy)?.id
        val upgraded = binding.copy(modulatorId = id, modulatorIndex = null)
        replaceBinding(control, binding, upgraded)
        return upgraded
    }

    private fun replaceBinding(control: MacroControl, old: MacroBinding, new: MacroBinding) {
        val i = control.bindings.indexOf(old)
        if (i >= 0) control.bindings[i] = new
    }

    private fun resolveControls(controls: List<MacroControl>, mixer: Mixer, out: MutableList<ResolvedBinding>) {
        for (control in controls) {
            for (binding in control.bindings) {
                if (!binding.enabled) continue
                val param = ParameterResolver.findParameterByPath(mixer, binding.parameterId) ?: continue
                var resolved = binding
                if (binding.targetType == MacroTargetType.MODULATOR_PROPERTY) {
                    resolved = migrateLegacyModulatorIndex(control, binding, param)
                    if (ModulatorPropertyAccessor.findById(param, resolved.modulatorId) == null) {
                        logger.warn { "Macro binding on '${binding.parameterId}' targets missing modulator ${resolved.modulatorId}; skipped" }
                        continue
                    }
                }
                out.add(ResolvedBinding(control, resolved, param))
            }
        }
    }

    /**
     * Rebuilds the resolved-binding cache if dirty, then evaluates every resolved binding and
     * applies its mapped value to its target field. Must run before any deck's
     * update()/evaluate() so macro-driven base values and modulator properties are in place
     * before CV evaluation reads them for this frame.
     */
    fun tick(mixer: Mixer) {
        lastMixer = mixer
        TransitionMacroSync.mirrorCrossfade(mixer)
        if (bindingsDirty) {
            rebuildResolvedBindings(mixer)
        }

        val bindings = resolvedBindings
        for (i in 0 until bindings.size) {
            val rb = bindings[i]
            if (mirrorLevelFader(rb)) continue
            val mapped = MacroCurve.mapToRange(rb.control.value, rb.binding)
            when (rb.binding.targetType) {
                // A Metaknob link owns the parameter (see ModulatableParameter.metaDrivenBy); skip so the two don't fight.
                MacroTargetType.PARAM_BASE_VALUE -> if (rb.param.metaDrivenBy == null) {
                    rb.param.baseValue = mapped
                    recordLevelMirror(rb)
                }
                MacroTargetType.MODULATOR_PROPERTY -> {
                    // Re-fetched every tick rather than cached at rebuild time: UI edits to a
                    // modulator (any slider drag/waveform-preset click) replace the CvModulator
                    // instance at this index via `param.modulators[idx] = newMod.copy(...)`
                    // without invalidating this cache, so a cached reference would silently start
                    // mutating an orphaned object the moment the user touched any other control on
                    // the same modulator after binding it.
                    val mod = ModulatorPropertyAccessor.findById(rb.param, rb.binding.modulatorId)
                    if (mod != null) {
                        ModulatorPropertyAccessor.set(mod, rb.binding.propertyName, mapped, rb.param)
                    }
                }
            }
        }

        // Linked FX slot knobs: two-way mirrors of their slot's Metaknob
        syncLinkedFxChainKnobValues(DECK_A_FX, mixer.deckA.fxChain)
        syncLinkedFxChainKnobValues(DECK_B_FX, mixer.deckB.fxChain)
        syncLinkedFxChainKnobValues(DECK_BG_FX, mixer.deckBG.fxChain)
        syncLinkedFxChainKnobValues(DECK_PV_FX, mixer.deckPV.fxChain)
        syncLinkedFxChainKnobValues(MASTER_FX, mixer.masterFxChain)

        broadcastChangedKnobsToOsc()
    }

    // Last value broadcast to OSC listeners per canonical "<bankId>/<knobIndex>" key, so any
    // write path (GUI drag, MIDI, FX-macro-sync above) reaches TouchOSC-style bidirectional
    // feedback uniformly without instrumenting every call site. Inbound OSC writes land in
    // the bank via MacroOscBridge.handleOscMessage before this runs, so they're already
    // reflected in the cache and won't re-broadcast themselves.
    private val lastBroadcastValues = HashMap<String, Float>()

    // The resident banks plus Chain view's per-slot FX banks (not canonical: derived from the chains, never saved).
    private val oscBankIds by lazy { CANONICAL_BANK_IDS + FxMacroSync.SLOT_BANK_IDS }

    private fun broadcastChangedKnobsToOsc() {
        for (bankId in oscBankIds) {
            val bank = synchronized(lock) { banks[bankId] } ?: continue
            for (i in bank.knobs.indices) {
                val value = bank.knobs[i].value
                val cacheKey = "$bankId/$i"
                if (lastBroadcastValues[cacheKey] != value) {
                    lastBroadcastValues[cacheKey] = value
                    MacroOscBridge.broadcast(MacroOscBridge.getKnobAddress(bankId, i), value)
                }
            }
        }
    }

    // Per level-fader target: the knob value and the base value as of the last tick, to tell which side moved since.
    private class LevelMirrorState(var knob: Float, var base: Float)
    private val levelMirror = java.util.IdentityHashMap<ModulatableParameter, LevelMirrorState>()

    /**
     * Two-way "last mover wins" for a knob bound to a mixer level fader (the crossfader's mirror, for the faders).
     * If something else wrote the fader since the last tick (deck-tile slider, reset, touch console) and the knob
     * itself didn't move, the knob follows the fader instead of overwriting it. Returns true when it consumed
     * the binding this tick; false when the normal knob-drives-target write should run.
     */
    private fun mirrorLevelFader(rb: ResolvedBinding): Boolean {
        val b = rb.binding
        if (b.targetType != MacroTargetType.PARAM_BASE_VALUE || !b.parameterId.startsWith("Mixer/") || b.unitInstanceId != null) return false
        if (!b.parameterId.let { it.startsWith("Mixer/level") || it == "Mixer/masterLevel" }) return false
        if (b.linkMode != MacroLinkMode.FULL || b.curve != MacroCurveType.LINEAR) return false
        val state = levelMirror[rb.param] ?: return false.also { levelMirror[rb.param] = LevelMirrorState(rb.control.value, rb.param.baseValue) }
        val knobMoved = rb.control.value != state.knob
        val baseMoved = rb.param.baseValue != state.base
        if (baseMoved && !knobMoved) {
            rb.control.value = MacroCurve.inverse(rb.param.baseValue, b).coerceIn(0f, 1f)
            state.knob = rb.control.value
            state.base = rb.param.baseValue
            return true
        }
        return false
    }

    /** Records both sides after the normal write, so the next tick can tell who moved. */
    private fun recordLevelMirror(rb: ResolvedBinding) {
        levelMirror[rb.param]?.let { it.knob = rb.control.value; it.base = rb.param.baseValue }
    }

    // A linked slot's knob as of the last mirror, to tell "the user turned the knob" from "the Metaknob moved".
    private val linkedKnobMirror = java.util.IdentityHashMap<MacroControl, Float>()

    /** Drops the mirror state of [bank]'s knobs, so a re-sync (link toggle, focus) never reads as a knob turn. */
    internal fun forgetLinkedKnobMirror(bank: MacroBank) {
        synchronized(lock) { bank.knobs.forEach { linkedKnobMirror.remove(it) } }
    }

    private fun syncLinkedFxChainKnobValues(bankId: String, chain: FxChain) {
        val macroBank = synchronized(lock) { banks[bankId] } ?: return
        val focused = chain.focusedSlot
        if (focused != null) {
            // Focus mode: knob 0 is the focused slot's Metaknob; mirror it when that slot is linked.
            if (chain.slotSuperKnobLink.getOrNull(focused) == true) {
                macroBank.knobs.getOrNull(0)?.let { mirrorLinkedKnob(it, chain, focused) }
            }
        } else {
            for (i in 0 until FxChain.SLOT_COUNT) {
                if (chain.slotSuperKnobLink.getOrNull(i) == true) {
                    macroBank.knobs.getOrNull(i + 1)?.let { mirrorLinkedKnob(it, chain, i) }
                }
            }
        }
        // Chain view's per-slot banks: knob 0 is always the slot's Metaknob.
        for (i in 0 until FxChain.SLOT_COUNT) {
            if (chain.slotSuperKnobLink.getOrNull(i) != true) continue
            val slotBank = synchronized(lock) { banks[FxMacroSync.slotBankId(bankId, i)] } ?: continue
            slotBank.knobs.getOrNull(0)?.let { mirrorLinkedKnob(it, chain, i) }
        }
    }

    /**
     * A linked slot's knob has no [MacroBinding] (the Super Knob's propagation writes the Metaknob), so it is a two-way
     * mirror like the crossfader knob: a knob that moved since the last call drives the Metaknob, which releases the slot
     * from the Super Knob until the Super Knob picks it up again ([FxChain] re-arms soft takeover on any outside write);
     * otherwise the knob follows the Metaknob.
     */
    private fun mirrorLinkedKnob(knob: MacroControl, chain: FxChain, slotIndex: Int) {
        val meta = chain.slots.getOrNull(slotIndex)?.metaKnob
        synchronized(lock) {
            if (meta == null) {
                knob.value = 0f
                linkedKnobMirror[knob] = 0f
                return
            }
            val last = linkedKnobMirror[knob]
            if (last != null && knob.value != last) {
                meta.baseValue = knob.value.coerceIn(0f, 1f)
            } else {
                knob.value = meta.baseValue
            }
            linkedKnobMirror[knob] = knob.value
        }
    }

    /**
     * Looks up enabled bindings from the resolved cache matching [unitInstanceId] and
     * [parameterId] exactly, plus [modulatorId]/[propertyName] when non-null. Used by the
     * Parameters/Properties panels to answer "is this slider/property locked by a macro?" (see
     * proposal §3.3). Called every frame for every rendered parameter row/modulator slot, so the
     * overwhelmingly common case (a field with no macro binding at all) must not allocate: only
     * materializes an [ArrayList] once an actual match is found, returning the shared
     * [emptyList] singleton otherwise.
     */
    fun findBindingsTargeting(
        unitInstanceId: String?,
        parameterId: String,
        modulatorId: String? = null,
        propertyName: String? = null
    ): List<MacroBinding> {
        val bindings = resolvedBindings
        var result: ArrayList<MacroBinding>? = null
        for (i in bindings.indices) {
            val b = bindings[i].binding
            if (b.unitInstanceId != unitInstanceId) continue
            if (b.parameterId != parameterId) continue
            if (modulatorId != null && b.modulatorId != modulatorId) continue
            if (propertyName != null && b.propertyName != propertyName) continue
            (result ?: ArrayList<MacroBinding>(4).also { result = it }).add(b)
        }
        return result ?: emptyList()
    }

    /**
     * Finds the primary (first active) [MacroBindingInfo] targeting the specified parameter
     * (and optional modulator property), resolving the owning bank and control for UI rendering.
     * Returns null if not bound.
     */
    fun findPrimaryBindingInfo(
        unitInstanceId: String?,
        parameterId: String,
        modulatorId: String? = null,
        propertyName: String? = null
    ): MacroBindingInfo? =
        findBindingsTargeting(unitInstanceId, parameterId, modulatorId, propertyName)
            .firstOrNull()?.let { infoFor(it) }

    /** Registered bank id owning the control with [controlId], or null. */
    fun bankKeyOfControl(controlId: String): String? = synchronized(lock) {
        banks.entries.firstOrNull { (_, bank) -> bank.knobs.any { it.id == controlId } }?.key
    }

    /**
     * Every [MacroBindingInfo] targeting the specified parameter (and optional modulator property).
     * More than one macro knob can bind the same target, so editors list each one.
     *
     * By default reads the resolved cache, i.e. only enabled bindings that currently resolve
     * (what the lock indicators and arcs want). With [includeDisabled] it scans the controls'
     * own binding lists instead, so an editor still shows a binding the user just unchecked and
     * can re-enable it. Not for per-frame-per-cell use: scans every bank.
     */
    fun findBindingInfos(
        unitInstanceId: String?,
        parameterId: String,
        modulatorId: String? = null,
        propertyName: String? = null,
        includeDisabled: Boolean = false
    ): List<MacroBindingInfo> {
        if (!includeDisabled) {
            val bindings = findBindingsTargeting(unitInstanceId, parameterId, modulatorId, propertyName)
            if (bindings.isEmpty()) return emptyList()
            return bindings.mapNotNull { infoFor(it) }
        }
        val result = ArrayList<MacroBindingInfo>(2)
        val allBanks = synchronized(lock) { banks.entries.toList() }
        for ((key, bank) in allBanks) {
            for ((knobIdx, ctrl) in bank.knobs.withIndex()) {
                for (b in ctrl.bindings) {
                    if (b.unitInstanceId != unitInstanceId || b.parameterId != parameterId) continue
                    if (modulatorId != null && b.modulatorId != modulatorId) continue
                    if (propertyName != null && b.propertyName != propertyName) continue
                    val name = if (ctrl.label.isNotBlank()) ctrl.label else "Knob ${knobIdx + 1}"
                    result.add(MacroBindingInfo(b, ctrl, index = knobIdx, badgeLabel = "K${knobIdx + 1}", controlName = name, bankKey = key))
                }
            }
        }
        return result
    }

    /**
     * Resolves the owning control for [binding]. Searches every registered bank -- unitInstanceId
     * describes the binding's *target* scope, not which bank the knob itself lives in, so it
     * can't be used to pick a single bank to look in.
     */
    private fun infoFor(binding: MacroBinding): MacroBindingInfo? {
        val allBanks = synchronized(lock) { banks.entries.toList() }
        for ((key, bank) in allBanks) {
            val knobIdx = bank.knobs.indexOfFirst { it.bindings.contains(binding) }
            if (knobIdx >= 0) {
                val ctrl = bank.knobs[knobIdx]
                val name = if (ctrl.label.isNotBlank()) ctrl.label else "Knob ${knobIdx + 1}"
                return MacroBindingInfo(binding, ctrl, index = knobIdx, badgeLabel = "K${knobIdx + 1}", controlName = name, bankKey = key)
            }
        }
        return null
    }
}
