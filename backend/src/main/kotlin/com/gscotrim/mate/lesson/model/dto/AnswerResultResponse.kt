package com.gscotrim.mate.lesson.model.dto

data class AnswerResultResponse(
    val correct: Boolean,
    val feedback: String?,
    val explanation: String?
)
