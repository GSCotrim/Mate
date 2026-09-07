package com.gscotrim.mate.progress.infrastructure

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table
import java.io.Serializable
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "lesson_position")
@IdClass(LessonPositionJpaId::class)
class LessonPositionJpa(
    @Id
    @Column(name = "user_id", nullable = false)
    val userId: UUID,
    @Id
    @Column(name = "lesson_id", nullable = false)
    val lessonId: UUID,
    @Column(name = "block_id", nullable = false)
    val blockId: UUID,
    @Column(name = "updated_at", nullable = false)
    val updatedAt: Instant
)

data class LessonPositionJpaId(
    val userId: UUID = UuidZero.VALUE,
    val lessonId: UUID = UuidZero.VALUE
) : Serializable

private object UuidZero {
    val VALUE: UUID = UUID(0L, 0L)
}
