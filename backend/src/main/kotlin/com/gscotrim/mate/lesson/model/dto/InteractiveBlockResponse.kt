package com.gscotrim.mate.lesson.model.dto

import com.gscotrim.mate.lesson.model.InteractiveSpec
import java.util.UUID

data class InteractiveBlockResponse(
    val id: UUID,
    val interactive: InteractiveSpec
) : LessonBlockResponse {
    override val type = LessonBlockResponse.INTERACTIVE_TYPE
}
