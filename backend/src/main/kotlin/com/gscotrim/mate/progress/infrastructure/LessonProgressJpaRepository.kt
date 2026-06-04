package com.gscotrim.mate.progress.infrastructure

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.util.UUID

interface LessonProgressJpaRepository : JpaRepository<LessonProgressJpa, UUID> {
    fun existsByUserIdAndLessonId(userId: UUID, lessonId: UUID): Boolean

    @Query(
        "SELECT COUNT(lp) FROM LessonProgressJpa lp JOIN LessonJpa l ON lp.lessonId = l.id " +
        "WHERE lp.userId = :userId AND l.trackId = :trackId"
    )
    fun countCompletedInTrack(userId: UUID, trackId: UUID): Int

    fun findAllByUserId(userId: UUID): List<LessonProgressJpa>
}
