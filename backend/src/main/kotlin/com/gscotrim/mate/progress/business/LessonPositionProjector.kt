package com.gscotrim.mate.progress.business

import com.gscotrim.mate.progress.model.dto.LessonPositionResponse
import java.util.UUID
import kotlin.math.min
import kotlin.math.roundToInt

object LessonPositionProjector {

    private const val COMPLETE_PERCENT = 100
    private const val MAX_INCOMPLETE_PERCENT = 99
    private const val PERCENT_SCALE = 100.0

    fun project(
        storedBlockId: UUID?,
        orderedBlockIds: List<UUID>,
        completed: Boolean
    ): LessonPositionResponse {
        val total = orderedBlockIds.size
        val storedIndex = storedBlockId
            ?.takeIf { it in orderedBlockIds }
            ?.let { orderedBlockIds.indexOf(it) }

        if (storedIndex == null) {
            return LessonPositionResponse(
                resumeBlockId = null,
                blocksReached = 0,
                totalBlocks = total,
                percent = if (completed) COMPLETE_PERCENT else 0
            )
        }

        val blocksReached = storedIndex + 1
        val blockPercent = (blocksReached * PERCENT_SCALE / total).roundToInt()
        val percent = if (completed) COMPLETE_PERCENT else min(blockPercent, MAX_INCOMPLETE_PERCENT)

        return LessonPositionResponse(
            resumeBlockId = storedBlockId,
            blocksReached = blocksReached,
            totalBlocks = total,
            percent = percent
        )
    }
}
