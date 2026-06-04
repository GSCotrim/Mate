package com.gscotrim.mate.lesson.model

import java.util.UUID

data class Exercise(
    val id: UUID,
    val type: ExerciseType,
    val prompt: String,
    val options: List<ExerciseOption>,
    val correctAnswer: String?,
    val explanation: String?
)
