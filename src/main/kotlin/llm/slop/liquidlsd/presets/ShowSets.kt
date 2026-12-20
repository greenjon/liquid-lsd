package llm.slop.liquidlsd.presets

import java.io.File

/** Takes the five queues into a [SetDto] and puts them back. Thread 0 only. */
object ShowSets {
    fun capture(): SetDto {
        fun q(files: List<File>, repeat: Boolean, shuffle: Boolean, path: (File) -> String = SessionSerializer::serializeSessionPath) =
            SetQueueDto(files.map(path), repeat, shuffle)
        return SetDto(
            ab = q(PlayQueueManager.queue, PlayQueueManager.isRepeatEnabled, PlayQueueManager.isShuffleEnabled),
            fxAb = q(FXQueueManager.queue, FXQueueManager.isRepeatEnabled, FXQueueManager.isShuffleEnabled),
            bg = q(BgQueueManager.queue, BgQueueManager.isRepeatEnabled, BgQueueManager.isShuffleEnabled),
            fxBg = q(FXBgQueueManager.queue, FXBgQueueManager.isRepeatEnabled, FXBgQueueManager.isShuffleEnabled),
            transitions = q(TransitionQueueManager.queue, TransitionQueueManager.isRepeatEnabled, TransitionQueueManager.isShuffleEnabled,
                SessionSerializer::serializeTransitionItem)
        )
    }

    /**
     * Replaces all five queues and loads nothing: every queue is left not started, so the next advance plays its first item, and a
     * deck already staged for Auto-VJ still goes first. Returns the entries whose file is gone.
     */
    fun recall(
        dto: SetDto,
        isStockTransition: (String) -> Boolean = llm.slop.liquidlsd.rendering.isf.ISFTransitionRegistry::hasTransition
    ): List<String> {
        val missing = mutableListOf<String>()
        fun files(q: SetQueueDto): List<File> =
            SessionSerializer.resolveRestoredQueue(q.items, -1).also { missing += it.unresolvedPaths }.files

        PlayQueueManager.restoreSnapshot(files(dto.ab), -1, emptySet(), emptyList())
        PlayQueueManager.isRepeatEnabled = dto.ab.repeat
        PlayQueueManager.isShuffleEnabled = dto.ab.shuffle
        BgQueueManager.restoreSnapshot(files(dto.bg), -1, emptySet(), emptyList())
        BgQueueManager.isRepeatEnabled = dto.bg.repeat
        BgQueueManager.isShuffleEnabled = dto.bg.shuffle
        FXQueueManager.restoreSaved(files(dto.fxAb), -1, dto.fxAb.repeat, dto.fxAb.shuffle)
        FXBgQueueManager.restoreSaved(files(dto.fxBg), -1, dto.fxBg.repeat, dto.fxBg.shuffle)
        val trans = SessionSerializer.resolveRestoredQueue(dto.transitions.items, -1) {
            SessionSerializer.resolveTransitionItem(it, isStockTransition)
        }
        missing += trans.unresolvedPaths
        TransitionQueueManager.restoreSaved(trans.files, -1, dto.transitions.repeat, dto.transitions.shuffle)
        return missing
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
