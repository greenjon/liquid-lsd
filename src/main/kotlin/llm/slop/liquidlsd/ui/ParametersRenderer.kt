package llm.slop.liquidlsd.ui

import llm.slop.liquidlsd.midi.ParameterCellId
import llm.slop.liquidlsd.midi.MidiLearnTarget
import imgui.ImDrawList
import imgui.ImGui
import llm.slop.liquidlsd.notes.NotesManager
import llm.slop.liquidlsd.ui.Icons
import llm.slop.liquidlsd.parameters.ModulatableParameter
import llm.slop.liquidlsd.rendering.Mixer
import llm.slop.liquidlsd.rendering.SourceDocRegistry
import llm.slop.liquidlsd.models.ClipboardManager
import llm.slop.liquidlsd.models.CellClipboardData
import llm.slop.liquidlsd.models.RowClipboardData
import llm.slop.liquidlsd.models.toDto
import llm.slop.liquidlsd.osc.OscLearnState
import llm.slop.liquidlsd.osc.OscMapModeState
import llm.slop.liquidlsd.osc.OscMappingManager
import llm.slop.liquidlsd.ui.browser.BrowserRowMoreButton
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object ParametersRenderer {
    /**
     * The SourceDocRegistry description for a grid row. [paramKey] is "Mixer/<param>" for the mixer's own rows,
     * "Deck A/<param>" for a deck parameter, or "Deck A/<Source Name>/<param>" for a source parameter; [label] is
     * the row label, used as the parameter name when the key has no third segment.
     */
    internal fun paramDescription(paramKey: String, label: String): String {
        val keyParts = paramKey.split("/")
        if (keyParts.size == 2 && keyParts[0] == "Mixer") return SourceDocRegistry.getMixerParamDescription(keyParts[1])
        val sourceId = when {
            keyParts.size < 2 -> ""
            keyParts.size == 2 && keyParts[0].startsWith("Deck") -> "deck"
            // Map the display-name segment back to a source id
            else -> keyParts[1].lowercase().replace(" ", "_")
        }
        val paramName = if (keyParts.size >= 3) keyParts.drop(2).joinToString("/") else label
        return SourceDocRegistry.getParamDescription(sourceId, paramName)
    }


    /**
     * The rows [drawParamRow] drew since [RowScan.begin]: the Edit bay reads it after the grid to pre-select a
     * parameter (the first knob-bound row, else the first row) so Properties never opens empty.
     */
    object RowScan {
        private var active = false
        val keys = HashSet<String>()
        var first: Pair<String, ModulatableParameter>? = null
            private set
        var firstBound: Pair<String, ModulatableParameter>? = null
            private set

        fun begin() {
            active = true; keys.clear(); first = null; firstBound = null
        }

        fun end() { active = false }

        internal fun note(paramKey: String, param: ModulatableParameter, knobBound: Boolean) {
            if (!active) return
            keys.add(paramKey)
            if (first == null) first = paramKey to param
            if (knobBound && firstBound == null) firstBound = paramKey to param
        }
    }
    
    fun drawParamRow(session: llm.slop.liquidlsd.SessionContext, label: String,
        paramKey: String,
        param: ModulatableParameter,
        state: ParametersState,
        labelColW: Float,
        mixer: Mixer,
        gridStartX: Float,
        rowIndex: Int,
        getCvColumns: () -> List<String>,
        getColumnOffset: (String) -> Float,
        getCvColor: (String, Float) -> Int,
        onPushUndo: () -> Unit,
        extraMenuItems: (() -> Unit)? = null,
        descriptionOverride: String? = null,
        rowStartX: Float? = null
    ) {
        val metrics = GridMetrics.compute(session)
        val CELL = metrics.cell
        val CELL_PAD = metrics.cellPad
        val isEven = (rowIndex % 2 == 0)

        val rowScreenY = ImGui.getCursorScreenPosY()
        val lastVisibleCol = getCvColumns().lastOrNull() ?: if (session.uiTheme.showMidiCol) "midi" else "value"
        val rowWidth = labelColW + getColumnOffset(lastVisibleCol) + CELL + CELL_PAD * 0.5f

        ImGui.pushID(paramKey)

        val macroInfo = llm.slop.liquidlsd.macro.MacroEngine.findBaseBindingInfo(paramKey)
        val isMacroBound = macroInfo != null
        val metaInfo = if (isMacroBound || param.metaDrivenBy == null) null else llm.slop.liquidlsd.macro.MacroEngine.metaKnobBindingInfo(paramKey)
        val isMetaDriven = !isMacroBound && param.metaDrivenBy != null
        val oscMappedAddress = OscMappingManager.getAddressForParameter(paramKey)
        RowScan.note(paramKey, param, isMacroBound)

        val dl = ImGui.getWindowDrawList()
        if (isEven) {
            val stripeCol = TangoPalette.CELL_WASH.u32()
            dl.addRectFilled(gridStartX, rowScreenY, gridStartX + rowWidth, rowScreenY + CELL, stripeCol)
        }

        // Draw Electric Cyan accent bar on left edge and subtle tint across the row if bound to a macro
        if (isMacroBound || isMetaDriven) {
            val cyanAccent = ImGui.colorConvertFloat4ToU32(0.0f, 0.85f, 1.0f, 0.9f)
            val cyanTint = ImGui.colorConvertFloat4ToU32(0.0f, 0.85f, 1.0f, 0.06f)
            dl.addRectFilled(gridStartX, rowScreenY, gridStartX + rowWidth, rowScreenY + CELL, cyanTint)
            dl.addLine(gridStartX, rowScreenY + 1f, gridStartX, rowScreenY + CELL - 1f, cyanAccent, 2.5f)
        }

        // Row label
        val rowX = ImGui.getCursorPosX()
        val rowY = ImGui.getCursorPosY()
        
        var textH = 0f
        session.uiTheme.withFont(UITheme.FontLevel.TOOLTIP) {
            textH = ImGui.getTextLineHeight()
        }
        val cursorStartX = ImGui.getCursorPosX()
        val indent = ImGui.getCursorScreenPosX() - gridStartX
        val labelBtnW = labelColW - indent - CELL_PAD
        val kebabW = 20f
        val textBtnW = (labelBtnW - kebabW).coerceAtLeast(1f)

        ImGui.setCursorPosY(rowY)
        ImGui.invisibleButton("row_label_btn_$paramKey", textBtnW, CELL.coerceAtLeast(1f))
        llm.slop.liquidlsd.tour.WidgetRegistry.note { "cv_${paramKey}_label" }
        val isLabelHovered = ImGui.isItemHovered()

        val popupId = "row_menu_$paramKey"
        if (ImGui.isItemClicked(1)) {
            ImGui.openPopup(popupId)
        }
        if (ImGui.isItemClicked(0)) {
            state.select(ParameterCellId(paramKey, "value"), param)
            if (isMacroBound) {
                macroInfo?.control?.id?.let { ctrlId ->
                    llm.slop.liquidlsd.macro.MacroLearnState.selectedControlId = ctrlId
                }
            }
        }
        if (ImGui.isItemClicked(2)) {
            state.select(ParameterCellId(paramKey, "value"), param)
            onPushUndo()
            param.reset()
        }

        ImGui.sameLine(0f, 0f)
        ImGui.setCursorPosY(rowY)
        val isRowSelected = state.selectedCell?.paramKey == paramKey
        BrowserRowMoreButton.draw(
            popupId = popupId,
            isRowHovered = isLabelHovered,
            isSelected = isRowSelected,
            idSuffix = "grid_$paramKey",
            btnWidth = kebabW,
            btnHeight = CELL,
            tooltip = "Row options (Randomize, Copy/Paste, Reset, Notes)"
        )

        ImGui.setCursorPosX(cursorStartX)
        ImGui.setCursorPosY(rowY + (CELL - textH) * 0.5f)
        
        // Render label (with badges for macro-bound and/or OSC-mapped)
        if (isMacroBound || metaInfo != null) {
            val badge = "[${(macroInfo ?: metaInfo)!!.badgeLabel}]"
            session.uiTheme.withFont(UITheme.FontLevel.CAPTION) {
                ImGui.textColored(TangoPalette.LINKED_TEXT.u32(), badge)
            }
            ImGui.sameLine(0f, 4f)
        }
        if (oscMappedAddress != null) {
            session.uiTheme.withFont(UITheme.FontLevel.CAPTION) {
                ImGui.textColored(TangoPalette.ALERT.normal[0], TangoPalette.ALERT.normal[1], TangoPalette.ALERT.normal[2], 1.0f, "${Icons.ACTIVITY} OSC")
            }
            ImGui.sameLine(0f, 4f)
        }
        if (isMacroBound || isMetaDriven) {
            session.uiTheme.tooltipColored(TangoPalette.LINKED_TEXT.u32(), label)
        } else {
            session.uiTheme.tooltip(label)
        }

        if (isLabelHovered && session.uiTheme.tooltipsEnabled) {
            val key = paramKey.hashCode()
            showCustomTooltip(key, estimatedWidth = 320f, estimatedHeight = 120f) {
                if (isMacroBound) {
                    val info = macroInfo!!
                    ImGui.pushStyleColor(imgui.flag.ImGuiCol.Text, TangoPalette.LINKED_TEXT.u32())
                    ImGui.text("${Icons.LOCK} Target of ${info.controlName} [${info.badgeLabel}]")
                    ImGui.popStyleColor()
                    ImGui.textDisabled("Click row or VAL cell to edit the target.")
                    ImGui.separator()
                } else if (isMetaDriven) {
                    ImGui.pushStyleColor(imgui.flag.ImGuiCol.Text, TangoPalette.LINKED_TEXT.u32())
                    ImGui.text("${Icons.LOCK} Driven by its ${param.metaDrivenBy}" + (metaInfo?.let { " [${it.badgeLabel}]" } ?: ""))
                    ImGui.popStyleColor()
                    ImGui.separator()
                }
                if (oscMappedAddress != null) {
                    ImGui.pushStyleColor(imgui.flag.ImGuiCol.Text, TangoPalette.u32(TangoPalette.ALERT.normal))
                    ImGui.text("${Icons.ACTIVITY} OSC-mapped: $oscMappedAddress")
                    ImGui.popStyleColor()
                    ImGui.separator()
                }

                // Rich tooltip: name, range, default, description, user note
                val minVal = param.minClamp
                val maxVal = param.maxClamp

                val deckLabel = paramKey.substringBefore('/')

                val fmtAbs: (Float) -> String = { v ->
                    if (param.isAngle) "${"%,.1f".format(v * 180f / PI.toFloat())}°"
                    else ValueFormat.format(v, ValueFormat.scaleFor(param.minClamp, param.maxClamp))
                }

                val description = descriptionOverride ?: paramDescription(paramKey, label)
                val userNote = NotesManager.getParamNote(deckLabel, paramKey)

                ImGui.text(label)
                ImGui.separator()
                ImGui.textDisabled("Range: ${fmtAbs(minVal)} – ${fmtAbs(maxVal)}   Default: ${fmtAbs(param.defaultValue)}")
                if (description.isNotEmpty()) {
                    ImGui.separator()
                    ImGui.textWrapped(description)
                }
                if (userNote.isNotEmpty()) {
                    ImGui.spacing()
                    ImGui.pushStyleColor(imgui.flag.ImGuiCol.Text, 1.0f, 0.85f, 0.4f, 1.0f)
                    ImGui.textWrapped("${Icons.NOTE} $userNote")
                    ImGui.popStyleColor()
                }
            }
        }
        pushOpenDropdownPadding()
        if (ImGui.beginPopup(popupId)) {
            pushOpenDropdownFont()
            if (session.uiTheme.randomizationEnabled) {
                if (param.isRandomizeDisabled) {
                    ImGui.pushStyleColor(imgui.flag.ImGuiCol.Text, TangoPalette.TEXT_DIM.u32())
                    ImGui.menuItem("Randomize row (Disabled)")
                    ImGui.popStyleColor()
                    itemTooltip(llm.slop.liquidlsd.rendering.Mixer.FORBIDDEN_RANDOMIZE_TOOLTIP)
                } else {
                    if (ImGui.menuItem("Randomize row")) {
                        onPushUndo()
                        val randomized = param.modulators.map { it.randomizeActiveValues(seqBipolar = param.minClamp < 0f) }
                        param.modulators.clear()
                        param.modulators.addAll(randomized)
                        param.randomizeBaseValue()
                    }
                }
                ImGui.separator()
            }
            if (ImGui.menuItem("Copy Row Modulations")) {
                ClipboardManager.rowClipboard = RowClipboardData(paramKey, param.toDto())
            }
            val hasRowClip = ClipboardManager.rowClipboard != null
            if (ImGui.menuItem("Paste Row Modulations", null, false, hasRowClip)) {
                onPushUndo()
                ClipboardManager.rowClipboard?.let { ClipboardManager.applyRowClipboard(param, it, mixer) }
            }
            ImGui.separator()
            if (param.modulators.isNotEmpty()) {
                val allBypassed = param.modulators.all { it.bypassed }
                val muteItemLabel = if (allBypassed) "Unmute all modulators" else "Mute all modulators"
                if (ImGui.menuItem(muteItemLabel)) {
                    onPushUndo()
                    val targetBypassed = !allBypassed
                    val updated = param.modulators.map { it.copy(bypassed = targetBypassed) }
                    param.modulators.clear()
                    param.modulators.addAll(updated)
                    if (!targetBypassed && paramKey == "Mixer/crossfade") mixer.onCrossfadeCvUnmuted()
                }
            }
            if (ImGui.menuItem("Reset Parameter to Default")) {
                // The plain undo step only holds modulators, and a reset also drops the value and its randomize range.
                val base = param.baseValue; val lo = param.baseMin; val hi = param.baseMax; val rand = param.randomizeBase
                ParametersUndo.pushUndoState(state, mixer) {
                    param.baseValue = base; param.baseMin = lo; param.baseMax = hi; param.randomizeBase = rand
                }
                param.reset()
            }
            if (ImGui.menuItem("Clear all CVs")) {
                onPushUndo()
                param.modulators.clear()
            }
            val hasMidiMap = session.midiMappingManager.hasMapping(paramKey)
            if (ImGui.menuItem("Clear MIDI Mapping", null, false, hasMidiMap)) {
                session.midiMappingManager.removeMapping(paramKey)
                session.midiMappingManager.saveActiveProfile()
            }
            if (OscLearnState.isTargetLearning(paramKey)) {
                if (ImGui.menuItem("${Icons.ALERT} Cancel OSC Learn")) {
                    OscLearnState.cancelLearn()
                }
            } else {
                if (ImGui.menuItem(if (macroInfo != null) "${Icons.ACTIVITY} OSC Learn (locked by ${macroInfo.badgeLabel})" else "${Icons.ACTIVITY} OSC Learn", "", false, macroInfo == null)) {
                    OscLearnState.startLearn(paramKey, param.minClamp, param.maxClamp, label)
                }
            }
            val oscAddress = OscMappingManager.getAddressForParameter(paramKey)
            if (ImGui.menuItem("${Icons.TRASH} Clear OSC Mapping", null, false, oscAddress != null)) {
                OscMappingManager.removeMapping(oscAddress!!)
                OscMappingManager.saveActiveProfile()
            }
            ImGui.separator()
            // Note editing: derive deckLabel from paramKey
            val deckLabelForNote = paramKey.split("/").firstOrNull() ?: ""
            val existingNote = NotesManager.getParamNote(deckLabelForNote, paramKey)
            val noteLabel = if (existingNote.isNotEmpty()) "${Icons.NOTE} Edit Parameter Note..." else "${Icons.NOTE} Add Parameter Note..."
            if (ImGui.menuItem(noteLabel)) {
                NoteEditorModal.request(NoteContext.Param(deckLabelForNote, paramKey, label))
            }
            if (extraMenuItems != null) {
                ImGui.separator()
                extraMenuItems()
            }
            popOpenDropdownFont()
            ImGui.endPopup()
        }
        popOpenDropdownPadding()
        ImGui.setCursorPosY(rowY)
        val r = CELL * 0.5f

        // 1. VALUE Cell
        drawValueCell(session, dl, param, paramKey, label, state, mixer, gridStartX, labelColW, rowScreenY, CELL, r,
            getColumnOffset, onPushUndo)

        // 2. MIDI Cell
        if (session.uiTheme.showMidiCol) {
            drawMidiCell(session, dl, param, paramKey, state, mixer, gridStartX, labelColW, rowScreenY, CELL, r,
                getColumnOffset, onPushUndo)
        }

        // 3. CV Cells
        val cvCols = getCvColumns()
        for (cvId in cvCols) {
            drawCvCell(session, dl, param, paramKey, cvId, state, mixer, gridStartX, labelColW, rowScreenY, CELL, r,
                getColumnOffset, onPushUndo)
        }

        ImGui.popID()
        ImGui.setCursorPos(rowStartX ?: rowX, rowY + CELL)
    }

    // ── Cell helpers ──────────────────────────────────────────────────────────

    private fun drawValueCell(
        session: llm.slop.liquidlsd.SessionContext,
        dl: ImDrawList,
        param: llm.slop.liquidlsd.parameters.ModulatableParameter,
        paramKey: String,
        label: String,
        state: ParametersState,
        mixer: llm.slop.liquidlsd.rendering.Mixer,
        gridStartX: Float, labelColW: Float, rowScreenY: Float,
        CELL: Float, r: Float,
        getColumnOffset: (String) -> Float,
        onPushUndo: () -> Unit
    ) {
        val valX = gridStartX + labelColW + getColumnOffset("value")
        val valY = rowScreenY
        val isValSelected = state.selectedCell?.paramKey == paramKey && (state.selectedCell?.cvSourceId == "value" || state.selectedCell?.cvSourceId == "final")

        val isMacroLearning = llm.slop.liquidlsd.macro.MacroLearnState.isLearning()
        val macroInfo = llm.slop.liquidlsd.macro.MacroEngine.findBaseBindingInfo(paramKey)
        val isMacroBound = macroInfo != null
        val metaOwner = if (isMacroBound) null else param.metaDrivenBy
        val isLocked = isMacroBound || metaOwner != null

        ImGui.setCursorScreenPos(valX, valY)
        ImGui.invisibleButton("##value_cell", CELL.coerceAtLeast(1f), CELL.coerceAtLeast(1f))
        llm.slop.liquidlsd.tour.WidgetRegistry.note { "cv_${paramKey}_val" }
        val isValHovered = ImGui.isItemHovered()
        if (ImGui.isItemClicked(0)) {
            if (isMacroLearning) {
                llm.slop.liquidlsd.macro.MacroLearnState.bindTarget(
                    bank = llm.slop.liquidlsd.macro.MacroEngine.bankForParamPath(paramKey),
                    targetType = llm.slop.liquidlsd.macro.MacroTargetType.PARAM_BASE_VALUE,
                    parameterId = paramKey,
                    minVal = param.minClamp,
                    maxVal = param.maxClamp
                )
            } else if (OscMapModeState.active && !isMacroBound) {
                if (OscLearnState.isTargetLearning(paramKey)) {
                    OscLearnState.cancelLearn()
                } else {
                    OscLearnState.startLearn(paramKey, param.minClamp, param.maxClamp, label)
                }
            } else {
                state.select(ParameterCellId(paramKey, "value"), param)
                if (isMacroBound) {
                    macroInfo?.control?.id?.let { ctrlId ->
                        llm.slop.liquidlsd.macro.MacroLearnState.selectedControlId = ctrlId
                    }
                }
            }
        }
        val isRightClicked = ImGui.isItemClicked(1)
        val isMiddleClicked = ImGui.isItemClicked(2)
        if ((isRightClicked || isMiddleClicked) && !isMacroLearning) {
            state.select(ParameterCellId(paramKey, "value"), param)
            if (param.modulators.isNotEmpty()) {
                onPushUndo()
                val allBypassed = param.modulators.all { it.bypassed }
                val targetBypassed = !allBypassed
                val updated = param.modulators.map { it.copy(bypassed = targetBypassed) }
                param.modulators.clear()
                param.modulators.addAll(updated)
                if (!targetBypassed && paramKey == "Mixer/crossfade") mixer.onCrossfadeCvUnmuted()
            } else if (isMiddleClicked && !isLocked) {
                onPushUndo()
                param.reset()
            }
        }
        if (isValHovered && session.uiTheme.tooltipsEnabled) {
            val tipText = when {
                isMacroLearning ->
                    "Add Target: Click to make this parameter's base value a target of the armed macro knob."
                isMacroBound -> {
                    val info = macroInfo!!
                    "Locked: Driven by ${info.controlName} [${info.badgeLabel}].\nClick to select its macro and edit the target in the Modulation column."
                }
                metaOwner != null ->
                    "Locked: Driven by its $metaOwner" +
                        (llm.slop.liquidlsd.macro.MacroEngine.metaKnobBindingInfo(paramKey)?.let { " [${it.badgeLabel}]" } ?: "") +
                        ".\nEdit the Value in the Edit view to move the knob, or uncheck this target in the slot's Metaknob targets to edit it by hand."
                param.modulators.isNotEmpty() -> {
                    val allBypassed = param.modulators.all { it.bypassed }
                    val action = if (allBypassed) "unmute" else "mute"
                    "Base parameter value.\nClick to configure bounds. Right-click or middle-click to $action all modulators for row."
                }
                param.modulatorFilter != null ->
                    "Base parameter value.\nClick to configure bounds/default values. Middle-click to reset.\n\nNote: Modulators for this parameter are conditionally filtered.\nWhen AUTO-VJ is OFF, LFO, Audio, and CV modulators are bypassed.\nMIDI CC remains active."
                else ->
                    "Base parameter value.\nClick to configure bounds and default values. Middle-click to reset."
            }
            val stepsNote = param.steps?.takeIf { !isMacroLearning && !isMacroBound && metaOwner == null }
                ?.let { "\n\nStepped: $it choices. Modulation snaps to the nearest one." } ?: ""
            showTooltip(tipText + stepsNote, (valX.toInt() shl 16) xor (valY.toInt() and 0xFFFF))
        }

        val isOscLearningThis = OscLearnState.isTargetLearning(paramKey)
        val pulseAlpha = if (isMacroLearning || isOscLearningThis) {
            (kotlin.math.sin(llm.slop.liquidlsd.utils.TimeSource.getEpochMillis() * 0.008) * 0.35 + 0.65).toFloat()
        } else 1.0f

        val bgCol = when {
            isMacroLearning -> ImGui.colorConvertFloat4ToU32(0.0f, 0.5f, 0.7f, 0.25f * pulseAlpha)
            isOscLearningThis -> ImGui.colorConvertFloat4ToU32(TangoPalette.ALERT.normal[0], TangoPalette.ALERT.normal[1], TangoPalette.ALERT.normal[2], 0.25f * pulseAlpha)
            isLocked       -> ImGui.colorConvertFloat4ToU32(0.1f, 0.4f, 0.6f, 0.4f)
            isValSelected  -> ImGui.colorConvertFloat4ToU32(0.15f, 0.4f, 0.6f, 1f)
            else           -> TangoPalette.CELL_WASH.u32()
        }
        val borderCol = when {
            isMacroLearning -> ImGui.colorConvertFloat4ToU32(0.0f, 0.95f, 1.0f, pulseAlpha)
            isOscLearningThis -> TangoPalette.u32(TangoPalette.ALERT.normal, pulseAlpha)
            isLocked       -> ImGui.colorConvertFloat4ToU32(0.2f, 0.85f, 1.0f, 0.9f)
            isValSelected  -> ImGui.colorConvertFloat4ToU32(0.3f, 0.7f, 1.0f, 1f)
            else           -> ImGui.colorConvertFloat4ToU32(0.2f, 0.2f, 0.2f, 1f)
        }
        val cellColor = CvTheme.getThemeColor("value")

        drawKnobMeter(
            session = session,
            dl = dl, x = valX, y = valY, r = r,
            value = param.value, min = param.minClamp, max = param.maxClamp,
            meterType = param.meterType, steps = param.steps,
            baseValue = param.baseValue,
            baseMin = if (session.uiTheme.randomizationEnabled && param.randomizeBase) param.baseMin else null,
            baseMax = if (session.uiTheme.randomizationEnabled && param.randomizeBase) param.baseMax else null,
            color = cellColor, bgCol = bgCol, borderCol = borderCol,
            isHovered = isValHovered
        )
        if (isMacroBound) drawMacroRangeArcs(dl, valX, valY, r, param, paramKey)
    }

    /**
     * Outer ring showing where macro knobs drive [param]'s base value: the selected knob's min→max
     * travel in bright cyan with a live dot, other knobs of the selected knob's bank dimmed.
     * Skipped for wrap-around (ENDLESS) meters.
     */
    private fun drawMacroRangeArcs(
        dl: ImDrawList, x: Float, y: Float, r: Float,
        param: ModulatableParameter,
        paramKey: String
    ) {
        val type = param.meterType
        if (type == llm.slop.liquidlsd.parameters.MeterType.ENDLESS) return
        val selectedId = llm.slop.liquidlsd.macro.MacroLearnState.selectedControlId ?: return
        val infos = llm.slop.liquidlsd.macro.MacroEngine.baseBindingInfos(paramKey)
        if (infos.isEmpty()) return
        val range = param.maxClamp - param.minClamp
        if (range == 0f) return

        val scale = r / 17.5f
        val ringR = (r - 2f * scale).coerceAtLeast(3f)
        val stroke = (2f * scale).coerceIn(1.5f, 4f)
        val aMin = PI.toFloat() * 0.75f
        val span = PI.toFloat() * 1.5f
        fun angleOf(v: Float) = aMin + ((v - param.minClamp) / range).coerceIn(0f, 1f) * span

        val selectedBank = llm.slop.liquidlsd.macro.MacroEngine.bankKeyOfControl(selectedId)
        val cx = x + r
        val cy = y + r
        for (info in infos) {
            val isSelected = info.control.id == selectedId
            if (!isSelected && (selectedBank == null || info.bankKey != selectedBank)) continue
            val b = info.binding
            val a0 = angleOf(minOf(b.minVal, b.maxVal))
            val a1 = angleOf(maxOf(b.minVal, b.maxVal))
            val alpha = (if (isSelected) 0.95f else 0.3f) * (if (b.enabled) 1f else 0.5f)
            dl.pathArcTo(cx, cy, ringR, a0, a1.coerceAtLeast(a0 + 0.02f), 16)
            dl.pathStroke(ImGui.colorConvertFloat4ToU32(0.2f, 0.85f, 1f, alpha), 0, stroke)
            if (isSelected && b.enabled) {
                val la = angleOf(llm.slop.liquidlsd.macro.MacroCurve.mapToRange(info.control.value, b))
                dl.addCircleFilled(cx + ringR * cos(la), cy + ringR * sin(la), stroke * 1.2f, ImGui.colorConvertFloat4ToU32(1f, 0.88f, 0.2f, 1f))
            }
        }
    }

    private fun drawMidiCell(
        session: llm.slop.liquidlsd.SessionContext,
        dl: ImDrawList,
        param: llm.slop.liquidlsd.parameters.ModulatableParameter,
        paramKey: String,
        state: ParametersState,
        mixer: llm.slop.liquidlsd.rendering.Mixer,
        gridStartX: Float, labelColW: Float, rowScreenY: Float,
        CELL: Float, r: Float,
        getColumnOffset: (String) -> Float,
        onPushUndo: () -> Unit
    ) {
        val midiX = gridStartX + labelColW + getColumnOffset("midi")
        val midiY = rowScreenY
        val midiCellId = ParameterCellId(paramKey, "midi")
        val isMidiSelected = state.selectedCell == midiCellId

        val midiMods = param.modulators.filter { it.sourceId.startsWith("midi_cc_") || it.sourceId.startsWith("midi_note_") }
        val hasMidiMod = midiMods.any { mod ->
            val isAllowed = param.modulatorFilter?.invoke(mod) ?: true
            isAllowed && !mod.bypassed
        }
        val isMidiBypassed = midiMods.isNotEmpty() && midiMods.all { mod ->
            val isAllowed = param.modulatorFilter?.invoke(mod) ?: true
            !isAllowed || mod.bypassed
        }
        val isMidiTarget = state.midiLearnTarget?.let {
            it is MidiLearnTarget.GridCell && it.cellId == midiCellId
        } ?: false

        ImGui.setCursorScreenPos(midiX, midiY)
        ImGui.invisibleButton("##midi_cell", CELL.coerceAtLeast(1f), CELL.coerceAtLeast(1f))
        llm.slop.liquidlsd.tour.WidgetRegistry.note { "cv_${paramKey}_midi" }
        val isCellHovered = ImGui.isItemHovered()
        if (isCellHovered && session.uiTheme.tooltipsEnabled) {
            val details = if (hasMidiMod || isMidiBypassed) {
                val targets = midiMods.joinToString(", ") {
                    if (it.sourceId.startsWith("midi_note_")) "Note " + it.sourceId.removePrefix("midi_note_")
                    else "CC " + it.sourceId.removePrefix("midi_cc_")
                }
                "Mapped to MIDI: $targets\nClick to edit MIDI settings in the Modulation column. Middle-click to mute or unmute."
            } else if (isMidiTarget) {
                "Waiting for MIDI Note/CC... Move a knob, fader, or press a pad."
            } else {
                "No MIDI mapping. Click to configure MIDI Learn & settings in the Modulation column."
            }
            showTooltip(details, (midiX.toInt() shl 16) xor (midiY.toInt() and 0xFFFF))
        }
        if (ImGui.isItemClicked(0)) {
            state.select(midiCellId, param)
        }
        if (ImGui.isItemClicked(2)) {
            state.select(midiCellId, param)
            if (midiMods.isNotEmpty()) {
                onPushUndo()
                val allBypassed = midiMods.all { it.bypassed }
                val targetBypassed = !allBypassed
                val updated = param.modulators.map {
                    if (it.sourceId.startsWith("midi_cc_") || it.sourceId.startsWith("midi_note_")) it.copy(bypassed = targetBypassed) else it
                }
                param.modulators.clear()
                param.modulators.addAll(updated)
            }
        }
        pushOpenDropdownPadding()
        if (ImGui.beginPopupContextItem("midi_cell_menu_$paramKey")) {
            pushOpenDropdownFont()
            if (midiMods.isNotEmpty()) {
                if (ImGui.menuItem("Clear MIDI Modulator")) {
                    onPushUndo()
                    param.modulators.removeAll(midiMods)
                }
                if (ImGui.menuItem(if (isMidiBypassed) "Unmute MIDI Modulator" else "Mute MIDI Modulator")) {
                    onPushUndo()
                    val updated = param.modulators.map {
                        if (it.sourceId.startsWith("midi_cc_") || it.sourceId.startsWith("midi_note_")) it.copy(bypassed = !it.bypassed) else it
                    }
                    param.modulators.clear()
                    param.modulators.addAll(updated)
                }
            }
            popOpenDropdownFont()
            ImGui.endPopup()
        }
        popOpenDropdownPadding()

        val bgCol = when {
            isMidiTarget   -> ImGui.colorConvertFloat4ToU32(0.0f, 0.4f, 0.5f, 1f)
            isMidiSelected -> ImGui.colorConvertFloat4ToU32(0.15f, 0.4f, 0.6f, 1f)
            hasMidiMod     -> ImGui.colorConvertFloat4ToU32(0.05f, 0.15f, 0.2f, 1f)
            else           -> TangoPalette.CELL_WASH.u32()
        }
        val borderCol = when {
            isMidiTarget   -> ImGui.colorConvertFloat4ToU32(0.0f, 0.8f, 1.0f, 1f)
            isMidiSelected -> ImGui.colorConvertFloat4ToU32(0.3f, 0.7f, 1.0f, 1f)
            hasMidiMod     -> ImGui.colorConvertFloat4ToU32(0.2f, 0.5f, 0.7f, 0.8f)
            else           -> ImGui.colorConvertFloat4ToU32(0.2f, 0.2f, 0.2f, 1f)
        }
        val cellColor = CvTheme.getThemeColor("midi")

        if (hasMidiMod || isMidiBypassed) {
            val isBipolar = param.minClamp < 0f
            val liveVal = llm.slop.liquidlsd.cv.getCombinedEffectiveValue(previewModulators(midiMods), isBipolar, includeBypassed = true)
            val displayValue = if (isBipolar) {
                val halfRange = (param.maxClamp - param.minClamp) / 2f
                param.minClamp + halfRange + liveVal * halfRange
            } else {
                param.minClamp + liveVal * (param.maxClamp - param.minClamp)
            }
            drawKnobMeter(
                session = session,
                dl = dl, x = midiX, y = midiY, r = r,
                value = displayValue, min = param.minClamp, max = param.maxClamp,
                meterType = param.meterType, steps = param.steps,
                baseValue = null, baseMin = null, baseMax = null,
                color = cellColor,
                bgCol = bgCol, borderCol = borderCol,
                isBypassed = isMidiBypassed,
                isHovered = isCellHovered
            )
        } else {
            dl.addRectFilled(midiX, midiY, midiX + CELL, midiY + CELL, bgCol, 3f)
            if (isCellHovered) {
                dl.addRectFilled(midiX, midiY, midiX + CELL, midiY + CELL, TangoPalette.HOVER_OVERLAY.u32(), 3f)
            }
            val border = if (isCellHovered) TangoPalette.HOVER_BORDER.u32() else borderCol
            dl.addRect(midiX, midiY, midiX + CELL, midiY + CELL, border, 3f)
        }
    }

    private fun drawCvCell(
        session: llm.slop.liquidlsd.SessionContext,
        dl: ImDrawList,
        param: llm.slop.liquidlsd.parameters.ModulatableParameter,
        paramKey: String,
        cvId: String,
        state: ParametersState,
        mixer: llm.slop.liquidlsd.rendering.Mixer,
        gridStartX: Float, labelColW: Float, rowScreenY: Float,
        CELL: Float, r: Float,
        getColumnOffset: (String) -> Float,
        onPushUndo: () -> Unit
    ) {
        val cellId = ParameterCellId(paramKey, cvId)
        val isSelected = state.selectedCell == cellId
        val activeMods = when (cvId) {
            "audio"   -> param.modulators.filter { llm.slop.liquidlsd.cv.isAudioSource(it.sourceId) }
            else      -> param.modulators.filter { it.sourceId == cvId }
        }
        val hasModulator = activeMods.any { mod ->
            val isAllowed = param.modulatorFilter?.invoke(mod) ?: true
            isAllowed && !mod.bypassed
        }
        val isBypassed = activeMods.isNotEmpty() && activeMods.all { mod ->
            val isAllowed = param.modulatorFilter?.invoke(mod) ?: true
            !isAllowed || mod.bypassed
        }

        val x = gridStartX + labelColW + getColumnOffset(cvId)
        val y = rowScreenY
        val isTarget = state.midiLearnTarget?.let {
            it is MidiLearnTarget.GridCell && it.cellId == cellId
        } ?: false

        ImGui.setCursorScreenPos(x, y)
        ImGui.invisibleButton("##cell_$cvId", CELL.coerceAtLeast(1f), CELL.coerceAtLeast(1f))
        llm.slop.liquidlsd.tour.WidgetRegistry.note { "cv_${paramKey}_$cvId" }
        val isCellHovered = ImGui.isItemHovered()

        if (isCellHovered && session.uiTheme.tooltipsEnabled) {
            val isFiltered = param.modulatorFilter != null && activeMods.any { param.modulatorFilter?.invoke(it) == false }
            val modSource = when (cvId) {
                "lfo"     -> "LFO"
                "seq"     -> "Step Sequencer"
                "audio"   -> "Audio"
                else      -> cvId
            }
            showTooltip(buildControlTooltip {
                header = "$modSource modulation"
                status = when {
                    isFiltered   -> "Bypassed while Auto-VJ is off."
                    hasModulator -> "On: modulating this parameter."
                    isBypassed   -> "Muted (the scope stays live)."
                    else         -> "None yet."
                }
                leftClick = "select it and edit it in the Modulation column"
                middleClick = when {
                    activeMods.isEmpty() -> "add one"
                    activeMods.all { it.bypassed } -> "unmute"
                    else -> "mute"
                }
                rightClick = "for copy, paste, clear and mute"
            }, (x.toInt() shl 16) xor (y.toInt() and 0xFFFF))
        }
        if (ImGui.isItemClicked(0)) {
            state.select(cellId, param)
        }
        if (ImGui.isItemClicked(2)) {
            state.select(cellId, param)
            if (activeMods.isNotEmpty()) {
                onPushUndo()
                val allBypassed = activeMods.all { it.bypassed }
                val targetBypassed = !allBypassed
                val updated = param.modulators.map { mod ->
                    if (activeMods.any { it.id == mod.id }) mod.copy(bypassed = targetBypassed) else mod
                }
                param.modulators.clear()
                param.modulators.addAll(updated)
                if (!targetBypassed && paramKey == "Mixer/crossfade") mixer.onCrossfadeCvUnmuted()
            } else {
                onPushUndo()
                val defaultSource = when (cvId) {
                    "audio"   -> "audio_amp"
                    else      -> cvId
                }
                val defaultDepth = 1.0f
                param.modulators.add(llm.slop.liquidlsd.parameters.CvModulator(sourceId = defaultSource, depth = defaultDepth, bypassed = false))
                if (paramKey == "Mixer/crossfade") mixer.onCrossfadeCvUnmuted()
            }
        }
        pushOpenDropdownPadding()
        if (ImGui.beginPopupContextItem("cell_menu_$paramKey-$cvId")) {
            pushOpenDropdownFont()
            if (ImGui.menuItem("Copy Cell Modulators")) {
                ClipboardManager.cellClipboard = CellClipboardData(paramKey, cvId, activeMods.map { it.toDto() })
            }
            val hasCellClip = ClipboardManager.cellClipboard != null
            if (ImGui.menuItem("Paste Modulator(s)", null, false, hasCellClip)) {
                onPushUndo()
                ClipboardManager.cellClipboard?.let { ClipboardManager.applyCellClipboard(param, cvId, it) }
                if (paramKey == "Mixer/crossfade") mixer.onCrossfadeCvUnmuted()
            }
            if (activeMods.isNotEmpty()) {
                if (ImGui.menuItem("Clear Modulator(s)")) {
                    onPushUndo()
                    param.modulators.removeAll(activeMods)
                }
                if (ImGui.menuItem(if (isBypassed) "Unmute Modulator(s)" else "Mute Modulator(s)")) {
                    onPushUndo()
                    val nextBypassed = !isBypassed
                    val updated = param.modulators.map { mod ->
                        if (activeMods.any { it.id == mod.id }) mod.copy(bypassed = nextBypassed) else mod
                    }
                    param.modulators.clear()
                    param.modulators.addAll(updated)
                    if (!nextBypassed && paramKey == "Mixer/crossfade") mixer.onCrossfadeCvUnmuted()
                }
            }
            popOpenDropdownFont()
            ImGui.endPopup()
        }
        popOpenDropdownPadding()

        val bgCol = when {
            isTarget     -> ImGui.colorConvertFloat4ToU32(0.0f, 0.4f, 0.5f, 1f)
            isSelected   -> ImGui.colorConvertFloat4ToU32(0.15f, 0.4f, 0.6f, 1f)
            hasModulator -> ImGui.colorConvertFloat4ToU32(0.05f, 0.15f, 0.2f, 1f)
            else         -> TangoPalette.CELL_WASH.u32()
        }
        val borderCol = when {
            isTarget     -> ImGui.colorConvertFloat4ToU32(0.0f, 0.8f, 1.0f, 1f)
            isSelected   -> ImGui.colorConvertFloat4ToU32(0.3f, 0.7f, 1.0f, 1f)
            hasModulator -> ImGui.colorConvertFloat4ToU32(0.2f, 0.5f, 0.7f, 0.8f)
            else         -> ImGui.colorConvertFloat4ToU32(0.2f, 0.2f, 0.2f, 1f)
        }
        val cellColor = CvTheme.getThemeColor(cvId)

        if (hasModulator || isBypassed) {
            val isBipolar = param.minClamp < 0f
            val liveVal = llm.slop.liquidlsd.cv.getCombinedEffectiveValue(previewModulators(activeMods), isBipolar, includeBypassed = true)
            val displayValue = if (isBipolar) {
                val halfRange = (param.maxClamp - param.minClamp) / 2f
                param.minClamp + halfRange + liveVal * halfRange
            } else {
                param.minClamp + liveVal * (param.maxClamp - param.minClamp)
            }
            drawKnobMeter(
                session = session,
                dl = dl, x = x, y = y, r = r,
                value = displayValue, min = param.minClamp, max = param.maxClamp,
                meterType = param.meterType, steps = param.steps,
                baseValue = null, baseMin = null, baseMax = null,
                color = cellColor,
                bgCol = bgCol, borderCol = borderCol,
                isBypassed = isBypassed,
                isHovered = isCellHovered
            )
        } else {
            dl.addRectFilled(x, y, x + CELL, y + CELL, bgCol, 3f)
            if (isCellHovered) {
                dl.addRectFilled(x, y, x + CELL, y + CELL, TangoPalette.HOVER_OVERLAY.u32(), 3f)
            }
            val border = if (isCellHovered) TangoPalette.HOVER_BORDER.u32() else borderCol
            dl.addRect(x, y, x + CELL, y + CELL, border, 3f)
        }
    }

    internal fun drawKnobMeter(
        session: llm.slop.liquidlsd.SessionContext,
        dl: ImDrawList,
        x: Float, y: Float, r: Float,
        value: Float,
        min: Float, max: Float,
        meterType: llm.slop.liquidlsd.parameters.MeterType,
        baseValue: Float?,
        baseMin: Float?,
        baseMax: Float?,
        color: Int,
        bgCol: Int,
        borderCol: Int,
        isBypassed: Boolean = false,
        isHovered: Boolean = false,
        steps: Int? = null
    ) {
        val cx = x + r
        val cy = y + r

        dl.addRectFilled(x, y, x + r * 2f, y + r * 2f, bgCol, 3f)
        
        if (isHovered) {
            dl.addRectFilled(x, y, x + r * 2f, y + r * 2f, TangoPalette.HOVER_OVERLAY.u32(), 3f)
        }

        val border = if (isHovered) TangoPalette.HOVER_BORDER.u32() else borderCol
        dl.addRect(x, y, x + r * 2f, y + r * 2f, border, 3f)

        val scaleFactor = r / 17.5f
        val trackRadius = (r - 5f * scaleFactor).coerceAtLeast(3f)
        val strokeWidth = (1.5f * scaleFactor).coerceIn(1.0f, 4.0f)
        val fillStrokeWidth = (2.5f * scaleFactor).coerceIn(1.5f, 6.0f)
        val needleInnerRadius = (trackRadius * 0.3f).coerceAtLeast(1.0f)
        val needleStrokeWidth = (2.0f * scaleFactor).coerceIn(1.5f, 5.0f)
        val baseTickInnerRadius = (trackRadius - 3.5f * scaleFactor).coerceAtLeast(1.5f)
        val baseTickOuterRadius = trackRadius + 2.5f * scaleFactor
        val baseTickStrokeWidth = (2.0f * scaleFactor).coerceIn(1.5f, 4.5f)

        val trackCol = ImGui.colorConvertFloat4ToU32(0.48f, 0.48f, 0.48f, if (isBypassed) 0.30f else 0.65f)
        val fillCol = if (isBypassed) {
            val rF = (color and 0xFF) / 255f
            val gF = ((color shr 8) and 0xFF) / 255f
            val bF = ((color shr 16) and 0xFF) / 255f
            val luma = 0.299f * rF + 0.587f * gF + 0.114f * bF
            val sat = 0.30f
            val dR = luma * (1f - sat) + rF * sat
            val dG = luma * (1f - sat) + gF * sat
            val dB = luma * (1f - sat) + bF * sat
            ImGui.colorConvertFloat4ToU32(dR, dG, dB, 0.35f)
        } else color
        val baseTickCol = ImGui.colorConvertFloat4ToU32(1.0f, 0.88f, 0.2f, if (isBypassed) 0.35f else 1f)
        val rangeCol = ImGui.colorConvertFloat4ToU32(1.0f, 0.88f, 0.2f, if (isBypassed) 0.20f else 0.4f)

        val aMin = PI.toFloat() * 0.75f  // 135 deg
        val aMax = PI.toFloat() * 2.25f  // 405 deg
        val aCenter = PI.toFloat() * 1.5f // 270 deg

        val range = max - min
        val normalized = if (range == 0f) 0.5f else ((value - min) / range).coerceIn(0f, 1f)

        when (meterType) {
            llm.slop.liquidlsd.parameters.MeterType.ENDLESS -> {
                dl.addCircle(cx, cy, trackRadius, trackCol, 32, strokeWidth)
                val angle = (PI / 2.0) + normalized * 2.0 * PI
                val cosA = cos(angle).toFloat()
                val sinA = sin(angle).toFloat()
                val outerX = cx + trackRadius * cosA
                val outerY = cy + trackRadius * sinA
                val innerX = cx + needleInnerRadius * cosA
                val innerY = cy + needleInnerRadius * sinA
                dl.addLine(innerX, innerY, outerX, outerY, fillCol, needleStrokeWidth)

                if (baseValue != null) {
                    val bNorm = if (range == 0f) 0.5f else ((baseValue - min) / range).coerceIn(0f, 1f)
                    val bAngle = (PI / 2.0) + bNorm * 2.0 * PI
                    val cosB = cos(bAngle).toFloat()
                    val sinB = sin(bAngle).toFloat()
                    val bOuterX = cx + baseTickOuterRadius * cosB
                    val bOuterY = cy + baseTickOuterRadius * sinB
                    val bInnerX = cx + baseTickInnerRadius * cosB
                    val bInnerY = cy + baseTickInnerRadius * sinB
                    dl.addLine(bInnerX, bInnerY, bOuterX, bOuterY, baseTickCol, baseTickStrokeWidth)
                }
            }
            llm.slop.liquidlsd.parameters.MeterType.MONOPOLAR, llm.slop.liquidlsd.parameters.MeterType.DISCRETE -> {
                dl.pathArcTo(cx, cy, trackRadius, aMin, aMax, 32)
                dl.pathStroke(trackCol, 0, strokeWidth)

                if (normalized > 0f) {
                    val fillAngle = aMin + normalized * (aMax - aMin)
                    dl.pathArcTo(cx, cy, trackRadius, aMin, fillAngle, 32)
                    dl.pathStroke(fillCol, 0, fillStrokeWidth)
                }

                val valAngle = aMin + normalized * (aMax - aMin)
                val cosA = cos(valAngle)
                val sinA = sin(valAngle)
                val outerX = cx + trackRadius * cosA
                val outerY = cy + trackRadius * sinA
                val innerX = cx + needleInnerRadius * cosA
                val innerY = cy + needleInnerRadius * sinA
                dl.addLine(innerX, innerY, outerX, outerY, fillCol, needleStrokeWidth)

                if (baseValue != null) {
                    val bNorm = if (range == 0f) 0.5f else ((baseValue - min) / range).coerceIn(0f, 1f)
                    val bAngle = aMin + bNorm * (aMax - aMin)
                    val cosB = cos(bAngle)
                    val sinB = sin(bAngle)
                    val bOuterX = cx + baseTickOuterRadius * cosB
                    val bOuterY = cy + baseTickOuterRadius * sinB
                    val bInnerX = cx + baseTickInnerRadius * cosB
                    val bInnerY = cy + baseTickInnerRadius * sinB
                    dl.addLine(bInnerX, bInnerY, bOuterX, bOuterY, baseTickCol, baseTickStrokeWidth)

                    if (session.uiTheme.randomizationEnabled && baseMin != null && baseMax != null && baseMin != baseMax) {
                        val rMinNorm = if (range == 0f) 0.5f else ((baseMin - min) / range).coerceIn(0f, 1f)
                        val rMaxNorm = if (range == 0f) 0.5f else ((baseMax - min) / range).coerceIn(0f, 1f)
                        val rMinA = aMin + rMinNorm * (aMax - aMin)
                        val rMaxA = aMin + rMaxNorm * (aMax - aMin)
                        dl.pathArcTo(cx, cy, (trackRadius - 3f * scaleFactor).coerceAtLeast(2f), rMinA, rMaxA, 16)
                        dl.pathStroke(rangeCol, 0, (2f * scaleFactor).coerceIn(1f, 4f))
                    }
                }
            }
            llm.slop.liquidlsd.parameters.MeterType.BIPOLAR -> {
                dl.pathArcTo(cx, cy, trackRadius, aMin, aMax, 32)
                dl.pathStroke(trackCol, 0, strokeWidth)

                val cX = cx + (trackRadius - 2f * scaleFactor) * cos(aCenter)
                val cY = cy + (trackRadius - 2f * scaleFactor) * sin(aCenter)
                val cX2 = cx + (trackRadius + 2f * scaleFactor) * cos(aCenter)
                val cY2 = cy + (trackRadius + 2f * scaleFactor) * sin(aCenter)
                dl.addLine(cX, cY, cX2, cY2, trackCol, strokeWidth)

                if (normalized != 0.5f) {
                    val valAngle = aMin + normalized * (aMax - aMin)
                    if (normalized > 0.5f) {
                        dl.pathArcTo(cx, cy, trackRadius, aCenter, valAngle, 16)
                    } else {
                        dl.pathArcTo(cx, cy, trackRadius, valAngle, aCenter, 16)
                    }
                    dl.pathStroke(fillCol, 0, fillStrokeWidth)
                }

                val valAngle = aMin + normalized * (aMax - aMin)
                val cosA = cos(valAngle)
                val sinA = sin(valAngle)
                val outerX = cx + trackRadius * cosA
                val outerY = cy + trackRadius * sinA
                val innerX = cx + needleInnerRadius * cosA
                val innerY = cy + needleInnerRadius * sinA
                dl.addLine(innerX, innerY, outerX, outerY, fillCol, needleStrokeWidth)

                if (baseValue != null) {
                    val bNorm = if (range == 0f) 0.5f else ((baseValue - min) / range).coerceIn(0f, 1f)
                    val bAngle = aMin + bNorm * (aMax - aMin)
                    val cosB = cos(bAngle)
                    val sinB = sin(bAngle)
                    val bOuterX = cx + baseTickOuterRadius * cosB
                    val bOuterY = cy + baseTickOuterRadius * sinB
                    val bInnerX = cx + baseTickInnerRadius * cosB
                    val bInnerY = cy + baseTickInnerRadius * sinB
                    dl.addLine(bInnerX, bInnerY, bOuterX, bOuterY, baseTickCol, baseTickStrokeWidth)

                    if (session.uiTheme.randomizationEnabled && baseMin != null && baseMax != null && baseMin != baseMax) {
                        val rMinNorm = if (range == 0f) 0.5f else ((baseMin - min) / range).coerceIn(0f, 1f)
                        val rMaxNorm = if (range == 0f) 0.5f else ((baseMax - min) / range).coerceIn(0f, 1f)
                        val rMinA = aMin + rMinNorm * (aMax - aMin)
                        val rMaxA = aMin + rMaxNorm * (aMax - aMin)
                        dl.pathArcTo(cx, cy, (trackRadius - 3f * scaleFactor).coerceAtLeast(2f), rMinA, rMaxA, 16)
                        dl.pathStroke(rangeCol, 0, (2f * scaleFactor).coerceIn(1f, 4f))
                    }
                }
            }
        }

        if (meterType == llm.slop.liquidlsd.parameters.MeterType.DISCRETE) {
            val tickIn = trackRadius - 2f * scaleFactor
            val tickOut = trackRadius + 2f * scaleFactor
            for (a in DiscreteTicks.angles(steps, aMin, aMax)) {
                dl.addLine(cx + tickIn * cos(a), cy + tickIn * sin(a), cx + tickOut * cos(a), cy + tickOut * sin(a), trackCol, strokeWidth)
            }
        }

        if (isBypassed) {
            session.uiTheme.withFont(UITheme.FontLevel.CAPTION) {
                val txtSize = ImGui.calcTextSize("M")
                val mX = cx - txtSize.x / 2f
                val mY = cy - txtSize.y / 2f
                ImGui.setCursorScreenPos(mX, mY)
                session.uiTheme.captionColored(1.0f, 0.85f, 0.2f, 0.95f, "M")
            }
        }
    }

    fun drawRandomizeRow(session: llm.slop.liquidlsd.SessionContext, label: String,
        groupKey: String,
        gridStartX: Float,
        labelColW: Float,
        triggerColOffset: Float,
        y: Float,
        cellW: Float,
        onRandomize: () -> Unit
    ) {
        val metrics = GridMetrics.compute(session)
        val btnWidth = metrics.diceW
        val btnHeight = metrics.cell
        val diceScale = metrics.cell / 30f
        if (session.uiTheme.randomizationEnabled) {
            if (drawDiceButton(session, "dice_$groupKey", gridStartX, y, diceScale, btnWidth, btnHeight)) {
                onRandomize()
            }
            itemTooltip("Randomize this group's parameters.")
            ImGui.sameLine(0f, 6f)
        }
        var textH = 0f
        session.uiTheme.withFont(UITheme.FontLevel.TOOLTIP) {
            textH = ImGui.getTextLineHeight()
        }
        val textY = y + (btnHeight - textH) * 0.5f
        ImGui.setCursorScreenPos(ImGui.getCursorScreenPosX(), textY)
        session.uiTheme.tooltip(label)
        // Advance the ImGui layout cursor past this row so the next drawParamRow
        // picks up the correct rowScreenY.  setCursorScreenPos alone does not
        // update the window-local cursor, so we convert to window-local coords.
        val winY = ImGui.getWindowPos().y
        val scrollY = ImGui.getScrollY()
        ImGui.setCursorPosY((y + btnHeight) - winY + scrollY)
    }

    fun drawDiceButton(session: llm.slop.liquidlsd.SessionContext, id: String, x: Float, y: Float, scale: Float, btnWidth: Float, btnHeight: Float): Boolean {
        if (!session.uiTheme.randomizationEnabled) return false
        ImGui.setCursorScreenPos(x, y)
        return ButtonChrome.button("${Icons.DICES}##$id", btnWidth, btnHeight)
    }
}



