package llm.slop.liquidlsd.ui.browser

import llm.slop.liquidlsd.tour.Ui
import imgui.ImGui
import imgui.flag.ImGuiCol
import imgui.flag.ImGuiStyleVar
import llm.slop.liquidlsd.ui.Icons
import llm.slop.liquidlsd.ui.itemTooltip

/**
 * Helper to draw a right-aligned vertical kebab ("⋮") button on list/grid rows.
 * Appears when the row is hovered, selected (via mouse or keyboard/arrow keys),
 * or when its context popup menu is currently open.
 *
 * Left-clicking or right-clicking the button opens the popup identified by [popupId].
 */
object BrowserRowMoreButton {

    /**
     * Draws the vertical kebab button on the current row.
     *
     * @param popupId The unique popup ID for this item's context menu.
     * @param isRowHovered Whether the main row item is hovered (from `ImGui.isItemHovered()`).
     * @param isSelected Whether the row is selected.
     * @param idSuffix A unique ID suffix for the button (e.g. index or paramKey).
     * @param btnWidth Width of the button in pixels (defaults to 20f).
     * @param btnHeight Height of the button in pixels (0f to match last item height).
     * @param tooltip Optional tooltip when hovering the button directly.
     * @return true if the button was clicked on this frame.
     */
    fun draw(
        popupId: String,
        isRowHovered: Boolean,
        isSelected: Boolean,
        idSuffix: String,
        btnWidth: Float = 20f,
        btnHeight: Float = 0f,
        tooltip: String = "Row options..."
    ): Boolean {
        val isPopupOpen = ImGui.isPopupOpen(popupId)
        val rowH = if (btnHeight > 0f) btnHeight else ImGui.getItemRectSizeY().coerceAtLeast(ImGui.getTextLineHeight())

        val btnMinX = ImGui.getCursorScreenPosX()
        val btnMinY = ImGui.getCursorScreenPosY()

        ImGui.pushStyleColor(ImGuiCol.Button, 0f, 0f, 0f, 0f)
        ImGui.pushStyleColor(ImGuiCol.ButtonHovered, 1f, 1f, 1f, 0.15f)
        ImGui.pushStyleColor(ImGuiCol.ButtonActive, 1f, 1f, 1f, 0.25f)
        // No frame of its own (the theme's frame border would box every row); the outline is drawn below, on hover only.
        ImGui.pushStyleColor(ImGuiCol.Border, 0f, 0f, 0f, 0f)
        ImGui.pushStyleColor(ImGuiCol.BorderShadow, 0f, 0f, 0f, 0f)

        ImGui.pushStyleVar(ImGuiStyleVar.FramePadding, 0f, 0f)

        // An invisible-looking button keeps the hit area on every row; only the dots (and the hover outline) show.
        val clicked = Ui.button("##row_more_$idSuffix", btnWidth, rowH)
        val isBtnHovered = ImGui.isItemHovered()

        val isVisible = isRowHovered || isBtnHovered || isSelected || isPopupOpen

        if (isBtnHovered) {
            ImGui.getWindowDrawList().addRect(btnMinX, btnMinY, btnMinX + btnWidth, btnMinY + rowH, ImGui.getColorU32(ImGuiCol.TextDisabled), 3f)
        }
        if (isVisible) {
            val dl = ImGui.getWindowDrawList()
            val dotCol = if (isBtnHovered) {
                ImGui.getColorU32(ImGuiCol.Text)
            } else {
                ImGui.getColorU32(ImGuiCol.TextDisabled)
            }
            val cx = btnMinX + btnWidth * 0.5f
            val cy = btnMinY + rowH * 0.5f
            val r = 2.5f
            val spacing = 7.0f

            dl.addCircleFilled(cx, cy - spacing, r, dotCol)
            dl.addCircleFilled(cx, cy, r, dotCol)
            dl.addCircleFilled(cx, cy + spacing, r, dotCol)
        }

        val isItemRightClicked = isBtnHovered && ImGui.isItemClicked(1)
        if (clicked || isItemRightClicked) {
            ImGui.closeCurrentPopup()
            ImGui.openPopup(popupId)
        }

        if (isVisible && tooltip.isNotEmpty() && !isPopupOpen && !ImGui.isPopupOpen(popupId)) {
            itemTooltip(tooltip)
        }

        ImGui.popStyleVar()
        ImGui.popStyleColor(5)

        return clicked || isItemRightClicked
    }
}
