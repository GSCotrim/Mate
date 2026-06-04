package com.gscotrim.mate.lesson.model

import java.util.UUID

data class ExerciseOption(
    val id: UUID,
    val orderIndex: Int,
    val text: String,
    val isCorrect: Boolean,
    val feedback: String?
)
