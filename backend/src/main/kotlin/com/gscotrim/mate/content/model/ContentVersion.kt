package com.gscotrim.mate.content.model

import java.time.Instant
import java.util.UUID

data class ContentVersion(
    val id: UUID,
    val version: String,
    val releaseRef: String?,
    val bundleHash: String,
    val loadedAt: Instant
)
