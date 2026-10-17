package com.gscotrim.mate.progress.infrastructure

import com.gscotrim.mate.progress.model.StoredLessonPosition
import com.gscotrim.mate.progress.repository.LessonPositionRepository
import org.springframework.stereotype.Repository
import java.time.Clock
import java.time.Instant
import java.util.UUID

@Repository
class LessonPositionRepositoryImpl(
    private val lessonPositionJpaRepository: LessonPositionJpaRepository,
    private val clock: Clock
) : LessonPositionRepository {

    override fun find(userId: UUID, lessonId: UUID): StoredLessonPosition? =
        lessonPositionJpaRepository.findByUserIdAndLessonId(userId, lessonId)?.toDomain()

    override fun findMostRecentLessonId(userId: UUID): UUID? =
        lessonPositionJpaRepository.findFirstByUserIdOrderByUpdatedAtDesc(userId)?.lessonId

    override fun upsert(userId: UUID, lessonId: UUID, blockId: UUID) {
        lessonPositionJpaRepository.save(
            LessonPositionJpa(userId, lessonId, blockId, Instant.now(clock))
        )
    }

    override fun findAllInLessons(userId: UUID, lessonIds: Collection<UUID>): Map<UUID, StoredLessonPosition> {
        if (lessonIds.isEmpty()) return emptyMap()
        return lessonPositionJpaRepository.findByUserIdAndLessonIdIn(userId, lessonIds)
            .associate { it.lessonId to it.toDomain() }
    }
}
