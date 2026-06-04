package com.gscotrim.mate.lesson.model.dto

import java.util.UUID

data class AnswerRequest(
    val optionId: UUID?,
    val answer: String?
)
