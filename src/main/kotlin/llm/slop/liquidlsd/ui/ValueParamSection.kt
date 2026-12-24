package llm.slop.liquidlsd.ui

import imgui.ImGui
import imgui.type.ImInt
import llm.slop.liquidlsd.parameters.RandHold
import llm.slop.liquidlsd.parameters.ModulatableParameter
import llm.slop.liquidlsd.rendering.DynamicVisualSource
import llm.slop.liquidlsd.rendering.Mandala
import llm.slop.liquidlsd.rendering.MandalaLibrary
import kotlin.math.roundToInt

private val MAX_POINTS_PRESETS = listOf(100, 250, 500, 750, 1000, 1500, 2000)

object ValueParamSection {
    private val comboInt = ImInt()
    private val hueLabelsCache = HashMap<Int, Array<String>>()

    /** One header + [MacroBindingEditor] per macro knob that drives this param's base value. */
    private fun drawMacroBindings(
        session: llm.slop.liquidlsd.SessionContext,
        paramKey: String,
        param: ModulatableParameter
    ) {
        val infos = llm.slop.liquidlsd.macro.MacroEngine.findBindingInfos(null, paramKey, includeDisabled = true)
            .filter { it.binding.targetType == llm.slop.liquidlsd.macro.MacroTargetType.PARAM_BASE_VALUE }
        for (info in infos) {
            ImGui.pushID(info.control.id)
            session.uiTheme.caption("${if (info.binding.enabled) Icons.LOCK else Icons.UNLOCK} Base value ${if (info.binding.enabled) "controlled by" else "released from"} ${info.controlName} [${info.badgeLabel}]")
            itemTooltip("A macro knob continuously sets this parameter's base value. Uncheck the target to release it.")
            if (llm.slop.liquidlsd.macro.TransitionMacroSync.isSyncOwned(info.bankKey)) {
                // Owned by FxMacroSync / TransitionMacroSync, which rewrite it from the model: show, don't edit.
                session.uiTheme.caption(llm.slop.liquidlsd.macro.TransitionMacroSync.ownerNote(info.bankKey))
                ImGui.popID()
                continue
            }
            val width = ImGui.getContentRegionAvailX() - 10f
            val delete = MacroBindingEditor.drawFull(session, info.control, info.binding, param, width)
            if (delete) {
                info.control.bindings.remove(info.binding)
                llm.slop.liquidlsd.macro.MacroEngine.invalidate()
            }
            ImGui.popID()
        }
    }

