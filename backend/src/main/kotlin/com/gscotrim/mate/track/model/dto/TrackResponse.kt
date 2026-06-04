package com.gscotrim.mate.track.model.dto

import com.gscotrim.mate.lesson.model.dto.LessonSummaryResponse
import java.util.UUID

data class TrackResponse(
    val id: UUID,
    val title: String,
    val description: String?,
    val lessons: List<LessonSummaryResponse>
)
