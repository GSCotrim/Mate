package com.gscotrim.mate.subject.model.dto

import java.util.UUID

data class SubjectResponse(
    val id: UUID,
    val name: String,
    val description: String?
)
