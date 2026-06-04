package com.gscotrim.mate.progress.infrastructure

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "lesson_progress")
class LessonProgressJpa(
    @Id
    val id: UUID,
    @Column(name = "user_id", nullable = false)
    val userId: UUID,
    @Column(name = "lesson_id", nullable = false)
    val lessonId: UUID,
    @Column(name = "completed_at", nullable = false)
    val completedAt: Instant
)