    fun draw(
        session: llm.slop.liquidlsd.SessionContext,
        state: ParametersState,
        param: ModulatableParameter,
        paramKey: String,
        themeColor: Int,
        source: DynamicVisualSource?
    ) {
        val mandala = source as? Mandala

        // Live value text readout
        val isHueSweep = paramKey.endsWith("/HueSweep") || paramKey.endsWith("/Color/HueSweep") || paramKey.endsWith("/Hue Sweep")
        val isLobes = paramKey.endsWith("/Geometry/Lobes") || paramKey.endsWith("/Lobes")
        val isRecipeSelect = paramKey.endsWith("/Geometry/Recipe") || paramKey.endsWith("/Recipe Select") || paramKey.endsWith("/Recipe")
        val isMaxPoints = paramKey.endsWith("/Max Points")
        val liveVal = param.value
        val valueScale = ValueFormat.scaleFor(param.minClamp, param.maxClamp, param.isAngle)
        val liveLabel = when {
            isMaxPoints -> "${liveVal.roundToInt()} points"
            isHueSweep && mandala != null -> {
                val petals = mandala.recipe.petals
                val options = mandala.getSymmetricHueCycles(petals)
                val idx = if (options.size > 1) (liveVal * (options.size - 1)).roundToInt().coerceIn(0, options.size - 1) else 0
                "${options[idx]} cycles"
            }
            isLobes -> "${liveVal.roundToInt()} lobes"
            isRecipeSelect && mandala != null -> {
                val currentLobe = mandala.parameters["Lobes"]?.value?.roundToInt() ?: mandala.recipe.petals
                val closestLobe = MandalaLibrary.uniquePetals.minByOrNull { kotlin.math.abs(it - currentLobe) } ?: 3
                val filtered = MandalaLibrary.recipesByPetals[closestLobe] ?: emptyList()
                if (filtered.isNotEmpty()) {
                    val idx = (liveVal * (filtered.size - 1)).roundToInt().coerceIn(0, filtered.size - 1)
                    "Recipe ${idx + 1}/${filtered.size} [${filtered[idx].a}, ${filtered[idx].b}, ${filtered[idx].c}, ${filtered[idx].d}]"
                } else ValueFormat.format(liveVal, valueScale)
            }
            param.steps != null -> DiscreteTicks.readout(param, liveVal) ?: ValueFormat.format(liveVal, valueScale)
            param.isAngle -> "${"%.1f".format(liveVal * 180f / kotlin.math.PI.toFloat())}°"
            else -> ValueFormat.format(liveVal, valueScale)
        }
        session.uiTheme.h3("Live Modulated Value: $liveLabel")
        ImGui.spacing()

        // Oscilloscope showing 100% true recorded history
        OscilloscopeDrawer.drawValueOscilloscope(session, param, themeColor)

        ImGui.spacing()
        ImGui.separator()
        ImGui.spacing()

        if (paramKey == "Mixer/crossfade") {
            // The master crossfader is dynamically driven by manual takeover, Auto-VJ transitions,
            // or unbiased center (0.0) CV modulation. Hide the Initial Range section.
            return
        }

        // --- SCROLLABLE BODY: INITIAL VALUE CONTROLS ---
        val childFlags = if (CustomRangeSlider.isAnySliderHovered) imgui.flag.ImGuiWindowFlags.NoScrollWithMouse else 0
        ImGui.pushStyleVar(imgui.flag.ImGuiStyleVar.WindowPadding, 0f, 0f)
        if (ImGui.beginChild("##value_param_scroll", 0f, 0f, false, childFlags)) {
            session.uiTheme.h3("Initial Value Configuration")
            ImGui.spacing()

            val isMacroLearning = llm.slop.liquidlsd.macro.MacroLearnState.isLearning()
            val macroInfo = llm.slop.liquidlsd.macro.MacroEngine.findBaseBindingInfo(paramKey)
            val isMacroBound = macroInfo != null
            val metaOwner = if (isMacroBound) null else param.metaDrivenBy
            val isLocked = isMacroBound || metaOwner != null
            if (macroInfo != null) {
                session.uiTheme.caption("${Icons.LINK} Driven by ${macroInfo.controlName} [${macroInfo.badgeLabel}]. Editing or randomizing the value moves the knob.")
                ImGui.spacing()
            } else if (metaOwner != null) {
                session.uiTheme.caption("${Icons.LINK} Driven by its $metaOwner${llm.slop.liquidlsd.macro.MacroEngine.metaKnobBindingInfo(paramKey)?.let { " [${it.badgeLabel}]" } ?: ""}. Editing the value moves the knob.")
                ImGui.spacing()
            }

            if (isMacroLearning) {
                ButtonChrome.pushColor(ImGui.colorConvertFloat4ToU32(0.0f, 0.6f, 0.8f, 0.7f))
                if (ButtonChrome.button("${Icons.REFRESH} Add Base Value as Target of armed Macro Knob##bind_base_macro", ImGui.getContentRegionAvailX(), 26f)) {
                    llm.slop.liquidlsd.macro.MacroLearnState.bindTarget(
                        bank = llm.slop.liquidlsd.macro.MacroEngine.bankForParamPath(paramKey),
                        targetType = llm.slop.liquidlsd.macro.MacroTargetType.PARAM_BASE_VALUE,
                        parameterId = paramKey,
                        minVal = param.minClamp,
                        maxVal = param.maxClamp
                    )
                }
                itemTooltip("Make this parameter's base value a target of the armed macro knob.")
                ImGui.popStyleColor(3)
                ImGui.spacing()
            }

            // Not gated on isMacroBound (enabled-only): a released target must stay listed to re-enable.
            drawMacroBindings(session, paramKey, param)

            if (isHueSweep && mandala != null) {
            val petals = mandala.recipe.petals
            val options = mandala.getSymmetricHueCycles(petals)
            val currentVal = param.baseValue
            val currentIndex = if (options.size > 1) {
                (currentVal * (options.size - 1)).roundToInt().coerceIn(0, options.size - 1)
            } else {
                0
            }

            session.uiTheme.caption("Symmetric Cycles (Symmetry-preserving factor/multiple of $petals petals):")

            val labels = hueLabelsCache.getOrPut(petals) { options.map { "$it cycles" }.toTypedArray() }
            comboInt.set(currentIndex)
            ImGui.pushItemWidth(ImGui.getContentRegionAvailX() - 10f)
            if (ImGui.combo("##hue_symmetry_combo", comboInt, labels)) {
                val nextIdx = comboInt.get()
                val newVal = if (options.size > 1) nextIdx.toFloat() / (options.size - 1).toFloat() else 0.0f
                param.set(newVal)
                param.holdFromRand()
            }
            itemTooltip("Select symmetry-preserving cycle count. Keeps color distributions aligned with geometry lobes.")
            ImGui.popItemWidth()

            ImGui.spacing()
            session.uiTheme.caption("Choose the number of color repetitions along the curve.")
            session.uiTheme.caption("Because it is a factor or multiple of $petals, symmetry is preserved!")

            ImGui.spacing()
            ImGui.separator()
            ImGui.spacing()

            CustomRangeSlider.drawCustomRangeSlider(session, idPrefix = "hue_sweep_base",
                label = "Symmetry Random Range",
                currentValue = param.baseValue,
                currentMin = param.baseMin,
                currentMax = param.baseMax,
                minLimit = 0f,
                maxLimit = 1f,
                defaultValue = param.defaultValue,
                isRandomizable = param.randomizeBase,
                showControls = false,
                formatValue = {
                    val idx = if (options.size > 1) (it * (options.size - 1)).roundToInt().coerceIn(0, options.size - 1) else 0
                    "${options[idx]} cycles"
                },
                onRandomizableChanged = { checked ->
                    if (checked) {
                        val rMin = param.baseMin
                        val rMax = param.baseMax
                        val (nextMin, nextMax) = if (rMin == rMax) {
                            Pair((param.baseValue - 0.1f).coerceAtLeast(0f), (param.baseValue + 0.1f).coerceAtMost(1f))
                        } else {
                            Pair(rMin, rMax)
                        }
                        param.randomizeBase = true
                        param.baseMin = nextMin
                        param.baseMax = nextMax
                    } else {
                        param.randomizeBase = false
                        param.baseMin = param.baseValue
                        param.baseMax = param.baseValue
                    }
                },
                onRandomizeNow = {
                    param.randomizeBaseValue()
                },
                onRangeChanged = { nextMin, nextMax ->
                    val safeMin = minOf(nextMin, nextMax)
                    val safeMax = maxOf(nextMin, nextMax)
                    param.baseMin = safeMin
                    param.baseMax = safeMax
                    param.baseValue = param.baseValue.coerceIn(safeMin, safeMax)
                },
                onValueChanged = { newVal ->
                    param.setBaseByHand(newVal)
                    param.baseMin = newVal
                    param.baseMax = newVal
                }
            )
        } else {
            // These special widgets write baseValue directly; a macro binding owns it and would overwrite the edit.
            val choices = DiscreteTicks.choices(param)
            if (isLocked) ImGui.beginDisabled()
            if (isMaxPoints) {
                session.uiTheme.caption("Point Count (GPU Performance):")
                val currentPts = param.baseValue.roundToInt()
                val fontScale = (session.uiTheme.baseSize / 15f).coerceIn(0.8f, 2.5f)
                val pillH = session.uiTheme.withFont(UITheme.FontLevel.BODY) { ImGui.getTextLineHeight() + 6f * fontScale }.coerceAtLeast(24f * fontScale)
                val availW = ImGui.getContentRegionAvailX()
                var startLine = true

                for (preset in MAX_POINTS_PRESETS) {
                    val label = "$preset"
                    val btnW = session.uiTheme.withFont(UITheme.FontLevel.BODY) { (ImGui.calcTextSize(label).x + 16f * fontScale).coerceAtLeast(40f * fontScale) }

                    if (!startLine) {
                        val lastX = ImGui.getCursorPosX()
                        if (lastX + btnW + 4f < availW) {
                            ImGui.sameLine()
                        } else {
                            startLine = true
                        }
                    }

                    val isActive = (currentPts == preset)
                    if (ButtonChrome.toggleButton("$label##maxpts_pill_$preset", isActive, themeColor, btnW, pillH)) {
                        val newVal = preset.toFloat()
                        param.setBaseByHand(newVal)
                        param.baseMin = newVal
                        param.baseMax = newVal
                    }
                    itemTooltip("Set the point count to this value.")


                    startLine = false
                }
                ImGui.spacing()
                session.uiTheme.caption("${Icons.ALERT} Not CV-modulatable — higher counts may reduce frame rate.")
                ImGui.spacing()
                ImGui.separator()
                ImGui.spacing()
            } else if (isLobes) {
                session.uiTheme.caption("Lobe Count Quick Selection:")
                val currentLobe = param.baseValue.roundToInt()
                val availableLobes = MandalaLibrary.uniquePetals
                val fontScale = (session.uiTheme.baseSize / 15f).coerceIn(0.8f, 2.5f)
                val pillH = session.uiTheme.withFont(UITheme.FontLevel.BODY) { ImGui.getTextLineHeight() + 6f * fontScale }.coerceAtLeast(24f * fontScale)
                val availW = ImGui.getContentRegionAvailX()
                var startLine = true

                for (petal in availableLobes) {
                    val label = "$petal"
                    val btnW = session.uiTheme.withFont(UITheme.FontLevel.BODY) { (ImGui.calcTextSize(label).x + 14f * fontScale).coerceAtLeast(28f * fontScale) }

                    if (!startLine) {
                        val lastX = ImGui.getCursorPosX()
                        if (lastX + btnW + 4f < availW) {
                            ImGui.sameLine()
                        } else {
                            startLine = true
                        }
                    }

                    val isActive = (currentLobe == petal)
                    if (ButtonChrome.toggleButton("$label##lobe_pill_$petal", isActive, themeColor, btnW, pillH)) {
                        val newVal = petal.toFloat()
                        param.setBaseByHand(newVal)
                        if (!param.randomizeBase) {
                            param.baseMin = newVal
                            param.baseMax = newVal
                        }
                    }
                    itemTooltip("Set the lobe count to this value.")


                    startLine = false
                }
                ImGui.spacing()
                ImGui.separator()
                ImGui.spacing()
            } else if (isRecipeSelect && mandala != null) {
                val currentLobe = mandala.parameters["Lobes"]?.value?.roundToInt() ?: mandala.recipe.petals
                val closestLobe = MandalaLibrary.uniquePetals.minByOrNull { kotlin.math.abs(it - currentLobe) } ?: 3
                val filtered = MandalaLibrary.recipesByPetals[closestLobe] ?: emptyList()
                val count = filtered.size
                val currentIdx = if (count > 0) {
                    (param.baseValue * (count - 1)).roundToInt().coerceIn(0, count - 1)
                } else 0

                session.uiTheme.caption("Recipe Selection Stepper ($closestLobe lobes):")
                
                val fontScale = (session.uiTheme.baseSize / 15f).coerceIn(0.8f, 2.5f)
                val stepBtnW = 36f * fontScale
                val stepBtnH = session.uiTheme.withFont(UITheme.FontLevel.BODY) { ImGui.getTextLineHeight() + 6f * fontScale }.coerceAtLeast(24f * fontScale)

                val canPrev = count > 1 && currentIdx > 0
                val canNext = count > 1 && currentIdx < count - 1

                if (!canPrev) ImGui.beginDisabled()
                if (ButtonChrome.button("◀##recipe_prev", stepBtnW, stepBtnH)) {
                    val prevIdx = (currentIdx - 1).coerceAtLeast(0)
                    val newVal = if (count > 1) prevIdx.toFloat() / (count - 1).toFloat() else 0f
                    param.setBaseByHand(newVal)
                    if (!param.randomizeBase) {
                        param.baseMin = newVal
                        param.baseMax = newVal
                    }
                }
                itemTooltip("Previous recipe for this lobe count.", allowWhenDisabled = true)
                if (!canPrev) ImGui.endDisabled()

                ImGui.sameLine()
                ImGui.alignTextToFramePadding()
                val recipeLabel = if (count > 0) "Recipe ${currentIdx + 1} of $count" else "No Recipes"
                session.uiTheme.body(recipeLabel)

                ImGui.sameLine()
                if (!canNext) ImGui.beginDisabled()
                if (ButtonChrome.button("▶##recipe_next", stepBtnW, stepBtnH)) {
                    val nextIdx = (currentIdx + 1).coerceAtMost(count - 1)
                    val newVal = if (count > 1) nextIdx.toFloat() / (count - 1).toFloat() else 0f
                    param.setBaseByHand(newVal)
                    if (!param.randomizeBase) {
                        param.baseMin = newVal
                        param.baseMax = newVal
                    }
                }
                itemTooltip("Next recipe for this lobe count.", allowWhenDisabled = true)
                if (!canNext) ImGui.endDisabled()

                if (count > 0) {
                    val r = filtered[currentIdx]
                    session.uiTheme.caption("Coefficients: [${r.a}, ${r.b}, ${r.c}, ${r.d}]")
                }
                ImGui.spacing()
                ImGui.separator()
            } else if (choices != null) {
                session.uiTheme.caption("Choice:")
                comboInt.set(DiscreteTicks.stepIndex(param, param.baseValue) ?: 0)
                ImGui.pushItemWidth(ImGui.getContentRegionAvailX() - 10f)
                if (ImGui.combo("##step_choice_combo", comboInt, choices.toTypedArray())) {
                    val newVal = DiscreteTicks.stepValue(param, comboInt.get())
                    param.setBaseByHand(newVal)
                    if (!param.randomizeBase) {
                        param.baseMin = newVal
                        param.baseMax = newVal
                    }
                }
                itemTooltip("Pick this parameter's value by name.")
                ImGui.popItemWidth()

                ImGui.spacing()
                ImGui.separator()
                ImGui.spacing()
            }
            if (isLocked) ImGui.endDisabled()

            val isSpecialValue = isMaxPoints || isLobes || isRecipeSelect || isHueSweep || param.steps != null
            val initialScale = if (isSpecialValue) 1f else ValueFormat.scaleFor(param.minClamp, param.maxClamp, param.isAngle)
            val scale = if (param.isAngle) (180f / kotlin.math.PI.toFloat()) else 1f
            val invScale = if (param.isAngle) (kotlin.math.PI.toFloat() / 180f) else 1f

            CustomRangeSlider.drawCustomRangeSlider(session, label = "Initial Range",
                currentValue = param.baseValue * scale,
                currentMin = param.baseMin * scale,
                currentMax = param.baseMax * scale,
                minLimit = param.minClamp * scale,
                maxLimit = param.maxClamp * scale,
                defaultValue = param.defaultValue * scale,
                isRandomizable = param.randomizeBase && metaOwner == null, // a macro knob follows a randomize (BaseDriver)
                showControls = true,
                isRandomizeDisabled = param.isRandomizeDisabled,
                randomizeDisabledTooltip = llm.slop.liquidlsd.rendering.Mixer.FORBIDDEN_RANDOMIZE_TOOLTIP,
                formatValue = {
                    when {
                        isMaxPoints -> "${it.roundToInt()} pts"
                        isLobes -> "${it.roundToInt()} lobes"
                        isRecipeSelect -> {
                            if (mandala != null) {
                                val currentLobe = mandala.parameters["Lobes"]?.value?.roundToInt() ?: mandala.recipe.petals
                                val closestLobe = MandalaLibrary.uniquePetals.minByOrNull { kotlin.math.abs(it - currentLobe) } ?: 3
                                val filtered = MandalaLibrary.recipesByPetals[closestLobe] ?: emptyList()
                                if (filtered.isNotEmpty()) {
                                    val idx = (it * (filtered.size - 1)).roundToInt().coerceIn(0, filtered.size - 1)
                                    "Recipe ${idx + 1}/${filtered.size} [${filtered[idx].a}, ${filtered[idx].b}, ${filtered[idx].c}, ${filtered[idx].d}]"
                                } else "No recipes"
                            } else ValueFormat.format(it, initialScale)
                        }
                        param.steps != null -> DiscreteTicks.readout(param, it) ?: ValueFormat.format(it, initialScale)
                        param.isAngle -> "${"%.1f".format(it)}°"
                        else -> ValueFormat.format(it, initialScale)
                    }
                },
                displayScale = initialScale,
                onRandomizableChanged = { checked ->
                    if (checked) {
                        val rMin = param.baseMin
                        val rMax = param.baseMax
                        val rangeSpan = param.maxClamp - param.minClamp
                        val offset = rangeSpan * 0.1f
                        val (nextMin, nextMax) = if (rMin == rMax) {
                            Pair((param.baseValue - offset).coerceAtLeast(param.minClamp), (param.baseValue + offset).coerceAtMost(param.maxClamp))
                        } else {
                            Pair(rMin, rMax)
                        }
                        param.randomizeBase = true
                        param.baseMin = nextMin
                        param.baseMax = nextMax
                    } else {
                        param.randomizeBase = false
                        param.baseMin = param.baseValue
                        param.baseMax = param.baseValue
                    }
                },
                onRandomizeNow = {
                    param.randomizeBaseValue()
                },
                onRangeChanged = { nextMin, nextMax ->
                    val safeMin = minOf(nextMin, nextMax) * invScale
                    val safeMax = maxOf(nextMin, nextMax) * invScale
                    param.baseMin = safeMin
                    param.baseMax = safeMax
                    val inRange = param.baseValue.coerceIn(safeMin, safeMax)
                    if (inRange != param.baseValue) param.writeBase(inRange)
                },
                onValueChanged = { newVal ->
                    val radianVal = newVal * invScale
                    if (!(isLocked && llm.slop.liquidlsd.macro.KnobDrive.setViaKnob(paramKey, param, radianVal))) {
                        param.setBaseByHand(radianVal)
                        param.baseMin = radianVal
                        param.baseMax = radianVal
                    }
                },
                paramKey = paramKey,
                driveThroughKnob = isLocked
            )
        }

        if (param.randHold == RandHold.HELD) {
            ImGui.spacing()
            if (ButtonChrome.button("${Icons.PIN}  Held: hand back to Rand", ImGui.getContentRegionAvailX(), 0f)) param.releaseToRand()
            itemTooltip("You moved this value while Rand was running, so Rand leaves it alone.\nClick to hand it back: it glides on when the wave next turns.")
        }

        if (session.uiTheme.randomizationEnabled) {
            ImGui.spacing()
            val fontScale = (session.uiTheme.baseSize / 15f).coerceIn(0.8f, 2.5f)
            val btnH = session.uiTheme.withFont(UITheme.FontLevel.BODY) { ImGui.getTextLineHeight() + 8f * fontScale }.coerceAtLeast(28f * fontScale)
            val randomizeBaseActive = param.randomizeBase && !param.isRandomizeDisabled
            if (param.isRandomizeDisabled) {
                ImGui.pushStyleColor(imgui.flag.ImGuiCol.Text, TangoPalette.TEXT_FAINT.u32())
                ButtonChrome.button("${Icons.DICES}  Randomize Initial Value", ImGui.getContentRegionAvailX(), btnH)
                ImGui.popStyleColor()
                itemTooltip(llm.slop.liquidlsd.rendering.Mixer.FORBIDDEN_RANDOMIZE_TOOLTIP)
            } else {
                if (!randomizeBaseActive) {
                    ImGui.beginDisabled()
                }
                if (ButtonChrome.button("${Icons.DICES}  Randomize Initial Value", ImGui.getContentRegionAvailX(), btnH)) {
                    param.randomizeBaseValue()
                }
                if (!randomizeBaseActive) {
                    ImGui.endDisabled()
                }
            }
        }


        ImGui.spacing()
        if (isMaxPoints) {
            session.uiTheme.caption("Static Initial Value: ${param.baseValue.roundToInt()} pts")
        } else if (isHueSweep && mandala != null) {
            val petals = mandala.recipe.petals
            val options = mandala.getSymmetricHueCycles(petals)
            val idx = if (options.size > 1) (param.baseValue * (options.size - 1)).roundToInt().coerceIn(0, options.size - 1) else 0
            session.uiTheme.caption("Static Initial Value: ${options[idx]} cycles")
        } else if (param.steps != null) {
            session.uiTheme.caption("Static Initial Value: ${DiscreteTicks.readout(param, param.baseValue)}")
        } else {
            val displayBase = if (param.isAngle) "${"%.1f".format(param.baseValue * 180f / kotlin.math.PI.toFloat())}°" else ValueFormat.format(param.baseValue, ValueFormat.scaleFor(param.minClamp, param.maxClamp))
            session.uiTheme.caption("Static Initial Value: $displayBase")
        }
        val baseBarW = ImGui.getContentRegionAvailX()
        val baseDl = ImGui.getWindowDrawList()
        val cx = ImGui.getCursorScreenPosX()
        val cy = ImGui.getCursorScreenPosY()
        baseDl.addRectFilled(cx, cy, cx + baseBarW, cy + 10f, TangoPalette.BAR_TRACK.u32())
        val normBase = if (param.maxClamp > param.minClamp) ((param.baseValue - param.minClamp) / (param.maxClamp - param.minClamp)).coerceIn(0f, 1f) else param.baseValue.coerceIn(0f, 1f)
        baseDl.addRectFilled(cx, cy, cx + baseBarW * normBase, cy + 10f, CvTheme.getThemeColor("base"))
        ImGui.dummy(baseBarW, 10f)
        }
        ImGui.endChild()
        ImGui.popStyleVar()
    }
}
