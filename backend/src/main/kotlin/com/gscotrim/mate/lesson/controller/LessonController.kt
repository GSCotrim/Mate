package com.gscotrim.mate.lesson.controller

import com.gscotrim.mate.lesson.business.LessonService
import com.gscotrim.mate.lesson.business.MediaUrlResolver
import com.gscotrim.mate.lesson.model.dto.LessonResponse
import com.gscotrim.mate.lesson.model.dto.toResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
class LessonController(
    private val service: LessonService,
    private val mediaUrlResolver: MediaUrlResolver
) {

    companion object {
        const val LESSON_PATH = "/api/v1/lessons/{lessonId}"
    }

    @GetMapping(LESSON_PATH)
    fun getLesson(@PathVariable lessonId: UUID): LessonResponse {
        val fullLesson = service.getLesson(lessonId)
        return fullLesson.toResponse(mediaUrlResolver.resolve(fullLesson))
    }
}
