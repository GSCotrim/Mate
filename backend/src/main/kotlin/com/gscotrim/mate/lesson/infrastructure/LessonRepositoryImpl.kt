package com.gscotrim.mate.lesson.infrastructure

import com.gscotrim.mate.lesson.model.FullLesson
import com.gscotrim.mate.lesson.model.Lesson
import com.gscotrim.mate.lesson.repository.LessonRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class LessonRepositoryImpl(
    private val lessonJpaRepository: LessonJpaRepository,
    private val lessonBlockJpaRepository: LessonBlockJpaRepository,
    private val exerciseJpaRepository: ExerciseJpaRepository,
    private val exerciseOptionJpaRepository: ExerciseOptionJpaRepository
) : LessonRepository {

    override fun findSummariesByTrackOrdered(trackId: UUID): List<Lesson> {
        val lessonJpas = lessonJpaRepository.findAllByTrackIdOrderByOrderIndexAsc(trackId)
        if (lessonJpas.isEmpty()) return emptyList()
        val blockCountsByLessonId = lessonBlockJpaRepository
            .countBlocksByTypeForLessons(lessonJpas.map { it.id })
            .toBlockCountsByLessonId()
        return lessonJpas.map { lessonJpa ->
            val blockCounts = blockCountsByLessonId[lessonJpa.id] ?: LessonBlockCounts(0, 0)
            lessonJpa.toLesson().copy(
                exerciseCount = blockCounts.exerciseCount,
                estimatedMinutes = blockCounts.toEstimatedMinutes()
            )
        }
    }

    override fun findSummaryById(lessonId: UUID): Lesson? =
        lessonJpaRepository.findById(lessonId).orElse(null)?.toLesson()

    override fun existsById(id: UUID): Boolean =
        lessonJpaRepository.existsById(id)

    override fun countByTrackId(trackId: UUID): Int =
        lessonJpaRepository.countByTrackId(trackId)

    override fun totalLessonsByTrackIds(trackIds: Collection<UUID>): Map<UUID, Int> {
        if (trackIds.isEmpty()) return emptyMap()
        return lessonJpaRepository.countLessonsByTrackIds(trackIds).associate { it.trackId to it.count.toInt() }
    }

    override fun findOrderedBlockIdsByTrack(trackId: UUID): Map<UUID, List<UUID>> =
        lessonBlockJpaRepository.findBlockIdsByTrackOrderedByOrderIndex(trackId)
            .groupBy({ it.lessonId }, { it.blockId })

    override fun findFullLesson(lessonId: UUID): FullLesson? {
        val lesson = lessonJpaRepository.findById(lessonId).orElse(null) ?: return null
        val blocks = lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId)
        val exerciseIds = blocks.mapNotNull { it.exerciseId }
        val exercises = if (exerciseIds.isEmpty()) emptyList() else exerciseJpaRepository.findByIdIn(exerciseIds)
        val optionsByExercise = if (exerciseIds.isEmpty()) emptyMap()
            else exerciseOptionJpaRepository.findByExerciseIdInOrderByOrderIndexAsc(exerciseIds)
                .groupBy { it.exerciseId }
        val exercisesById = exercises.associateBy { it.id }
        return assembleFullLesson(lesson, blocks, exercisesById, optionsByExercise)
    }
}
