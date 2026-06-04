package com.gscotrim.mate.lesson.model.dto

import com.fasterxml.jackson.annotation.JsonInclude
import java.util.UUID

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ExerciseResponse(
    val id: UUID,
    val type: String,
    val prompt: String,
    val options: List<OptionResponse>?
)
