package com.gscotrim.mate.track.model.dto

import java.util.UUID

data class TrackSummaryResponse(
    val id: UUID,
    val title: String,
    val description: String?
)
