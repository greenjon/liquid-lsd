package llm.slop.liquidlsd.ui

import llm.slop.liquidlsd.tour.Ui
import llm.slop.liquidlsd.midi.MidiLearnTarget
import imgui.ImGui
import imgui.flag.ImGuiCol
import imgui.flag.ImGuiMouseCursor
import llm.slop.liquidlsd.SessionContext
import llm.slop.liquidlsd.macro.MacroEngine
import llm.slop.liquidlsd.osc.OscLearnState
import llm.slop.liquidlsd.osc.OscMapModeState
import llm.slop.liquidlsd.osc.OscMappingManager
import llm.slop.liquidlsd.presets.DeckChange
import llm.slop.liquidlsd.presets.DeckOps
import llm.slop.liquidlsd.presets.DeckSlot
import llm.slop.liquidlsd.presets.GeneratorDefaults
import llm.slop.liquidlsd.rendering.Deck
import llm.slop.liquidlsd.rendering.ExternalVideoSource
import llm.slop.liquidlsd.rendering.GenomeMorph
import llm.slop.liquidlsd.rendering.SamplerStrategy
import llm.slop.liquidlsd.rendering.Mixer

/**
 * Widths of the Deck row's left control lines -- the single source for both the drawing in
 * [PerformanceDeckControls] and the space [PerformanceMatrixPanel] reserves for it, so the two
 * can't drift apart and push controls into the knob cluster.
 */
internal object DeckRowMetrics {
    const val GAP = 4f
    const val MODE_PILL_W = 28f
    /** Base width of the merged generator/preset badge, before adding the space the old
     *  separate preset combo used to occupy (see [genBadgeW]). */
    const val GEN_BADGE_BASE_W = 74f
    @Deprecated("Playqueue status removed from deck row")
    const val QUEUE_IDX_W = 0f
    @Deprecated("Inner gap removed from queue nav")
    const val QUEUE_INNER_GAP = 0f
    const val PV_BADGE_W = 56f
    /** Kebab menu button -- narrower than a square icon button, matching [FxChainHeader]'s ⋮. */
    const val KEBAB_W = 20f

    fun iconBtnW(ctrlH: Float): Float = ctrlH
    fun navBtnW(ctrlH: Float): Float = ((PV_BADGE_W - GAP) * 0.5f).coerceAtLeast(20f)

    /** `< >` queue navigation (Decks A, B, BG). */
    fun queueNavW(ctrlH: Float): Float = navBtnW(ctrlH) * 2f + GAP

    /**
     * Width of the single generator/preset badge -- absorbs the width once used by the
     * now-removed separate preset combo, so [row1Width] doesn't drift from what's drawn.
     */
    fun genBadgeW(comboW: Float): Float = GEN_BADGE_BASE_W + GAP + comboW

    fun growthSlack(ctrlH: Float): Float = 0f

    /**
     * Line 1 (SRC) width: pill, kebab, generator/preset badge, save, queue nav or PV's PREVIEW
     * badge (whichever is wider), and eject.
     * (Randomize die button is placed in the right wing above the FX ON button.)
     */
    fun row1Width(ctrlH: Float, comboW: Float): Float =
        MODE_PILL_W + GAP + KEBAB_W + GAP + genBadgeW(comboW) + GAP + iconBtnW(ctrlH) +
            GAP + maxOf(queueNavW(ctrlH), PV_BADGE_W) +
            GAP + iconBtnW(ctrlH)

    @Deprecated("Randomize die is now placed above the FX ON button in the right wing.", ReplaceWith("row1Width(ctrlH, comboW)"))
    fun row1Width(ctrlH: Float, comboW: Float, randomization: Boolean): Float = row1Width(ctrlH, comboW)
}

/**
 * Deck row controls (Deck A, B, BG, PV):
 * - Left controls, two stacked rows:
 *   Row 1 (SRC): [SRC] knob-assign pill, kebab, generator/preset badge, Save, queue navigation, eject;
 *   Row 2 (FX): [FX] knob-assign pill, kebab, chain name, Save, queue navigation, [1][2][3] slot pills.
 * - Right controls: Row 1 randomize die button (applies to both SRC and FX); Row 2 the FX ON button.
 */
