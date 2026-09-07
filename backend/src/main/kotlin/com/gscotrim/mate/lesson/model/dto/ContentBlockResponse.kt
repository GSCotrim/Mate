package com.gscotrim.mate.lesson.model.dto

import java.util.UUID

data class ContentBlockResponse(
    val id: UUID,
    val contentMarkdown: String
) : LessonBlockResponse {
    override val type = LessonBlockResponse.CONTENT_TYPE
}
