package com.gscotrim.mate.track.infrastructure

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "tracks")
class TrackJpa(
    @Id
    val id: UUID,
    @Column(name = "subject_id", nullable = false)
    val subjectId: UUID,
    @Column(nullable = false)
    val title: String,
    @Column
    val description: String?,
    @Column(name = "order_index", nullable = false)
    val orderIndex: Int
)