internal class PerformanceDeckControls(private val ctx: PerformanceUiContext) {
    private val deckFxActions = HashMap<String, DeckFxActions>()

    /**
     * Strings a deck row would otherwise rebuild every frame: ImGui IDs (fixed per tag) and tooltips (rebuilt
     * only when the deck label or the badge's content changes). One instance per deck tag.
     */
    private class DeckStrings(tag: String) {
        val kebabId = "${Icons.MORE_VERTICAL}##perf_src_more_$tag"
        val badgeCtxId = "##perf_gen_badge_ctx_$tag"
        val badgeId = "##perf_gen_badge_$tag"
        val saveId = "${Icons.SAVE}##perf_src_save_$tag"
        val ejectId = "${Icons.EJECT}##perf_eject_$tag"
        val randId = "${Icons.DICES}##perf_rand_$tag"
        private val heldTag = tag
        private var heldCount = -1
        private var heldLabel = ""

        /** The held chip's label and id, rebuilt only when [count] changes. */
        fun heldId(count: Int): String {
            if (count != heldCount) { heldCount = count; heldLabel = "${Icons.PIN} $count##perf_held_$heldTag" }
            return heldLabel
        }
        val qPrevId = "◀##perf_q_prev_$tag"
        val qPrevCtxId = "perf_q_prev_ctx_$tag"
        val qNextId = "▶##perf_q_next_$tag"
        val qNextCtxId = "perf_q_next_ctx_$tag"

        private var label: String? = null
        var saveTip = ""; private set
        var ejectTip = ""; private set
        var randTip = ""; private set
        var fxTitle = ""; private set
        var emptyTip = ""; private set

        /** Rebuilds the label-derived strings when [deckLabel] differs from the last call. */
        fun ensureLabel(deckLabel: String) {
            if (deckLabel == label) return
            label = deckLabel
            saveTip = "Save $deckLabel's current source & parameters as a preset."
            ejectTip = "Eject: empty $deckLabel (its FX chain stays). Ctrl+Z can't undo it."
            randTip = "Randomize $deckLabel: the source's modulators and base values, Gain, zoom/rotation, the FX chain's Dry/Wet and its\neffects' inputs (only parameters with randomization enabled). Ctrl+Z undoes it."
            fxTitle = "$deckLabel FX"
            emptyTip = "$deckLabel is empty. Click to browse sources and presets for it in the list below (click again to stop)."
            badgeKeyLabel = null // the badge strings embed the label too
        }

        // Source badge: name + tooltip, rebuilt when the deck's content (not the frame) changes.
        private var badgeKeyLabel: String? = null
        private var badgeEmpty = false
        private var badgeExternal = false
        private var badgePreset: String? = null
        private var badgeDirty = false
        private var badgeSource = ""
        var genName = ""; private set
        /** The source a loaded preset plays, shown dimmed after [genName]; empty for a bare source. */
        var genSub = ""; private set
        var genTip = ""; private set

        fun updateBadge(deckLabel: String, empty: Boolean, external: Boolean, preset: String?, dirty: Boolean, sourceName: String) {
            if (badgeKeyLabel === label && badgeEmpty == empty && badgeExternal == external &&
                badgePreset == preset && badgeDirty == dirty && badgeSource == sourceName && label != null) return
            badgeKeyLabel = label; badgeEmpty = empty; badgeExternal = external
            badgePreset = preset; badgeDirty = dirty; badgeSource = sourceName
            genName = when {
                empty -> "${Icons.PLUS} Source"
                preset != null -> "$preset${if (dirty) " *" else ""}"
                else -> sourceName
            }
            genSub = if (!empty && preset != null) sourceName else ""
            val playing = if (genSub.isNotEmpty()) "Preset $genName, playing $genSub" else genName
            genTip = when {
                empty -> emptyTip
                external -> "External source: $genName ($deckLabel). Click to change the source in the list below (click again to stop)."
                else -> "$playing ($deckLabel). Click to browse sources and presets for it in the list below (click again to stop), right-click for defaults."
            }
        }
    }

