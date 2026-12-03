package llm.slop.liquidlsd.rendering

import imgui.ImGui
import llm.slop.liquidlsd.SessionContext
import llm.slop.liquidlsd.ui.AppPreferencesStore
import llm.slop.liquidlsd.ui.ImGuiFileBrowser
import llm.slop.liquidlsd.ui.UITheme
import llm.slop.liquidlsd.ui.itemTooltip
import java.io.File

/**
 * The Fractal Flame as a [SourceExtension]: compiled only with `-Pflames=true` (src/flame/), so release builds carry
 * none of it. Registered in META-INF/services/llm.slop.liquidlsd.rendering.SourceExtension.
 */
class FlameExtension : SourceExtension {
    override val bundledSourceIds = listOf(FlameSource.SOURCE_ID)

    override fun createSource(meta: SourceMeta, shader: Shader): DynamicVisualSource? =
        if (meta.id != FlameSource.SOURCE_ID) null else FlameSource(
            id = meta.id,
            displayName = meta.name,
            shader = shader,
            parameters = FlameGenome.buildParameters(),
            ownsShader = true,
            categories = meta.categories
        )

    // The flame genome is built in code: meta.json lists only the tone-map inputs
    override fun keepsAllPresetParameters(sourceId: String) = sourceId == FlameSource.SOURCE_ID

    override fun codeBuiltParameters(sourceId: String) = if (sourceId == FlameSource.SOURCE_ID) FlameGenome.buildParameters() else null

    // first scan of the Garden on the preset IO thread, so a Pool / Breed deck in the restored session has offspring to draw
    override fun onSourcesLoaded() = llm.slop.liquidlsd.presets.Garden.refreshPool()

    override fun drawPreferences(session: SessionContext) {
        val tiers = FlameQualityTier.entries
        val tierIdx = imgui.type.ImInt(FlameQualityTier.fromName(session.uiTheme.flameQuality).ordinal)
        ImGui.setNextItemWidth(200f)
        if (ImGui.combo("Flame Quality", tierIdx, tiers.map { it.label }.toTypedArray())) {
            session.uiTheme.flameQuality = tiers[tierIdx.get()].name
            AppPreferencesStore.savePreferences()
        }
        itemTooltip("How many points, drawing passes per frame and how big a sprite each Fractal Flame deck uses on this machine. Presets do not store it, so a flame looks the same, only smoother or rougher, on a slower or faster GPU. Low suits integrated graphics.")

        val flameBudget = floatArrayOf(session.uiTheme.flameBudgetMs)
        ImGui.setNextItemWidth(200f)
        if (ImGui.sliderFloat("Flame GPU Budget (ms)", flameBudget, 0f, UITheme.FLAME_BUDGET_MAX_MS, if (flameBudget[0] <= 0f) "off" else "%.1f ms")) {
            session.uiTheme.flameBudgetMs = flameBudget[0]
        }
        if (ImGui.isItemDeactivatedAfterEdit()) AppPreferencesStore.savePreferences()
        itemTooltip("GPU time each Fractal Flame deck may use per frame. When a deck runs over, it draws fewer points (the Flame Quality tier's point count stays the ceiling) and wins them back when there is room, so a show holds its frame rate on any GPU. 0 = off: always use the tier's full point count.")
    }

    override val browserMoreHint get() = "import a .flame file as Fractal Flame presets"

    private val importBrowser by lazy { ImGuiFileBrowser("##flameImportBrowser") }

    override fun drawBrowserMoreMenu() {
        if (ImGui.menuItem("Import Flame...")) importBrowser.open(ImGuiFileBrowser.Mode.LOAD, File(".").canonicalFile, "", listOf(".flame"))
        itemTooltip("Import a .flame genome (your own file) as Fractal Flame presets in library/presets/imported-flames/.\nVariations the generator does not have are skipped; the preset's notes list what was dropped.")
    }

    /** The import runs off thread 0; [llm.slop.liquidlsd.presets.FlameImportOps] posts the result toast when it finishes. */
    override fun drawBrowserDialogs() {
        importBrowser.draw { file -> llm.slop.liquidlsd.presets.FlameImportOps.importFile(file) }
    }
}
