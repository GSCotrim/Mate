package com.gscotrim.mate.lesson.model

import java.util.UUID

data class LessonBlock(
    val id: UUID,
    val orderIndex: Int,
    val type: BlockType,
    val contentMarkdown: String?,
    val exercise: Exercise?,
    val interactive: InteractiveSpec? = null
)
