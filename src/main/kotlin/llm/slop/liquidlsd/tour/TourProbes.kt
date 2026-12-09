package llm.slop.liquidlsd.tour

import llm.slop.liquidlsd.audio.AudioEngine
import llm.slop.liquidlsd.macro.MacroBinding
import llm.slop.liquidlsd.macro.MacroEngine
import llm.slop.liquidlsd.macro.MacroTargetType
import llm.slop.liquidlsd.midi.MidiMappingManager
import llm.slop.liquidlsd.parameters.ModulatableParameter
import llm.slop.liquidlsd.parameters.ParameterResolver
import llm.slop.liquidlsd.presets.DeckSlot
import llm.slop.liquidlsd.rendering.FxChain
import llm.slop.liquidlsd.rendering.Mixer
import llm.slop.liquidlsd.ui.ParametersState
import llm.slop.liquidlsd.ui.UITheme

/**
 * Tour actions for scripted verification (`scripts/verify/harness/`), not for walkthrough videos: state dumps
 * (`audit_*`, printed as `TOUR_*` lines), direct macro/MIDI setup, and switches a script needs mid-run. A video
 * script never uses them. Field use per action is noted inline; `target` usually carries a label for the log line.
 */
internal class TourProbes(
    private val mixer: () -> Mixer?,
    private val parametersState: () -> ParametersState?,
    private val fxChain: (TourStep) -> FxChain?
) {
    private var auditWatch: Triple<String, ModulatableParameter, Float>? = null

    /** Runs [step] if it is a probe action; false if the action isn't one of these. */
    fun run(step: TourStep): Boolean {
        when (step.action) {
            // Switches
            "fake_plug" -> TestHooks.fakeTwisterPlugged = (step.value ?: 1f) >= .5f
            "super_mode" -> UITheme.superKnobMode = llm.slop.liquidlsd.rendering.SuperKnobMode.valueOf(step.target!!)
            "audio_response" -> AudioEngine.response = step.value ?: 1f
            "off_air" -> UITheme.offAirHalfRate = (step.value ?: 1f) >= .5f

            // Macros and MIDI. macro_bind: bank in `deck` (deckA, master...), knob in `unit`, path in `param`;
            // target "curve,inverted,linkMode" or "mod,<index>,<property>".
            "macro_bind" -> macroBind(step)
            "macro_unbind" -> { MacroEngine.getBank(step.deck!!)?.knobs?.get(step.unit!!.toInt())?.bindings?.clear(); MacroEngine.invalidate() }
            "macro_set" -> { MacroEngine.getBank(step.deck!!)?.knobs?.get(step.unit!!.toInt())?.value = step.value!! }
            "midi_map" -> MidiMappingManager.addMapping(step.param!!, step.unit!!.toInt(), 0)
            "midi_map_range" -> mixer()?.let { mx ->
                val q = ParameterResolver.findParameterByPath(mx, step.param!!)
                if (q == null) println("TOUR_WARN no param ${step.param}")
                else MidiMappingManager.addMapping(step.param!!, step.unit!!.toInt(), 0, minVal = q.minClamp, maxVal = q.maxClamp)
            }
            // midi: target "channel:cc:value" (CC), "note:channel:note:velocity" (velocity 0 = off) or
            // "bend:channel:0..16383"; device name in `param` (default the fake Twister). Sent as a real
            // ShortMessage through the device receiver, so parsing and the CV tables are exercised too.
            "midi" -> {
                val parts = step.target!!.split(":")
                val msg = when (parts[0]) {
                    "note" -> javax.sound.midi.ShortMessage(javax.sound.midi.ShortMessage.NOTE_ON, parts[1].toInt(), parts[2].toInt(), parts[3].toInt())
                    "bend" -> parts[2].toInt().let { javax.sound.midi.ShortMessage(javax.sound.midi.ShortMessage.PITCH_BEND, parts[1].toInt(), it and 127, it shr 7) }
                    else -> javax.sound.midi.ShortMessage(javax.sound.midi.ShortMessage.CONTROL_CHANGE, parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
                }
                llm.slop.liquidlsd.midi.MidiEngine.MidiInputReceiver(step.param ?: TestHooks.FAKE_TWISTER_NAME).send(msg, -1)
            }

            // Dumps
            "audit_state" -> mixer()?.let { auditState(step, it) }
            "mark" -> { TestHooks.resetTooltipLog(); println("TOUR_MARK ${step.target}") }
            "audit_keys" -> println("TOUR_KEYS ${step.target} " + WidgetRegistry.keys().filter { WidgetRegistry.isCurrent(it) }.sorted().joinToString("|"))
            "audit_rects" -> println(
                "TOUR_RECTS ${step.target} t=${step.t} " + WidgetRegistry.keys().filter { WidgetRegistry.isCurrent(it) }
                    .joinToString("\t") { k -> val r = WidgetRegistry.find(k)!!; "$k=${r.minX.toInt()},${r.minY.toInt()},${r.maxX.toInt()},${r.maxY.toInt()}" }
            )
            "audit_mods" -> mixer()?.let { mx ->
                val q = ParameterResolver.findParameterByPath(mx, step.param!!)
                println("TOUR_MODS ${step.target} base=${q?.baseValue} " + q?.modulators?.joinToString(";") { it.toString() })
            }
            "audit_param" -> mixer()?.let { mx -> auditParam(step, mx) }
            "audit_chain" -> mixer()?.let { mx ->
                val c = if (step.deck == "MASTER") mx.masterFxChain else DeckSlot.entries.first { it.name == step.deck }.deck(mx).fxChain
                val j = llm.slop.liquidlsd.presets.PresetManager.json
                val ser = llm.slop.liquidlsd.models.FXChainDto.serializer()
                println("TOUR_CHAINB ${step.target} " + j.encodeToString(ser, c.baselineDto ?: c.toFxChainDto()).replace("\n", ""))
                println("TOUR_CHAINC ${step.target} " + j.encodeToString(ser, c.toFxChainDto()).replace("\n", ""))
            }
            "audit_dump" -> mixer()?.let { mx ->
                val out = StringBuilder("TOUR_DUMP ${step.target} ")
                for (ds in DeckSlot.entries) ds.deck(mx).fxChain.slots.forEachIndexed { i, f ->
                    if (f != null) out.append("|${ds.name}.fx$i=${f.displayName} meta=${f.metaKnob.baseValue} targets=${f.metaBindings.map { b -> b.targetParamName + ":" + b.minVal + ":" + b.maxVal + ":" + b.invert + ":" + b.enabled }}")
                }
                out.append("|macro=${llm.slop.liquidlsd.macro.MacroLearnState.isLearning()} osc=${llm.slop.liquidlsd.osc.OscLearnState.isLearning()} midi=${parametersState()?.midiLearnTarget != null}")
                println(out)
            }
            // audit_list / audit_set / audit_read: a parameter set of `deck` (A..PV, or TRANS), or FX `slot` of its chain.
            "audit_list" -> auditParams(step).forEach { (n, q) ->
                println("TOUR_AUDIT list\t${step.deck}/${step.slot ?: "src"}/${step.target}\t$n\tmin=${q.minClamp}\tmax=${q.maxClamp}\tdef=${q.defaultValue}\tbase=${q.baseValue}\tcur=${q.value}\tsteps=${q.steps}\tangle=${q.isAngle}\tmeta=${q.metaDrivenBy}\tdriver=${q.baseDriver != null}\trand=${q.randomizeBase}")
            }
            "audit_set" -> mixer()?.let { mx -> auditSet(step, mx) }
            "audit_read" -> auditWatch?.let { (n, q, v) ->
                println("TOUR_AUDIT read\tt=${step.t}\t$n\tknob=$v\twant=${q.minClamp + (q.maxClamp - q.minClamp) * v}\tbase=${q.baseValue}\tmeta=${q.metaDrivenBy}\tdriver=${q.baseDriver != null}")
            }
            else -> return false
        }
        return true
    }

    private fun macroBind(step: TourStep) {
        val mx = mixer() ?: return
        val bank = MacroEngine.getBank(step.deck!!) ?: run { println("TOUR_WARN no bank ${step.deck}"); return }
        val knob = bank.knobs[step.unit!!.toInt()]
        val t = (step.target ?: "").split(",")
        val b = if (t.firstOrNull() == "mod") {
            val q = ParameterResolver.findParameterByPath(mx, step.param!!)!!
            val m = q.modulators[t[1].toInt()]
            MacroBinding(parameterId = step.param!!, targetType = MacroTargetType.MODULATOR_PROPERTY, modulatorId = m.id, modulatorIndex = t[1].toInt(), propertyName = t[2])
        } else MacroBinding(parameterId = step.param!!, targetType = MacroTargetType.PARAM_BASE_VALUE).also { b ->
            if (t.isNotEmpty() && t[0].isNotBlank()) b.curve = llm.slop.liquidlsd.macro.MacroCurveType.valueOf(t[0])
            if (t.size > 1) b.inverted = t[1] == "1"
            if (t.size > 2) b.linkMode = llm.slop.liquidlsd.macro.MacroLinkMode.valueOf(t[2])
        }
        knob.bindings.add(b)
        MacroEngine.invalidate()
    }

    private fun auditParam(step: TourStep, mx: Mixer) {
        val q = ParameterResolver.findParameterByPath(mx, step.param!!)
        val bank = step.deck?.let { MacroEngine.getBank(it) }
        println(
            "TOUR_PARAM ${step.target} base=${q?.baseValue} min=${q?.baseMin} max=${q?.baseMax} rnd=${q?.randomizeBase} meta=${q?.metaDrivenBy} driver=${q?.baseDriver != null} " +
                "suspend=${MacroEngine.mappingSuspendReason(step.param!!)} knobs=${bank?.knobs?.joinToString(",") { "%.3f".format(it.value) }} " +
                "binds=${bank?.knobs?.joinToString(";") { k -> k.bindings.joinToString("+") { "${it.parameterId}:${it.modulatorId}:${it.propertyName}" } }} " +
                "mods=${q?.modulators?.joinToString(";") { "${it.id}:${it.sourceId}:min=${it.getLfoMin()}:max=${it.getLfoMax()}:depth=${it.depth}" }}"
        )
    }

    private fun auditState(step: TourStep, mx: Mixer) {
        val sb = StringBuilder("TOUR_STATE ${step.target} t=${step.t}")
        for (ds in DeckSlot.entries) {
            val d = ds.deck(mx); val ch = d.fxChain
            sb.append(" | ${ds.name}_chain: name=${ch.name} file=${ch.sourceFile?.name} dirty=${ch.isDirty()} on=${ch.enabled} wet=${ch.dryWet.baseValue}")
            sb.append(" | ${ds.name}: src=${if (d.isEmpty) "EMPTY" else d.source.displayName} file=${llm.slop.liquidlsd.presets.PresetManager.activeFile(ds)?.name} dirty=${llm.slop.liquidlsd.presets.DeckOps.isDirty(d, mx)} fx=${ch.slots.map { it?.displayName ?: "-" }}")
        }
        sb.append(" | M_chain: name=${mx.masterFxChain.name} file=${mx.masterFxChain.sourceFile?.name} dirty=${mx.masterFxChain.isDirty()}")
        sb.append(" | M: fx=${mx.masterFxChain.slots.map { it?.displayName ?: "-" }} trans=${mx.transitionFilter?.displayName} xf=${mx.crossfade.baseValue}")
        for (q in llm.slop.liquidlsd.ui.browser.QueueDrop.Queue.entries) {
            val snap = llm.slop.liquidlsd.ui.browser.QueueOps.snapshot(q)
            sb.append(" | Q${q.name}: ${snap.files.map { it.nameWithoutExtension }} active=${snap.active} cur=${snap.cursor}")
        }
        sb.append(" | page=${UITheme.performancePageId} lib=${UITheme.libraryMode}")
        parametersState()?.let { ps -> sb.append(" | ui: pair=${ps.focusedPair} chain=${ps.chainView} live=${ps.libraryLivePair} dock=${ps.dockSelection?.let { d -> d.moduleId + "/" + d.target }}") }
        sb.append(" | bpm: ${AudioEngine.getEstimatedBpm()}")
        for (ds in DeckSlot.entries) {
            val c = ds.deck(mx).fxChain
            sb.append(" | ${ds.name}_fx: links=${c.slotSuperKnobLink.toList()} metas=${c.slots.map { it?.metaKnob?.baseValue }} super=${c.superKnob.baseValue} wait=${(0..2).map { c.isAwaitingPickup(it) }}")
        }
        sb.append(" | mem: fbo=${llm.slop.liquidlsd.ui.PerformanceStats.fboCount} mb=${llm.slop.liquidlsd.ui.PerformanceStats.fboMemoryMB} heap=${(Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1000000}")
        val mgr = MidiMappingManager.controllers
        sb.append(" | bank: ${mgr.runtimeFor(TestHooks.FAKE_TWISTER_NAME)?.activeBank}")
        sb.append(" | knobs: " + mgr.lightBuffer.joinToString(";") { l ->
            if (l == null) "-" else "%.3f,%.2f,%.2f,%.2f,%d,%s,%.2f,%d".format(l.value, l.r, l.g, l.b, if (l.lit) 1 else 0, l.meterType.name[0], l.ringBrightness, if (l.marker) 1 else 0)
        })
        println(sb)
    }

    private fun auditParams(step: TourStep): List<Pair<String, ModulatableParameter>> {
        val mx = mixer() ?: return emptyList()
        return when {
            step.deck.equals("TRANS", true) -> mx.transitionFilter?.parameters?.toList() ?: emptyList()
            step.slot != null -> fxChain(step)?.slots?.get(step.slot)?.parameters?.toList() ?: emptyList()
            else -> DeckSlot.entries.first { it.name.equals(step.deck, true) }.deck(mx).source.parameters.toList()
        }
    }

    /** Binds Deck A macro knob `unit` (default 3) across the whole range of `param` and sets it to `value`; audit_read then reports. */
    private fun auditSet(step: TourStep, mx: Mixer) {
        val name = step.param!!
        val q = auditParams(step).toMap()[name] ?: run { println("TOUR_AUDIT missing $name"); return }
        if (step.slot != null) fxChain(step)?.slots?.get(step.slot)?.metaBindings?.removeAll { it.targetParamName == name }
        val path = ParameterResolver.getAllParameterPaths(mx).firstOrNull { it.second === q }?.first
            ?: run { println("TOUR_AUDIT nopath $name"); return }
        for (id in MacroEngine.CANONICAL_BANK_IDS) MacroEngine.getBank(id)?.knobs?.forEach { k ->
            k.bindings.removeAll { it.parameterId == path && it.targetType == MacroTargetType.PARAM_BASE_VALUE }
        }
        val knob = MacroEngine.getBank(MacroEngine.DECK_A)!!.knobs[step.unit?.toInt() ?: 3]
        knob.bindings.clear()
        knob.bindings.add(MacroBinding(parameterId = path, targetType = MacroTargetType.PARAM_BASE_VALUE, minVal = q.minClamp, maxVal = q.maxClamp))
        knob.value = step.value ?: 0f
        MacroEngine.invalidate()
        auditWatch = Triple(name, q, step.value ?: 0f)
    }
}
