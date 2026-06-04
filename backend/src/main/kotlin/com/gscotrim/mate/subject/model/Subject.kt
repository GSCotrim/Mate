package com.gscotrim.mate.subject.model

import java.util.UUID

data class Subject(
    val id: UUID,
    val name: String,
    val description: String?,
    val orderIndex: Int
)