    private val deckStrings = Array(PerfRows.DECK_TAGS.size) { DeckStrings(PerfRows.DECK_TAGS[it]) }

    // The A/B queue is shared: its arrows (on both the A and B rows) load into whichever deck is off-air, then fade to it.
    private val QUEUE_NEXT_TIP_A = "A/B Queue: load the next item into Deck A (off-air now) and fade to it. Same button on both rows."
    private val QUEUE_NEXT_TIP_B = "A/B Queue: load the next item into Deck B (off-air now) and fade to it. Same button on both rows."
    private val QUEUE_PREV_TIP_A = "A/B Queue: load the previous item into Deck A (off-air now) and fade to it. Same button on both rows."
    private val QUEUE_PREV_TIP_B = "A/B Queue: load the previous item into Deck B (off-air now) and fade to it. Same button on both rows."

    private fun stringsFor(tag: String): DeckStrings = deckStrings[PerfRows.DECK_TAGS.indexOf(tag).coerceAtLeast(0)]

    /** MIDI-mapping suffix + tooltip per learnable-button key, rebuilt only when that key's mapping changes. */
    private class NavTip { var mapping: Any? = null; var base = ""; var text = ""; var built = false }
    private val navTips = HashMap<String, NavTip>()
    private fun navTooltip(key: String, base: String, mapping: llm.slop.liquidlsd.midi.MidiControlMapping?): String {
        val tip = navTips.getOrPut(key) { NavTip() }
        if (!tip.built || tip.mapping != mapping || tip.base !== base) {
            tip.built = true
            tip.mapping = mapping
            tip.base = base
            tip.text = buildControlTooltip {
                header = base
                rightClick = "MIDI/OSC Learn"
                midi = midiMappingText(mapping)
            }
        }
        return tip.text
    }

    /**
     * Prev/next queue button shared by Decks A/B (A/B Queue) and BG (BG Queue): click triggers
     * [trigger] (or starts/cancels OSC learn in OSC map mode), draws the MIDI/OSC learn border, and
     * offers the right-click MIDI/OSC Learn/Clear menu. [btnId]/[ctxId] are the complete ImGui IDs.
     * Inline so [trigger] doesn't allocate a lambda per frame.
     */
    private inline fun learnableNavButton(
        session: SessionContext,
        mixer: Mixer,
        dl: imgui.ImDrawList,
        key: String,
        oscKey: String,
        glyph: String,
        btnId: String,
        ctxId: String,
        navBtnW: Float,
        ctrlH: Float,
        oscName: String,
        menuName: String,
        triggerLabel: String,
        tooltipBase: String,
        trigger: () -> Unit
    ) {
        val isMidiLearn = session.parametersState.isMidiTargetLearning(key)
        val isOscLearn = OscLearnState.isTargetLearning(oscKey)
        val midiMapping = session.midiMappingManager.getMappingForParameter(key)

        val x = ImGui.getCursorScreenPosX()
        val y = ImGui.getCursorScreenPosY()
        if (ButtonChrome.button(btnId, navBtnW, ctrlH)) {
            if (OscMapModeState.active) {
                if (isOscLearn) OscLearnState.cancelLearn() else OscLearnState.startLearn(oscKey, 0f, 1f, oscName)
            } else {
                trigger()
            }
        }
        if (isMidiLearn) {
            dl.addRect(x - 1f, y - 1f, x + navBtnW + 1f, y + ctrlH + 1f, TangoPalette.learnBorder(), 3f, 0, 1.5f)
        } else if (isOscLearn) {
            TangoPalette.drawOscLearnPulseBorder(dl, x - 1f, y - 1f, x + navBtnW + 1f, y + ctrlH + 1f)
        }
        pushOpenDropdownPadding()
        if (ImGui.beginPopupContextItem(ctxId)) {
            pushOpenDropdownFont()
            ImGui.textDisabled("$oscName ($glyph)")
            ImGui.separator()
            if (Ui.menuItem(triggerLabel)) {
                trigger()
            }
            ImGui.separator()
            if (isMidiLearn) {
                if (Ui.menuItem("${Icons.ALERT} Cancel MIDI Learn")) {
                    session.parametersState.midiLearnTarget = null
                }
            } else {
                if (Ui.menuItem("${Icons.SETTINGS} MIDI Learn ($menuName)")) {
                    session.parametersState.startMidiLearn(MidiLearnTarget.GlobalAction(key))
                }
            }
            if (midiMapping != null) {
                if (Ui.menuItem("${Icons.TRASH} Clear MIDI Mapping")) {
                    session.midiMappingManager.removeMapping(key)
                    session.midiMappingManager.saveActiveProfile()
                }
            }
            if (isOscLearn) {
                if (Ui.menuItem("${Icons.ALERT} Cancel OSC Learn")) {
                    OscLearnState.cancelLearn()
                }
            } else {
                if (Ui.menuItem("${Icons.ACTIVITY} OSC Learn ($menuName)")) {
                    OscLearnState.startLearn(oscKey, 0f, 1f, oscName)
                }
            }
            val oscAddress = OscMappingManager.getAddressForParameter(oscKey)
            if (Ui.menuItem("${Icons.TRASH} Clear OSC Mapping", null, false, oscAddress != null)) {
                OscMappingManager.removeMapping(oscAddress!!)
                OscMappingManager.saveActiveProfile()
            }
            popOpenDropdownFont()
            ImGui.endPopup()
        }
        popOpenDropdownPadding()
        itemTooltip(navTooltip(key, tooltipBase, midiMapping))
    }

