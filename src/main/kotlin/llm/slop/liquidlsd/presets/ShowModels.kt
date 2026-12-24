package llm.slop.liquidlsd.presets

import kotlinx.serialization.Serializable
import llm.slop.liquidlsd.models.ModulatorDto

/** The two kinds of show file. The file name is the item's name. */
enum class ShowKind(val label: String, val extension: String) {
    /** What plays: the contents of the five queues. */
    SET("Set", "lsdset"),
    /** How it moves: the triggers and the crossfade time. */
    STYLE("Style", "lsdstyle")
}

/** One queue of a Set. Items are written as in the session file (`${LIBRARY}/...`, or a stock transition's id). */
@Serializable
data class SetQueueDto(val items: List<String> = emptyList(), val repeat: Boolean = false, val shuffle: Boolean = false)

@Serializable
data class SetDto(
    val version: Int = VERSION,
    val ab: SetQueueDto = SetQueueDto(),
    val fxAb: SetQueueDto = SetQueueDto(),
    val bg: SetQueueDto = SetQueueDto(),
    val fxBg: SetQueueDto = SetQueueDto(),
    val transitions: SetQueueDto = SetQueueDto()
) {
    val queues: List<SetQueueDto> get() = listOf(ab, fxAb, bg, fxBg, transitions)

    fun mapItems(change: (List<String>) -> List<String>): SetDto {
        fun q(d: SetQueueDto) = d.copy(items = change(d.items))
        return copy(ab = q(ab), fxAb = q(fxAb), bg = q(bg), fxBg = q(fxBg), transitions = q(transitions))
    }

    companion object {
        /** The newest Set file this build knows. */
        const val VERSION = 1
    }
}

/** A trigger's base and its modulators, without anything MIDI: a Style never carries a controller mapping. */
@Serializable
data class StyleTriggerDto(val base: Float = 0f, val modulators: List<ModulatorDto> = emptyList())

@Serializable
data class StyleDto(
    val version: Int = 1,
    val autoAb: Boolean = false,
    val autoBg: Boolean = false,
    val autoTransitions: Boolean = true,
    val autoFxAb: Boolean = false,
    val autoFxBg: Boolean = false,
    /** Crossfade time in seconds. */
    val crossfadeTime: StyleTriggerDto = StyleTriggerDto(5f),
    /** By trigger name ([ShowStyles.triggers]); a trigger that isn't listed has no modulation. */
    val triggers: Map<String, StyleTriggerDto> = emptyMap()
)
