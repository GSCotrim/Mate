package com.gscotrim.mate.lesson.infrastructure

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface LessonJpaRepository : JpaRepository<LessonJpa, UUID> {
    fun findAllByTrackIdOrderByOrderIndexAsc(trackId: UUID): List<LessonJpa>

    fun countByTrackId(trackId: UUID): Int
}
