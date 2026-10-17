package com.gscotrim.mate.progress.infrastructure

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface LessonPositionJpaRepository : JpaRepository<LessonPositionJpa, LessonPositionJpaId> {
    fun findByUserIdAndLessonId(userId: UUID, lessonId: UUID): LessonPositionJpa?

    fun findFirstByUserIdOrderByUpdatedAtDesc(userId: UUID): LessonPositionJpa?

    fun findByUserIdAndLessonIdIn(userId: UUID, lessonIds: Collection<UUID>): List<LessonPositionJpa>
}
