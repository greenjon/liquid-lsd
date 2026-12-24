package llm.slop.liquidlsd.presets

import java.io.File

/** Takes the five queues into a [SetDto] and puts them back. Thread 0 only. */
object ShowSets {
    /** The five queues' files and modes, in [SetDto.queues] order. Taking them reads nothing from disk. */
    class Queued(val queues: List<Queue>) {
        data class Queue(val files: List<File>, val repeat: Boolean, val shuffle: Boolean)

        /**
         * As the Set is written. A built-in transition is told from a file by looking on disk, so on Thread 0 pass a
         * [transitionPath] that doesn't look.
         */
        fun toDto(transitionPath: (File) -> String = SessionSerializer::serializeTransitionItem): SetDto {
            val (ab, fxAb, bg, fxBg, transitions) = queues.mapIndexed { i, q ->
                SetQueueDto(q.files.map(if (i == queues.lastIndex) transitionPath else SessionSerializer::serializeSessionPath), q.repeat, q.shuffle)
            }
            return SetDto(ab = ab, fxAb = fxAb, bg = bg, fxBg = fxBg, transitions = transitions)
        }
    }

    fun queued(): Queued {
        fun q(files: List<File>, repeat: Boolean, shuffle: Boolean) = Queued.Queue(files.toList(), repeat, shuffle)
        return Queued(listOf(
            q(PlayQueueManager.queue, PlayQueueManager.isRepeatEnabled, PlayQueueManager.isShuffleEnabled),
            q(FXQueueManager.queue, FXQueueManager.isRepeatEnabled, FXQueueManager.isShuffleEnabled),
            q(BgQueueManager.queue, BgQueueManager.isRepeatEnabled, BgQueueManager.isShuffleEnabled),
            q(FXBgQueueManager.queue, FXBgQueueManager.isRepeatEnabled, FXBgQueueManager.isShuffleEnabled),
            q(TransitionQueueManager.queue, TransitionQueueManager.isRepeatEnabled, TransitionQueueManager.isShuffleEnabled)
        ))
    }

    fun capture(): SetDto = queued().toDto()

    /** What the live queues and [saved] are compared by, without touching the disk. */
    fun comparable(saved: SetDto): SetDto = saved.copy(
        version = SetDto.VERSION,
        transitions = saved.transitions.copy(items = saved.transitions.items.map(::transitionKey))
    )

    /** [comparable] of the live queues. */
    fun comparableLive(): SetDto = comparable(queued().toDto(SessionSerializer::serializeSessionPath))

    /** A transition preset by its path, a transition shader by its name, whether it is a file or built in. */
    private fun transitionKey(entry: String): String =
        if (entry.endsWith(".lsdtrans", ignoreCase = true)) entry else TransitionOps.stockIdFor(File(entry))

    /** A Set with its files looked up: [queues] in [SetDto.queues] order, [missing] the entries whose file is gone. */
    class Found(val dto: SetDto, val queues: List<List<File>>, val missing: List<String>)

    /** Looks the files of [dto] up on disk: for the IO thread. */
    fun find(
        dto: SetDto,
        isStockTransition: (String) -> Boolean = llm.slop.liquidlsd.rendering.isf.ISFTransitionRegistry::hasTransition
    ): Found {
        val missing = mutableListOf<String>()
        val queues = dto.queues.mapIndexed { i, q ->
            val found = if (i < dto.queues.lastIndex) SessionSerializer.resolveRestoredQueue(q.items, -1)
            else SessionSerializer.resolveRestoredQueue(q.items, -1) { SessionSerializer.resolveTransitionItem(it, isStockTransition) }
            missing += found.unresolvedPaths
            found.files
        }
        return Found(dto, queues, missing)
    }

    fun recall(dto: SetDto, isStockTransition: (String) -> Boolean): List<String> = recall(find(dto, isStockTransition))

    /**
     * Replaces all five queues and loads nothing: every queue is left not started, so the next advance plays its first item, and a
     * deck already staged for Auto-VJ still goes first. Returns the entries whose file is gone.
     */
    fun recall(found: Found): List<String> {
        val dto = found.dto
        val (ab, fxAb, bg, fxBg, transitions) = found.queues
        PlayQueueManager.restoreSnapshot(ab, -1, emptySet(), emptyList())
        PlayQueueManager.isRepeatEnabled = dto.ab.repeat
        PlayQueueManager.isShuffleEnabled = dto.ab.shuffle
        BgQueueManager.restoreSnapshot(bg, -1, emptySet(), emptyList())
        BgQueueManager.isRepeatEnabled = dto.bg.repeat
        BgQueueManager.isShuffleEnabled = dto.bg.shuffle
        FXQueueManager.restoreSaved(fxAb, -1, dto.fxAb.repeat, dto.fxAb.shuffle)
        FXBgQueueManager.restoreSaved(fxBg, -1, dto.fxBg.repeat, dto.fxBg.shuffle)
        TransitionQueueManager.restoreSaved(transitions, -1, dto.transitions.repeat, dto.transitions.shuffle)
        return found.missing
    }

    /** Everything a recall changes, to undo it: items, playing positions, shuffle history and modes. Returns what puts it back. */
    fun snapshot(): () -> Unit {
        val ab = PlayQueueManager
        val bg = BgQueueManager
        val abFiles = ab.queue.toList(); val abActive = ab.activeIndex
        val abPlayed = ab.playedIndices.toSet(); val abHistory = ab.playbackHistory.toList()
        val abRepeat = ab.isRepeatEnabled; val abShuffle = ab.isShuffleEnabled
        val bgFiles = bg.queue.toList(); val bgActive = bg.activeIndex
        val bgPlayed = bg.playedIndices.toSet(); val bgHistory = bg.playbackHistory.toList()
        val bgRepeat = bg.isRepeatEnabled; val bgShuffle = bg.isShuffleEnabled
        val engines = listOf(FXQueueManager, FXBgQueueManager, TransitionQueueManager).map(::engineSnapshot)
        return {
            ab.restoreSnapshot(abFiles, abActive, abPlayed, abHistory)
            ab.isRepeatEnabled = abRepeat
            ab.isShuffleEnabled = abShuffle
            bg.restoreSnapshot(bgFiles, bgActive, bgPlayed, bgHistory)
            bg.isRepeatEnabled = bgRepeat
            bg.isShuffleEnabled = bgShuffle
            engines.forEach { it() }
        }
    }

    private fun engineSnapshot(e: QueueEngine): () -> Unit {
        val files = e.queue.toList()
        val active = e.activeIndex
        val played = e.playedIndices.toSet()
        val history = e.playbackHistory.toList()
        val repeat = e.isRepeatEnabled
        val shuffle = e.isShuffleEnabled
        return {
            e.restoreSnapshot(files, active, played, history)
            e.isRepeatEnabled = repeat
            e.isShuffleEnabled = shuffle
        }
    }
}