    /**
     * Controls to the left of the knobs for Deck rows (Deck A, B, BG, PV), two stacked lines that each
     * span [rowW] and show one half ([pinned]: SRC or FX; the title badge's caption names it):
     * - Line 1: the long name box -- generator/preset (SRC) or FX chain / focused effect (FX). It stops
     *   [editW] + gap short so the caller can dock the Edit gear after it ([editW] = 0: no gear).
     * - Line 2 (SRC): kebab, Save, queue navigation (or PREVIEW for PV), eject -- stretched to fill the line.
     * - Line 2 (FX): see [FxChainHeader.drawControlLine].
     */
    fun drawDeckRowLeftControls(
        session: SessionContext,
        mixer: Mixer,
        parametersState: ParametersState,
        deckLabel: String,
        deck: Deck,
        startX: Float,
        row1Y: Float,
        row2Y: Float,
        ctrlH: Float,
        comboW: Float,
        rowW: Float,
        pinned: String,
        editW: Float = 0f
    ) {
        val gap = DeckRowMetrics.GAP
        val isDeckA = deck === mixer.deckA
        val isDeckB = deck === mixer.deckB
        val isDeckBG = deck === mixer.deckBG
        val isDeckPV = deck === mixer.deckPV
        val tag = when {
            isDeckA -> "A"
            isDeckB -> "B"
            isDeckBG -> "BG"
            else -> "PV"
        }
        val dl = ImGui.getWindowDrawList()
        val str = stringsFor(tag)
        str.ensureLabel(deckLabel)
        // A row shows one half only: SRC or FX.
        val isFx = pinned == "FX"
        val showSrc = pinned != "FX"
        val showFx = pinned != "SRC"
        val nameW = rowW - if (editW > 0f) editW + gap else 0f

        if (showSrc) {
            val activePreset = when {
                isDeckA -> session.presetManager.activePresetA
                isDeckB -> session.presetManager.activePresetB
                isDeckBG -> session.presetManager.activePresetBG
                else -> session.presetManager.activePresetPV
            }
            val isDirty = session.presetManager.isDeckDirty(deck, mixer)
            val isExternalVideo = deck.source is ExternalVideoSource

            // --- LINE 1: generator/preset name box ---------------------------------------------
            ImGui.setCursorScreenPos(startX, row1Y)
            ImGui.beginGroup()

            // Generator/preset badge -- click to Browse stock generators + saved presets
            val genBadgeW = nameW
            str.updateBadge(deckLabel, deck.isEmpty, isExternalVideo, activePreset, isDirty, deck.source.displayName)
            val genName = str.genName
            val genBorderCol = TangoPalette.BADGE_BORDER.u32()
            val genBgCol = TangoPalette.BADGE_BG.u32()
            val genTextCol = TangoPalette.BADGE_TEXT.u32()
            val curX = ImGui.getCursorScreenPosX()
            val curY = ImGui.getCursorScreenPosY()
            dl.addRectFilled(curX, curY, curX + genBadgeW, curY + ctrlH, genBgCol, 4f)
            dl.addRect(curX, curY, curX + genBadgeW, curY + ctrlH, genBorderCol, 4f, 0, 1f)

            session.uiTheme.withFont(UITheme.FontLevel.CAPTION) {
                // Name, then the preset's source dimmed ("curated-0001 · Fractal flame"); the source is dropped first, then the name elided.
                val maxW = genBadgeW - 8f
                val name = llm.slop.liquidlsd.ui.browser.PresetListPanel.elide(genName, maxW)
                val sub = if (str.genSub.isEmpty() || name != genName) "" else "  ·  ${str.genSub}"
                val nameW = ImGui.calcTextSize(name).x
                val subShown = if (sub.isEmpty()) "" else llm.slop.liquidlsd.ui.browser.PresetListPanel.elide(sub, maxW - nameW).takeIf { it.length > 4 } ?: ""
                val totalW = nameW + if (subShown.isEmpty()) 0f else ImGui.calcTextSize(subShown).x
                val tx = (curX + (genBadgeW - totalW) * 0.5f).coerceAtLeast(curX + 4f)
                val ty = curY + (ctrlH - ImGui.getTextLineHeight()) * 0.5f
                dl.addText(tx, ty, genTextCol, name)
                if (subShown.isNotEmpty()) dl.addText(tx + nameW, ty, ImGui.getColorU32(ImGuiCol.TextDisabled), subShown)
            }
            val canonicalBankId = MacroEngine.deckBankIdFor(deck, mixer) ?: MacroEngine.DECK_A
            if (ImGui.invisibleButton(str.badgeId, genBadgeW, ctrlH)) {
                parametersState.selectGen(canonicalBankId, deckLabel)
            }
            llm.slop.liquidlsd.tour.WidgetRegistry.note { str.badgeId.removePrefix("##") }
            if (DockOutline.selects(parametersState, canonicalBankId, ParametersState.BrowseTarget.Gen)) DockOutline.drawAroundLastItem(canonicalBankId)
            val sourceId = GeneratorDefaults.sourceIdFor(deck.source)
            val hasUserDef = GeneratorDefaults.hasUserDefault(sourceId)

            pushOpenDropdownPadding()
            if (ImGui.beginPopupContextItem(str.badgeCtxId)) {
                pushOpenDropdownFont()
                if (Ui.menuItem("Browse...")) {
                    parametersState.selectGen(canonicalBankId, deckLabel)
                }
                if (!isExternalVideo && Ui.menuItem("Save As...")) {
                    ctx.deckPresetController?.handleSaveDeck(mixer, deck, isDeckA, isSaveAs = true)
                }
                if (!deck.isEmpty && !isExternalVideo) {
                    ImGui.separator()
                    if (Ui.menuItem("Save as Default for ${deck.source.displayName}")) {
                        GeneratorDefaults.saveDefault(deck, canonicalBankId)
                    }
                    if (Ui.menuItem("Apply Default Now")) {
                        DeckSlot.of(deck, mixer)?.let { DeckOps.request(it, DeckChange.Source(deck.source, force = true)) }
                    }
                    if (hasUserDef && Ui.menuItem("Reset to Factory Default")) {
                        GeneratorDefaults.deleteDefault(sourceId)
                        DeckSlot.of(deck, mixer)?.let { DeckOps.request(it, DeckChange.Source(deck.source, force = true)) }
                    }
                }
                popOpenDropdownFont()
                ImGui.endPopup()
            }
            popOpenDropdownPadding()
            if (ImGui.isItemHovered()) {
                ImGui.setMouseCursor(ImGuiMouseCursor.Hand)
                val hoverBorderCol = TangoPalette.BADGE_HOVER_BORDER.u32()
                dl.addRect(curX, curY, curX + genBadgeW, curY + ctrlH, hoverBorderCol, 4f, 0, 1.5f)
            }
            itemTooltip(str.genTip)
            ImGui.endGroup()

            // --- LINE 2: the FX half's grid -- kebab, Save, prev/next (padded) -- then Eject right-aligned.
            // Buttons are the same size and x as on the FX line; PV has no queue, so its prev/next cells stay empty.
            ImGui.setCursorScreenPos(startX, row2Y)
            ImGui.beginGroup()
            val lineGap = FxChainHeader.LINE_GAP
            val flexW = FxChainHeader.cellW(rowW)

            if (ButtonChrome.button(str.kebabId, DeckRowMetrics.KEBAB_W, ctrlH)) {
                ImGui.openPopup(str.badgeCtxId)
            }
            itemTooltip("Source operations (Browse, Save As, defaults).")
            llm.slop.liquidlsd.tour.WidgetRegistry.note { str.kebabId.substringAfter("##") }

            ImGui.sameLine(0f, lineGap)

            // Save button -- save-if-possible, else Save As modal
            val saveBtnBg = when {
                isDirty -> TangoPalette.u32(TangoPalette.ALERT.dark)
                else -> TangoPalette.BUTTON_SOFT_BG.u32()
            }
            ButtonChrome.pushColor(saveBtnBg)
            session.uiTheme.withFont(UITheme.FontLevel.BODY) {
                if (isExternalVideo) ImGui.beginDisabled()
                if (ButtonChrome.button(str.saveId, flexW, ctrlH)) {
                    ctx.deckPresetController?.handleSaveDeck(mixer, deck, isDeckA, isSaveAs = false)
                }
                if (isExternalVideo) ImGui.endDisabled()
            }
            ImGui.popStyleColor(3)
            if (isExternalVideo) itemTooltip("A live stream isn't a file, so it can't be saved as a preset.", allowWhenDisabled = true)
            else itemTooltip(str.saveTip)
            llm.slop.liquidlsd.tour.WidgetRegistry.note { str.saveId.substringAfter("##") }

            ImGui.sameLine(0f, lineGap)

            // A/B Queue / BG Queue navigation (none on PV)
            val navBtnW = flexW
            if (!isDeckPV) ImGui.sameLine(0f, lineGap + FxChainHeader.ARROW_PAD)
            if (isDeckA || isDeckB) {
                learnableNavButton(session, mixer, dl, "Global/queuePrev", "Mixer/queuePrev", "◀", str.qPrevId, str.qPrevCtxId,
                    navBtnW, ctrlH, "A/B Queue Prev", "A/B Queue Prev", "Trigger Previous",
                    if (mixer.crossfade.value > 0f) QUEUE_PREV_TIP_A else QUEUE_PREV_TIP_B) { session.playQueueManager.triggerPrevious(mixer) }

                ImGui.sameLine(0f, lineGap)

                learnableNavButton(session, mixer, dl, "Global/queueNext", "Mixer/queueNext", "▶", str.qNextId, str.qNextCtxId,
                    navBtnW, ctrlH, "A/B Queue Next", "A/B Queue Next", "Trigger Next",
                    if (mixer.crossfade.value > 0f) QUEUE_NEXT_TIP_A else QUEUE_NEXT_TIP_B) { session.playQueueManager.triggerNext(mixer) }
            } else if (isDeckBG) {
                learnableNavButton(session, mixer, dl, "Global/bgQueuePrev", "Mixer/bgQueuePrev", "◀", "◀##perf_bg_prev", "perf_bg_prev_ctx",
                    navBtnW, ctrlH, "BG Queue Prev", "BG Queue Prev", "Trigger Previous",
                    "Advance to previous item in BG Queue.") { session.bgQueueManager.triggerPrevious(mixer) }

                ImGui.sameLine(0f, lineGap)

                learnableNavButton(session, mixer, dl, "Global/bgQueueNext", "Mixer/bgQueueNext", "▶", "▶##perf_bg_next", "perf_bg_next_ctx",
                    navBtnW, ctrlH, "BG Queue Next", "BG Queue Next", "Trigger Next",
                    "Advance to next item in BG Queue.") { session.bgQueueManager.triggerNext(mixer) }
            }

            // Eject Button, right-aligned to the line's last cell
            ImGui.setCursorScreenPos(startX + rowW - flexW, row2Y)
            val ejectBtnBg = TangoPalette.BUTTON_BG.u32()
            val ejectBtnHov = TangoPalette.EJECT_HOVER.u32()
            ImGui.pushStyleColor(ImGuiCol.Button, ejectBtnBg)
            ImGui.pushStyleColor(ImGuiCol.ButtonHovered, ejectBtnHov)
            session.uiTheme.withFont(UITheme.FontLevel.BODY) {
                if (ButtonChrome.button(str.ejectId, flexW, ctrlH)) {
                    UIManager.triggerDeckEject(deck, isDeckA = isDeckA, isDeckPV = isDeckPV)
                }
            }
            ImGui.popStyleColor(2)
            itemTooltip(str.ejectTip)
            llm.slop.liquidlsd.tour.WidgetRegistry.note { str.ejectId.substringAfter("##") }
            ImGui.endGroup()
        }

        // --- FX half: chain name line, then the chain controls line ------------------------
        if (showFx) {
            val deckChain = deck.fxChain
            val targetBank = ctx.targetBankIdFor(tag)
            val fxCanonicalBankId = MacroEngine.deckBankIdFor(deck, mixer) ?: MacroEngine.DECK_A
            val actions = deckFxActions.getOrPut(tag) { DeckFxActions() }.also {
                it.set(parametersState, deckLabel, fxCanonicalBankId)
            }

            ImGui.setCursorScreenPos(startX, row1Y)
            ImGui.beginGroup()
            FxChainHeader.drawNameLine(session, mixer, deckChain, targetBank, nameW, ctrlH, actions)
            ImGui.endGroup()

            ImGui.setCursorScreenPos(startX, row2Y)
            ImGui.beginGroup()
            FxChainHeader.drawControlLine(session, mixer, deckChain, targetBank, str.fxTitle, ctrlH, rowW, deck, actions)
            ImGui.endGroup()
        }
    }

