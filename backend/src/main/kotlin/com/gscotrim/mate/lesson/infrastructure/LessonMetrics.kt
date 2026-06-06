package com.gscotrim.mate.lesson.infrastructure

import com.gscotrim.mate.lesson.model.BlockType
import kotlin.math.max
import kotlin.math.roundToInt

private const val CONTENT_MINUTES_PER_BLOCK = 2.0
private const val MINUTES_PER_EXERCISE = 1.5
private const val MINIMUM_ESTIMATED_MINUTES = 1

data class LessonBlockCounts(
    val contentBlockCount: Int,
    val exerciseCount: Int
)

fun LessonBlockCounts.toEstimatedMinutes(): Int {
    val rawMinutes = contentBlockCount * CONTENT_MINUTES_PER_BLOCK + exerciseCount * MINUTES_PER_EXERCISE
    return max(MINIMUM_ESTIMATED_MINUTES, rawMinutes.roundToInt())
}

fun List<LessonBlockTypeCount>.toBlockCountsByLessonId(): Map<java.util.UUID, LessonBlockCounts> =
    groupBy { it.lessonId }.mapValues { (_, counts) ->
        LessonBlockCounts(
            contentBlockCount = counts.countFor(BlockType.CONTENT),
            exerciseCount = counts.countFor(BlockType.EXERCISE)
        )
    }

private fun List<LessonBlockTypeCount>.countFor(blockType: BlockType): Int =
    firstOrNull { it.type == blockType.name }?.count?.toInt() ?: 0
