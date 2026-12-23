package com.gscotrim.mate.lesson.controller

import com.gscotrim.mate.lesson.business.MediaService
import com.gscotrim.mate.lesson.model.dto.MediaMintRequest
import com.gscotrim.mate.lesson.model.dto.MediaMintResponse
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
class MediaController(private val service: MediaService) {

    companion object {
        const val MINT_PATH = "/api/v1/media"
        const val CONFIRM_PATH = "/api/v1/media/{mediaAssetId}/confirm"
        const val ALL_PATHS_PATTERN = "/api/v1/media/**"
    }

    @PostMapping(MINT_PATH)
    @ResponseStatus(HttpStatus.OK)
    fun mint(@RequestBody request: MediaMintRequest): MediaMintResponse = service.mint(request)

    @PostMapping(CONFIRM_PATH)
    @ResponseStatus(HttpStatus.OK)
    fun confirm(@PathVariable mediaAssetId: UUID): MediaMintResponse = service.confirm(mediaAssetId)
}
