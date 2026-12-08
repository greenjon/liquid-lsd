package llm.slop.liquidlsd.ui.browser

import llm.slop.liquidlsd.tour.Ui
import llm.slop.liquidlsd.ui.SmoothScroll
import imgui.ImGui
import imgui.flag.ImGuiKey
import imgui.type.ImBoolean
import imgui.type.ImString
import llm.slop.liquidlsd.SessionContext
import llm.slop.liquidlsd.models.FXSlotDto
import llm.slop.liquidlsd.models.toDto
import llm.slop.liquidlsd.presets.TransitionOps
import llm.slop.liquidlsd.rendering.Mixer
import llm.slop.liquidlsd.rendering.isf.ISFFilter
import llm.slop.liquidlsd.rendering.isf.ISFTransitionRegistry
import llm.slop.liquidlsd.ui.AssetItem
import llm.slop.liquidlsd.ui.AssetType
import llm.slop.liquidlsd.ui.FileSystemManager
import llm.slop.liquidlsd.ui.Icons
import llm.slop.liquidlsd.ui.LibraryPanel
import llm.slop.liquidlsd.ui.SavePresetModal
import llm.slop.liquidlsd.ui.TransitionSave
import llm.slop.liquidlsd.ui.UITheme
import llm.slop.liquidlsd.ui.itemTooltip
import llm.slop.liquidlsd.ui.pushOpenDropdownPadding
import llm.slop.liquidlsd.ui.popOpenDropdownPadding
import llm.slop.liquidlsd.ui.pushOpenDropdownFont
import llm.slop.liquidlsd.ui.popOpenDropdownFont
import llm.slop.liquidlsd.ui.DROPDOWN_ROW_HEIGHT
import llm.slop.liquidlsd.ui.selectableRow
import mu.KotlinLogging
import java.io.File

/**
 * Transition row helpers for the unified browser: stock ISF transition shaders
 * and saved transition presets (.lsdtrans) in one filterable list, mirroring
 * FXBrowserPanel's stock/saved merge. Unlike FX_STOCK filters, stock transitions
 * support Add to Transition Queue / Add to Playlist same as saved presets — only
 * Rename/Clone/Delete (file lifecycle ops) are preset-only.
 */
object TransitionBrowserPanel {
    private val logger = KotlinLogging.logger {}

    private const val STOCK_PATH_PREFIX = "stock-trans://"

    val selection = MultiSelectionModel<AssetItem>()
    var selectedAsset: AssetItem?
        get() = selection.leadItem
        set(value) {
            selection.setSingle(value)
        }
    var filteredRows: List<AssetItem> = emptyList()

    /** The row loop, used by the unified [BrowserPane]. [infoFor] is drawn as a muted second column; [contextExtras] adds items on top of each row menu. */
    internal fun drawRows(
        session: SessionContext, mixer: Mixer, rows: List<AssetItem>,
        infoFor: ((AssetItem) -> String)? = null, contextExtras: ((AssetItem) -> Unit)? = null, playlistRows: PlaylistRows? = null,
        target: ApplyTarget? = null
    ) {
        val loaded = LoadedMarks.fxSnapshot(mixer)
        rows.forEachIndexed { index, asset ->
            ImGui.pushID(index)
            drawRow(session, mixer, rows, asset, index, 20f, infoFor?.invoke(asset) ?: "", contextExtras, playlistRows, target, loaded.marksFor(asset))
            ImGui.popID()
        }
        playlistRows?.finish()
    }

