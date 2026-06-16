package com.gscotrim.mate.home.model.dto

import java.util.UUID

data class SubjectOverviewResponse(
    val id: UUID,
    val name: String,
    val description: String?,
    val trackCount: Int,
    val completedLessons: Int,
    val totalLessons: Int
)
