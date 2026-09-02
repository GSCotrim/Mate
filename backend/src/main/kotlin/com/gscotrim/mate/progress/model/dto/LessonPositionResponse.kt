package com.gscotrim.mate.progress.model.dto

import java.util.UUID

data class LessonPositionResponse(
    val resumeBlockId: UUID?,
    val blocksReached: Int,
    val totalBlocks: Int,
    val percent: Int
)
