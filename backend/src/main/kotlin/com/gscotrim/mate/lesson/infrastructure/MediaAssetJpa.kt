package com.gscotrim.mate.lesson.infrastructure

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "media_assets")
class MediaAssetJpa(
    @Id
    val id: UUID,
    @Column(name = "storage_key", nullable = false, unique = true)
    val storageKey: String,
    @Column(name = "content_type", nullable = false)
    val contentType: String,
    @Column(name = "byte_size", nullable = false)
    val byteSize: Long,
    @Column(nullable = false)
    val checksum: String,
    @Column
    val width: Int?,
    @Column
    val height: Int?,
    @Column(name = "alt_text", nullable = false)
    val altText: String,
    @Column(nullable = false)
    val status: String,
    @Column(name = "created_at", nullable = false)
    val createdAt: Instant
)
