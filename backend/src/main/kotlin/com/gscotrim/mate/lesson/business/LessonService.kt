package com.gscotrim.mate.lesson.business

import com.gscotrim.mate.lesson.model.FullLesson
import com.gscotrim.mate.lesson.repository.LessonRepository
import com.gscotrim.mate.shared.exceptions.LessonNotFoundException
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class LessonService(private val lessonRepository: LessonRepository) {
    fun getLesson(id: UUID): FullLesson = lessonRepository.findFullLesson(id) ?: throw LessonNotFoundException(id)
}
