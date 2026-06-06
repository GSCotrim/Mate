package com.gscotrim.mate.lesson.model.dto

import java.net.URI
import java.time.Instant
import java.util.UUID

data class MediaMintResponse(
    val id: UUID,
    val key: String,
    val status: String,
    val uploadUrl: URI?,
    val uploadExpiresAt: Instant?
)
