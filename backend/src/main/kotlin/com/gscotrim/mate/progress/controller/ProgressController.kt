package com.gscotrim.mate.progress.controller

import com.gscotrim.mate.progress.business.ProgressService
import com.gscotrim.mate.progress.model.dto.StreakResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
class ProgressController(
    private val progressService: ProgressService,
    @param:Value("\${app.features.streaks-enabled:true}")
    private val streaksEnabled: Boolean
) {

    @PostMapping("/lessons/{lessonId}/complete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun complete(
        @AuthenticationPrincipal userId: UUID,
        @PathVariable lessonId: UUID
    ) = progressService.complete(userId, lessonId)

    @GetMapping("/tracks/{trackId}/progress")
    fun getTrackProgress(
        @AuthenticationPrincipal userId: UUID,
        @PathVariable trackId: UUID
    ) = progressService.getTrackProgress(userId, trackId)

    @GetMapping("/me/streak")
    fun getStreak(@AuthenticationPrincipal userId: UUID): StreakResponse {
        if (!streaksEnabled) throw ResponseStatusException(HttpStatus.NOT_FOUND)
        return progressService.getStreak(userId)
    }
}
