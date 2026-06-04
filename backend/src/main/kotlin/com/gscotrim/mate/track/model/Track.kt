package com.gscotrim.mate.track.model

import java.util.UUID

data class Track(
    val id: UUID,
    val subjectId: UUID,
    val title: String,
    val description: String?,
    val orderIndex: Int
)
