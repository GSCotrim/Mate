package com.gscotrim.mate.lesson.controller

import com.gscotrim.mate.lesson.business.AnswerService
import com.gscotrim.mate.lesson.model.dto.AnswerRequest
import com.gscotrim.mate.lesson.model.dto.AnswerResultResponse
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
class ExerciseController(private val service: AnswerService) {

    companion object {
        const val ANSWER_PATH = "/api/v1/exercises/{exerciseId}/answer"
    }

    @PostMapping(ANSWER_PATH)
    @ResponseStatus(HttpStatus.OK)
    fun answer(
        @PathVariable exerciseId: UUID,
        @RequestBody request: AnswerRequest
    ): AnswerResultResponse = service.check(exerciseId, request)
}