    /**
     * Deck controls placed to the right of the knobs for Deck rows:
     * - Row 1 (above FX ON): Randomize die button, randomizing modulators & base values across
     *   both Visual Source and Insert FX.
     * - Row 2: the deck FX chain's FX ON button.
     */
    fun drawDeckRowRightControls(
        session: SessionContext,
        mixer: Mixer,
        parametersState: ParametersState,
        deckLabel: String,
        deck: Deck,
        startX: Float,
        row1Y: Float,
        row2Y: Float,
        ctrlH: Float,
        width: Float = 56f,
        pinned: String
    ) {
        val isDeckA = deckLabel.endsWith("A")
        val isDeckB = deckLabel.endsWith("B")
        val isDeckBG = deckLabel.endsWith("BG")
        val tag = when {
            isDeckA -> "A"
            isDeckB -> "B"
            isDeckBG -> "BG"
            else -> "PV"
        }

        val str = stringsFor(tag)
        str.ensureLabel(deckLabel)

        // Row 1: Randomize Die Button [ DICES ] (above FX ON button; applies to both SRC and FX). On a genome source
        // (Fractal Flame) the right part of the same footprint is the sampler-strategy picker.
        if (session.uiTheme.randomizationEnabled) {
            val genome = deck.source is GenomeMorph
            val pickW = if (genome) ctrlH else 0f
            val gap = if (genome) DeckRowMetrics.GAP else 0f
            val dieW = width - pickW - gap
            ImGui.setCursorScreenPos(startX, row1Y)
            ImGui.beginGroup()
            val randBtnBg = TangoPalette.RANDOM_BG.u32()
            val randBtnHov = TangoPalette.RANDOM_HOVER.u32()
            ImGui.pushStyleColor(ImGuiCol.Button, randBtnBg)
            ImGui.pushStyleColor(ImGuiCol.ButtonHovered, randBtnHov)
            session.uiTheme.withFont(UITheme.FontLevel.BODY) {
                if (ButtonChrome.button(str.randId, dieW, ctrlH)) {
                    ParametersUndo.pushRandomizeUndo(parametersState, mixer)
                    when {
                        isDeckA -> mixer.randomizeDeckA()
                        isDeckB -> mixer.randomizeDeckB()
                        isDeckBG -> mixer.randomizeDeckBG()
                        else -> mixer.randomizeDeckPV()
                    }
                }
            }
            ImGui.popStyleColor(2)
            itemTooltip(str.randTip)
            llm.slop.liquidlsd.tour.WidgetRegistry.note { str.randId.substringAfter("##") }
            if (genome) {
                ImGui.sameLine(0f, gap)
                drawStrategyPicker(session, deck, tag, pickW, ctrlH)
            }
            ImGui.endGroup()
        }

        // Row 2 of a SRC row: how many knobs a hand holds out of the Rand morph; a click hands them all back.
        if (pinned == "SRC") {
            val held = if (deck.morphController.running || mixer.morphControllerAll.running) deck.morphController.heldCount else 0
            if (held > 0) {
                ImGui.setCursorScreenPos(startX, row2Y)
                session.uiTheme.withFont(UITheme.FontLevel.BODY) {
                    if (ButtonChrome.button(str.heldId(held), width, ctrlH)) deck.morphController.releaseHolds()
                }
                itemTooltip("Parameters of $deckLabel you moved by hand while Rand was running. Rand leaves them alone.\nClick to hand them all back: each glides on when the wave next turns.\nThe die releases them too. Loading a preset or source releases the source's knobs, not the effects'.")
            }
        }

        // Row 2: the FX chain's FX ON button (a pinned SRC row has no FX half)
        if (pinned != "SRC") {
            ImGui.setCursorScreenPos(startX, row2Y)
            ImGui.beginGroup()
            FxChainHeader.drawFxOnButton(session, deck.fxChain, tag, ctrlH, width)
            ImGui.endGroup()
        }
    }

