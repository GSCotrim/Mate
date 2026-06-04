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

    override fun findSummariesByTrackOrdered(trackId: UUID): List<Lesson> =
        lessonJpaRepository.findAllByTrackIdOrderByOrderIndexAsc(trackId).map { it.toLesson() }

    override fun existsById(id: UUID): Boolean =
        lessonJpaRepository.existsById(id)

    override fun countByTrackId(trackId: UUID): Int =
        lessonJpaRepository.countByTrackId(trackId)

    override fun findFullLesson(lessonId: UUID): FullLesson? {
        val lesson = lessonJpaRepository.findById(lessonId).orElse(null) ?: return null
        val blocks = lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAsc(lessonId)
        val exerciseIds = blocks.mapNotNull { it.exerciseId }
        val exercises = if (exerciseIds.isEmpty()) emptyList() else exerciseJpaRepository.findByIdIn(exerciseIds)
        val optionsByExercise = if (exerciseIds.isEmpty()) emptyMap()
            else exerciseOptionJpaRepository.findByExerciseIdInOrderByOrderIndexAsc(exerciseIds)
                .groupBy { it.exerciseId }
        val exercisesById = exercises.associateBy { it.id }
        return assembleFullLesson(lesson, blocks, exercisesById, optionsByExercise)
    }
}
