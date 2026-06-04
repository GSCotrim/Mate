package com.gscotrim.mate.lesson.model.dto

data class ContentBlockResponse(
    val contentMarkdown: String
) : LessonBlockResponse {
    override val type = LessonBlockResponse.CONTENT_TYPE
}