    private fun drawRow(
        session: SessionContext, mixer: Mixer, rows: List<AssetItem>, asset: AssetItem, index: Int, btnW: Float,
        info: String = "", contextExtras: ((AssetItem) -> Unit)? = null, playlistRows: PlaylistRows? = null,
        target: ApplyTarget? = null, marks: List<LoadedMarks.Mark> = emptyList()
    ) {
        // Stock shaders leave the icon slot blank; saved transitions keep their mark.
        val icon = if (asset.type == AssetType.TRANSITION_STOCK) null else Icons.ACTIVITY
        val isSelected = selection.isSelected(asset)
        val popupId = "trans_browser_context_$index"

        val availW = ImGui.getContentRegionAvailX()
        val itemW = (availW - btnW - 4f - LoadedMarks.GUTTER_W).coerceAtLeast(10f)
        if (target?.isApplied(asset) == true) LoadedMarks.drawBoundFill(availW - btnW - 4f, DROPDOWN_ROW_HEIGHT)
        val gutter = LoadedMarks.beginGutter()

        if (isSelected) SmoothScroll.follow(LibraryPanel.shouldScrollToSelection)

        var nameElided = false
        session.uiTheme.withFont(UITheme.FontLevel.PRESET_NAME) {
            PresetListPanel.rowSelectable("trans_browser_$index", icon, PresetListPanel.rowName(asset), info, asset.gpuCost, isSelected, itemW)
            nameElided = PresetListPanel.lastNameElided
        }
        llm.slop.liquidlsd.tour.WidgetRegistry.note { PresetListPanel.tourRowKey(BrowseKind.TRANS, asset) }
        LoadedMarks.drawGutter(gutter, marks, DROPDOWN_ROW_HEIGHT)
        val isRowHovered = ImGui.isItemHovered()
        // The tooltip text is built only for the hovered row, not for every row every frame.
        if (isRowHovered) {
            val about = if (asset.type == AssetType.TRANSITION_STOCK) {
                "Stock ISF transition shader — apply, queue, or add to a playlist."
            } else {
                "Saved transition preset (.lsdtrans) — apply, queue, add to a playlist, or manage."
            }
            val how = if (target != null) "Click: apply. Right-click: more." else "Double-click or Enter: apply to the mixer. Ctrl/Shift+click: select several. Right-click: more."
            itemTooltip(listOfNotNull(PresetListPanel.fullNameTip(asset, nameElided), LoadedMarks.tooltipOrNull(marks), about, how).joinToString("\n"))
        }

        if (ImGui.isItemClicked(0)) {
            LibraryPanel.activeSelectionSource = LibraryPanel.SelectionSource.PRESETS
            PresetListPanel.pressSelect(selection, asset, rows, target)
            DockActions.tap(target, asset)
        }
        if (ImGui.isItemClicked(1)) {
            LibraryPanel.activeSelectionSource = LibraryPanel.SelectionSource.PRESETS
            if (!selection.isSelected(asset)) selection.setSingle(asset)
            ImGui.openPopup(popupId)
        }

        if (isRowHovered && ImGui.isMouseDoubleClicked(0)) {
            DockActions.doubleClick(session, mixer, null, BrowseKind.TRANS, asset, target)
        }

        // Drag source: both stock and saved presets resolve to a real file path under ASSET_ITEM,
        // matching whatever drop targets (crossfader track, transition picker) already accept.
        if (ImGui.beginDragDropSource()) {
            PresetListPanel.dragStarted()
            if (playlistRows != null) {
                ImGui.setDragDropPayload(PAYLOAD_PLAYLIST_ITEM, playlistRows.indexOfRow(index) as Any)
                ImGui.textUnformatted(asset.name)
                ImGui.endDragDropSource()
            } else {
                // A drag from inside a multi-selection carries every selected transition, one path per line.
                val targets = targetsOf(rows, asset)
                ImGui.setDragDropPayload("ASSET_ITEM", targets.joinToString("\n") { fileFor(it).path } as Any)
                ImGui.textUnformatted(if (targets.size > 1) "Moving ${targets.size} transitions" else asset.name)
                ImGui.endDragDropSource()
            }
        }

        PresetListPanel.releaseSelect(selection, asset, rows, target)
        playlistRows?.dropTarget(index)

        ImGui.sameLine(0f, 0f)
        BrowserRowMoreButton.draw(popupId, isRowHovered, isSelected, "trans_browser_$index", btnW)

        pushOpenDropdownPadding()
        if (ImGui.beginPopup(popupId)) {
            pushOpenDropdownFont()
            BrowserPane.applyMenuItem(target, asset)
            if (contextExtras != null) {
                contextExtras(asset)
                ImGui.separator()
            }
            if (selection.count > 1 && selection.isSelected(asset)) drawMultiMenu(session, rows) else drawContextMenu(session, mixer, asset)
            popOpenDropdownFont()
            ImGui.endPopup()
        }
        popOpenDropdownPadding()
    }

