package com.gscotrim.mate.content.infrastructure

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "content_version")
class ContentVersionJpa(
    @Id
    val id: UUID,
    @Column(nullable = false)
    val version: String,
    @Column(name = "release_ref")
    val releaseRef: String?,
    @Column(name = "bundle_hash", nullable = false)
    val bundleHash: String,
    @Column(name = "loaded_at", nullable = false)
    val loadedAt: Instant
)
