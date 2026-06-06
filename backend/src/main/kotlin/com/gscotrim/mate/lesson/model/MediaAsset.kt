package com.gscotrim.mate.lesson.model

import java.time.Instant
import java.util.UUID

data class MediaAsset(
    val id: UUID,
    val storageKey: String,
    val contentType: String,
    val byteSize: Long,
    val checksum: String,
    val width: Int?,
    val height: Int?,
    val altText: String,
    val status: MediaAssetStatus,
    val createdAt: Instant
)
