package com.gscotrim.mate.progress.infrastructure

import com.gscotrim.mate.progress.repository.ProgressRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Repository
import java.time.Clock
import java.time.Instant
import java.util.UUID

@Repository
class ProgressRepositoryImpl(
    private val lessonProgressJpaRepository: LessonProgressJpaRepository,
    private val clock: Clock
) : ProgressRepository {

    override fun recordCompletion(userId: UUID, lessonId: UUID) {
        if (lessonProgressJpaRepository.existsByUserIdAndLessonId(userId, lessonId)) return
        try {
            lessonProgressJpaRepository.saveAndFlush(
                LessonProgressJpa(UUID.randomUUID(), userId, lessonId, Instant.now(clock))
            )
        } catch (exception: DataIntegrityViolationException) {
            if (!lessonProgressJpaRepository.existsByUserIdAndLessonId(userId, lessonId)) throw exception
        }
    }

    override fun countCompletedInTrack(userId: UUID, trackId: UUID): Int =
        lessonProgressJpaRepository.countCompletedInTrack(userId, trackId)

    override fun completionInstants(userId: UUID): List<Instant> =
        lessonProgressJpaRepository.findAllByUserId(userId).map { it.completedAt }
}
