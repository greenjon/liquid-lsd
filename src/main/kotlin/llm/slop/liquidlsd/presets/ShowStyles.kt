package llm.slop.liquidlsd.presets

import llm.slop.liquidlsd.models.ModulatorDto
import llm.slop.liquidlsd.models.oneLfoPerParameter
import llm.slop.liquidlsd.models.toDomain
import llm.slop.liquidlsd.models.toDto
import llm.slop.liquidlsd.parameters.CvModulator
import llm.slop.liquidlsd.parameters.ModulatableParameter
import llm.slop.liquidlsd.rendering.DeckMorphController
import llm.slop.liquidlsd.rendering.Mixer

/** Takes the show's triggers and timing into a [StyleDto] and puts them back. Thread 0 only. */
object ShowStyles {
    /** The triggers a Style holds. */
    internal fun triggers(m: Mixer): List<Pair<String, ModulatableParameter>> = listOf(
        "randDeckA" to m.randDeckA, "randDeckB" to m.randDeckB, "randDeckBG" to m.randDeckBG, "randDeckPV" to m.randDeckPV,
        "randAll" to m.randAll,
        "queuePrev" to m.queuePrev, "queueNext" to m.queueNext,
        "bgQueuePrev" to m.bgQueuePrev, "bgQueueNext" to m.bgQueueNext,
        "transQueuePrev" to m.transQueuePrev, "transQueueNext" to m.transQueueNext,
        "fxQueuePrev" to m.fxQueuePrev, "fxQueueNext" to m.fxQueueNext,
        "fxBgQueuePrev" to m.fxBgQueuePrev, "fxBgQueueNext" to m.fxBgQueueNext
    )

    fun capture(mixer: Mixer): StyleDto = StyleDto(
        autoAb = PlayQueueManager.isAutoVJEnabled,
        autoBg = BgQueueManager.isAutoBGEnabled,
        autoTransitions = TransitionQueueManager.isAutoAdvanceEnabled,
        autoFxAb = FXQueueManager.isAutoEnabled,
        autoFxBg = FXBgQueueManager.isAutoEnabled,
        crossfadeTime = StyleTriggerDto(mixer.xfadeSpeed.baseValue, savedModulators(mixer.xfadeSpeed)),
        triggers = triggers(mixer).associate { (name, p) -> name to captureTrigger(p) }.filterValues { it != StyleTriggerDto() }
    )

    /** An idle trigger is saved at 0: its base is a press or a hand-held morph position, not part of the Style. */
    internal fun captureTrigger(p: ModulatableParameter): StyleTriggerDto {
        val mods = savedModulators(p)
        return StyleTriggerDto(if (mods.any { !it.bypassed }) p.baseValue else 0f, mods)
    }

    private fun savedModulators(p: ModulatableParameter): List<ModulatorDto> =
        p.modulators.filterNot(::isMidi).map { it.toDto().copy(id = null) }

    private fun isMidi(m: CvModulator) = m.sourceId.startsWith("midi_cc_")

    /** [dto] as [capture] would write it, so a hand-written or older file can be compared with the live state. */
    fun normalized(dto: StyleDto): StyleDto {
        fun t(d: StyleTriggerDto) = d.copy(modulators = domain(d).map { it.toDto().copy(id = null) })
        return dto.copy(crossfadeTime = t(dto.crossfadeTime), triggers = dto.triggers.mapValues { t(it.value) }.filterValues { it != StyleTriggerDto() })
    }

    private fun domain(d: StyleTriggerDto): List<CvModulator> = oneLfoPerParameter(d.modulators.map { it.toDomain() })

    /**
     * Applies [dto] at once without a jump in the picture: no queue steps because a trigger happens to be high, and a morph starts
     * from what is on screen ([holdUntilNextWave]).
     */
    fun recall(mixer: Mixer, dto: StyleDto) {
        for ((name, p) in triggers(mixer)) applyTrigger(p, dto.triggers[name] ?: StyleTriggerDto())
        applyTrigger(mixer.xfadeSpeed, dto.crossfadeTime, keepIdleBase = true)

        if (dto.autoAb && !PlayQueueManager.isAutoVJEnabled) mixer.muteCrossfadeNonMidiCv()
        PlayQueueManager.isAutoVJEnabled = dto.autoAb
        BgQueueManager.isAutoBGEnabled = dto.autoBg
        TransitionQueueManager.isAutoAdvanceEnabled = dto.autoTransitions
        FXQueueManager.isAutoEnabled = dto.autoFxAb
        FXBgQueueManager.isAutoEnabled = dto.autoFxBg
        settle(mixer)
    }

