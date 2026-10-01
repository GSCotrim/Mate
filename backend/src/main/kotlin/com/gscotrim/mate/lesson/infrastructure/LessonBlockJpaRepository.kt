package com.gscotrim.mate.lesson.infrastructure

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface LessonBlockJpaRepository : JpaRepository<LessonBlockJpa, UUID> {
    fun findByLessonIdOrderByOrderIndexAscIdAsc(lessonId: UUID): List<LessonBlockJpa>

    fun deleteByLessonId(lessonId: UUID)

    @Query(
        """
        SELECT block.lessonId AS lessonId, block.type AS type, COUNT(block) AS count
        FROM LessonBlockJpa block
        WHERE block.lessonId IN :lessonIds
        GROUP BY block.lessonId, block.type
        """
    )
    fun countBlocksByTypeForLessons(@Param("lessonIds") lessonIds: Collection<UUID>): List<LessonBlockTypeCount>

    @Query(
        """
        SELECT block.lessonId AS lessonId, block.id AS blockId
        FROM LessonBlockJpa block JOIN LessonJpa lesson ON block.lessonId = lesson.id
        WHERE lesson.trackId = :trackId
        ORDER BY block.orderIndex ASC, block.id ASC
        """
    )
    fun findBlockIdsByTrackOrderedByOrderIndex(@Param("trackId") trackId: UUID): List<LessonBlockIdRow>
}
