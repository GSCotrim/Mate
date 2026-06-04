package com.gscotrim.mate.lesson.infrastructure

import com.gscotrim.mate.lesson.model.Exercise
import com.gscotrim.mate.lesson.repository.ExerciseRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class ExerciseRepositoryImpl(
    private val exerciseJpaRepository: ExerciseJpaRepository,
    private val exerciseOptionJpaRepository: ExerciseOptionJpaRepository
) : ExerciseRepository {

    override fun findById(id: UUID): Exercise? {
        val exerciseJpa = exerciseJpaRepository.findById(id).orElse(null) ?: return null
        val options = exerciseOptionJpaRepository.findByExerciseIdInOrderByOrderIndexAsc(listOf(id))
        return exerciseJpa.toExercise(options)
    }
}
