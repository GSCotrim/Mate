package com.gscotrim.mate.progress.infrastructure

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface LessonProgressJpaRepository : JpaRepository<LessonProgressJpa, UUID> {
    fun existsByUserIdAndLessonId(userId: UUID, lessonId: UUID): Boolean

    @Query(
        "SELECT COUNT(lp) FROM LessonProgressJpa lp JOIN LessonJpa l ON lp.lessonId = l.id " +
        "WHERE lp.userId = :userId AND l.trackId = :trackId"
    )
    fun countCompletedInTrack(userId: UUID, trackId: UUID): Int

    fun findAllByUserId(userId: UUID): List<LessonProgressJpa>

    @Query("""
        SELECT l.trackId AS trackId, COUNT(lp) AS count
        FROM LessonProgressJpa lp JOIN LessonJpa l ON lp.lessonId = l.id
        WHERE lp.userId = :userId AND l.trackId IN :trackIds
        GROUP BY l.trackId
    """)
    fun countCompletedByTrackIds(
        @Param("userId") userId: UUID,
        @Param("trackIds") trackIds: Collection<UUID>
    ): List<LessonProgressTrackCount>

    @Query(
        """
        SELECT lessonProgress.lessonId
        FROM LessonProgressJpa lessonProgress JOIN LessonJpa lesson ON lessonProgress.lessonId = lesson.id
        WHERE lessonProgress.userId = :userId AND lesson.trackId = :trackId
        """
    )
    fun findCompletedLessonIdsInTrack(
        @Param("userId") userId: UUID,
        @Param("trackId") trackId: UUID
    ): List<UUID>
}
