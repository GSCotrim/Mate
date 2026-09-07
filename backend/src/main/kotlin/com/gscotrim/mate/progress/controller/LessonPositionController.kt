package com.gscotrim.mate.progress.controller

import com.gscotrim.mate.progress.business.LessonPositionService
import com.gscotrim.mate.progress.model.dto.LessonPositionResponse
import com.gscotrim.mate.progress.model.dto.PositionUpdateRequest
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
class LessonPositionController(
    private val lessonPositionService: LessonPositionService
) {

    @PutMapping("/lessons/{lessonId}/position")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun updatePosition(
        @AuthenticationPrincipal userId: UUID,
        @PathVariable lessonId: UUID,
        @RequestBody request: PositionUpdateRequest
    ) = lessonPositionService.recordReached(userId, lessonId, request.blockId)

    @GetMapping("/lessons/{lessonId}/position")
    fun getPosition(
        @AuthenticationPrincipal userId: UUID,
        @PathVariable lessonId: UUID
    ): LessonPositionResponse = lessonPositionService.getPosition(userId, lessonId)
}