    /** The rows a row action covers: the selection when [asset] is in it, else [asset] alone. */
    private fun targetsOf(rows: List<AssetItem>, asset: AssetItem): List<AssetItem> {
        val inOrder = selection.getSelectedInOrder(rows)
        return if (inOrder.any { it.path == asset.path }) inOrder else listOf(asset)
    }

    /** The row menu while several rows are selected: queue and playlist for all of them, delete for the saved ones. */
    private fun drawMultiMenu(session: SessionContext, rows: List<AssetItem>) {
        val selected = selection.getSelectedInOrder(rows)
        val n = "${selected.size} Transitions"
        ImGui.textDisabled("$n Selected")
        ImGui.separator()
        if (Ui.menuItem("Add $n to Transition Queue")) QueueOps.append(QueueDrop.Queue.TRANS, selected.map { fileFor(it) }, session.parametersState)
        PlaylistMenu.draw(BrowseKind.TRANS, selected.map { fileFor(it).path })
        val saved = selected.filter { it.type == AssetType.TRANSITION_PRESET }
        if (saved.isNotEmpty()) {
            ImGui.separator()
            if (Ui.menuItem(if (saved.size > 1) "Delete ${saved.size} Saved Transitions..." else "Delete 1 Saved Transition...")) {
                BrowserPopupHandler.openDeleteConfirmation(saved)
            }
        }
    }

    /** Resolves [asset] to its backing file — a bundled `.fs` for stock shaders, or the saved `.lsdtrans` path. */
    fun fileFor(asset: AssetItem): File {
        return if (asset.type == AssetType.TRANSITION_STOCK) {
            val id = asset.path.removePrefix(STOCK_PATH_PREFIX)
            val trans = ISFTransitionRegistry.availableTransitions.find { it.id == id }
            trans?.baseDir?.let { File(it, "$id.fs") } ?: File(id)
        } else {
            File(asset.path)
        }
    }

    internal fun applyToMixer(session: SessionContext, mixer: Mixer, asset: AssetItem) {
        if (asset.type == AssetType.TRANSITION_STOCK) {
            val id = asset.path.removePrefix(STOCK_PATH_PREFIX)
            logger.info { "Applying stock transition $id to mixer" }
            TransitionOps.setStock(id)
        } else {
            TransitionOps.loadPreset(fileFor(asset))
        }
    }

    private fun drawContextMenu(session: SessionContext, mixer: Mixer, asset: AssetItem) {
        if (Ui.menuItem("Apply to Mixer")) {
            applyToMixer(session, mixer, asset)
            BrowseRecents.note(asset)
        }
        ImGui.separator()
        if (Ui.menuItem("Add to Transition Queue")) {
            QueueOps.append(QueueDrop.Queue.TRANS, listOf(fileFor(asset)), session.parametersState)
        }
        PlaylistMenu.draw(BrowseKind.TRANS, listOf(fileFor(asset).path))

        if (asset.type == AssetType.TRANSITION_PRESET) {
            ImGui.separator()
            if (Ui.menuItem("Rename...")) BrowserPopupHandler.openRename(asset)
            if (Ui.menuItem("Clone")) {
                FileSystemManager.cloneFile(asset.path).onSuccess {
                    LibraryPanel.refreshAssets()
                }
            }
            if (Ui.menuItem("Delete...")) BrowserPopupHandler.openDeleteConfirmation(listOf(asset))
            ImGui.separator()
            if (Ui.menuItem("Reveal in File Manager")) BrowserPopupHandler.revealInFileManager(File(asset.path))
        }
    }
}
