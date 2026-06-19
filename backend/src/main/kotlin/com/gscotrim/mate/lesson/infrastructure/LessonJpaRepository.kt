package com.gscotrim.mate.lesson.infrastructure

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface LessonJpaRepository : JpaRepository<LessonJpa, UUID> {
    fun findAllByTrackIdOrderByOrderIndexAsc(trackId: UUID): List<LessonJpa>

    fun countByTrackId(trackId: UUID): Int

    @Query("""
        SELECT lesson.trackId AS trackId, COUNT(lesson) AS count
        FROM LessonJpa lesson
        WHERE lesson.trackId IN :trackIds
        GROUP BY lesson.trackId
    """)
    fun countLessonsByTrackIds(@Param("trackIds") trackIds: Collection<UUID>): List<LessonTrackCount>
}
