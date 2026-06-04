package com.gscotrim.mate.lesson.infrastructure

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ExerciseJpaRepository : JpaRepository<ExerciseJpa, UUID> {
    fun findByIdIn(ids: List<UUID>): List<ExerciseJpa>
}
