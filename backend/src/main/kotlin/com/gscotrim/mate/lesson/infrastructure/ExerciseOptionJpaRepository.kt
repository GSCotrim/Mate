package com.gscotrim.mate.lesson.infrastructure

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ExerciseOptionJpaRepository : JpaRepository<ExerciseOptionJpa, UUID> {
    fun findByExerciseIdInOrderByOrderIndexAsc(ids: List<UUID>): List<ExerciseOptionJpa>

    fun deleteByExerciseIdIn(ids: List<UUID>)
}