    /** After the triggers were replaced: no queue steps because one is high, and morphs carry on from what is on screen. */
    private fun settle(mixer: Mixer) {
        mixer.syncQueueTriggerPrevValues()

        holdUntilNextWave(mixer.deckA.morphController, mixer.randDeckA)
        holdUntilNextWave(mixer.deckB.morphController, mixer.randDeckB)
        holdUntilNextWave(mixer.deckBG.morphController, mixer.randDeckBG)
        holdUntilNextWave(mixer.deckPV.morphController, mixer.randDeckPV)
        holdUntilNextWave(mixer.morphControllerAll, mixer.randAll)
    }

    /**
     * The live MIDI side stays as it is: the learned control ([ModulatableParameter.mappedMidiId]) and its modulators. An incoming
     * modulator takes the id of the live one of the same source, so what is mapped to it (MIDI, OSC, a macro) stays mapped.
     */
    internal fun applyTrigger(p: ModulatableParameter, dto: StyleTriggerDto, keepIdleBase: Boolean = false) {
        val free = p.modulators.filterNotTo(mutableListOf(), ::isMidi)
        val incoming = domain(dto).map { mod ->
            val at = free.indexOfFirst { it.sourceId == mod.sourceId }
            if (at < 0) mod else mod.copy(id = free.removeAt(at).id)
        }
        replaceModulators(p, incoming)
        p.baseValue = if (keepIdleBase || dto.modulators.any { !it.bypassed }) dto.base.coerceIn(p.minClamp, p.maxClamp) else 0f
    }

    /** Puts [mods] in place of everything on [p] but the MIDI modulators, which stay as they are now. */
    private fun replaceModulators(p: ModulatableParameter, mods: List<CvModulator>) {
        val all = mods + p.modulators.filter(::isMidi)
        p.modulators.clear()
        p.modulators.addAll(all)
    }

    /**
     * Everything a [recall] changes, to undo it: the live modulators themselves (their ids keep what is mapped to them), the
     * crossfader's too since Auto mutes them, the bases and the Auto switches. Returns what puts it back.
     */
    fun snapshot(mixer: Mixer): () -> Unit {
        val saved = (triggers(mixer).map { it.second } + mixer.xfadeSpeed).map { Triple(it, it.modulators.toList(), it.baseValue) }
        val crossfade = mixer.crossfade.modulators.toList()
        val autoAb = PlayQueueManager.isAutoVJEnabled
        val autoBg = BgQueueManager.isAutoBGEnabled
        val autoTransitions = TransitionQueueManager.isAutoAdvanceEnabled
        val autoFxAb = FXQueueManager.isAutoEnabled
        val autoFxBg = FXBgQueueManager.isAutoEnabled
        return {
            for ((p, mods, base) in saved) {
                replaceModulators(p, mods.filterNot(::isMidi))
                p.baseValue = if (p === mixer.xfadeSpeed || mods.any { !isMidi(it) && !it.bypassed }) base else 0f
            }
            replaceModulators(mixer.crossfade, crossfade.filterNot(::isMidi))
            PlayQueueManager.isAutoVJEnabled = autoAb
            BgQueueManager.isAutoBGEnabled = autoBg
            TransitionQueueManager.isAutoAdvanceEnabled = autoTransitions
            FXQueueManager.isAutoEnabled = autoFxAb
            FXBgQueueManager.isAutoEnabled = autoFxBg
            settle(mixer)
        }
    }

    /**
     * Both ends of the morph become what is on screen, so wherever the trigger's wave is now, the picture holds until the wave next
     * reaches an end and a new target is rolled. The old ends would snap back to a look from before the recall.
     */
    internal fun holdUntilNextWave(morph: DeckMorphController, trigger: ModulatableParameter) {
        if (trigger.hasActiveModulator()) morph.initFromCurrentState()
    }
}