    private val STRATEGY_LETTER = mapOf(
        SamplerStrategy.RANDOM to "R", SamplerStrategy.MUTATE to "M", SamplerStrategy.POOL to "P", SamplerStrategy.BREED to "B"
    )
    private val STRATEGY_HELP = mapOf(
        SamplerStrategy.RANDOM to "Random: every new target is an unrelated new genome.",
        SamplerStrategy.MUTATE to "Mutate: the next target drifts away from the current one (strength = the Mutation parameter).",
        SamplerStrategy.POOL to "Pool: the next target is one of the kept offspring in the Garden.",
        SamplerStrategy.BREED to "Breed: the next target is a cross of two Garden offspring, then mutated."
    )

    /** Small button that opens the list of next-target strategies of a genome source; the letter shows the current one. */
    private fun drawStrategyPicker(session: SessionContext, deck: Deck, tag: String, w: Float, h: Float) {
        val controller = deck.morphController
        session.uiTheme.withFont(UITheme.FontLevel.BODY) {
            if (ButtonChrome.button("${STRATEGY_LETTER[controller.strategy]}##strategy_$tag", w, h)) ImGui.openPopup("##strategy_pop_$tag")
        }
        itemTooltip("Next-target strategy: ${controller.strategy.name.lowercase()}.\n${STRATEGY_HELP[controller.strategy]}\nClick to change; the die and the Rand morph use it.")
        if (ImGui.beginPopup("##strategy_pop_$tag")) {
            for (st in SamplerStrategy.entries) {
                if (Ui.selectable("${STRATEGY_LETTER[st]}  ${st.name.lowercase().replaceFirstChar { it.uppercase() }}", st == controller.strategy)) controller.strategy = st
                itemTooltip(STRATEGY_HELP.getValue(st))
            }
            ImGui.endPopup()
        }
    }
}
