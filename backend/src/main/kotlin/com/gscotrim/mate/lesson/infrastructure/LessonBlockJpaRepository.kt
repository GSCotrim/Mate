package com.gscotrim.mate.lesson.infrastructure

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface LessonBlockJpaRepository : JpaRepository<LessonBlockJpa, UUID> {
    fun findByLessonIdOrderByOrderIndexAsc(lessonId: UUID): List<LessonBlockJpa>

    fun deleteByLessonId(lessonId: UUID)
}
