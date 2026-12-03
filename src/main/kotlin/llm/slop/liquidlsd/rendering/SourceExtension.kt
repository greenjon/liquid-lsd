package llm.slop.liquidlsd.rendering

import llm.slop.liquidlsd.SessionContext
import mu.KotlinLogging
import java.util.ServiceLoader

private val logger = KotlinLogging.logger {}

/**
 * A family of visual sources compiled into some builds only. The Fractal Flame is one: it lives in src/flame/ and is
 * built with `-Pflames=true`; release builds leave it out (its provenance is unresolved, see
 * docs/developer/clean_room_provenance.md). Core code never names an extension's classes; it asks [SourceExtensions].
 *
 * An implementation is listed in `META-INF/services/llm.slop.liquidlsd.rendering.SourceExtension` of its source set.
 */
interface SourceExtension {
    /** Bundled source ids this extension extracts to library/sources, each a `meta.json` + `shader.frag` folder. */
    val bundledSourceIds: List<String>

    /** A loaded source for [meta] (with its compiled [shader]), or null when [meta] is not one of this extension's. */
    fun createSource(meta: SourceMeta, shader: Shader): DynamicVisualSource?

    /** True when presets of [sourceId] carry parameters built in code, so the preset migrator must not prune them to meta.json. */
    fun keepsAllPresetParameters(sourceId: String): Boolean = false

    /** Fresh parameters of [sourceId] when they are built in code rather than listed in meta.json (no GL needed); else null. */
    fun codeBuiltParameters(sourceId: String): Map<String, llm.slop.liquidlsd.parameters.ModulatableParameter>? = null

    /** Called once after the sources are loaded at startup. */
    fun onSourcesLoaded() {}

    /** Extra rows in Preferences (drawn among the performance settings). */
    fun drawPreferences(session: SessionContext) {}

    /** Extra items in the browser's More menu (drawn inside the open popup). */
    fun drawBrowserMoreMenu() {}

    /** Dialogs the More-menu items open; drawn every frame after the popup. */
    fun drawBrowserDialogs() {}

    /** The browser's More-button tooltip text for this extension's items ("import a .flame file …"), or null. */
    val browserMoreHint: String? get() = null
}

object SourceExtensions {
    /**
     * Source ids that only an extension can load. A library/sources folder with one of these ids (left by a build that had
     * the extension) is skipped when no extension claims it, rather than loaded as a plain shader with no parameters.
     */
    val EXTENSION_SOURCE_IDS = setOf("fractal_flame")

    val all: List<SourceExtension> by lazy {
        ServiceLoader.load(SourceExtension::class.java).toList().also { list ->
            if (list.isNotEmpty()) logger.info { "Source extensions: ${list.joinToString { it::class.simpleName ?: "?" }}" }
        }
    }

    val bundledSourceIds: List<String> get() = all.flatMap { it.bundledSourceIds }

    fun isAvailable(sourceId: String): Boolean = sourceId !in EXTENSION_SOURCE_IDS || sourceId in bundledSourceIds

    fun createSource(meta: SourceMeta, shader: Shader): DynamicVisualSource? = all.firstNotNullOfOrNull { it.createSource(meta, shader) }

    fun keepsAllPresetParameters(sourceId: String): Boolean = all.any { it.keepsAllPresetParameters(sourceId) }

    fun codeBuiltParameters(sourceId: String) = all.firstNotNullOfOrNull { it.codeBuiltParameters(sourceId) }
}

/** A source with a custom colour palette saved in its presets (base64 of the bytes, [llm.slop.liquidlsd.models.DeckPresetDto.palette]). */
interface CustomPaletteSource {
    /** Null = the source's procedural default. */
    var customPalette: ByteArray?
}
