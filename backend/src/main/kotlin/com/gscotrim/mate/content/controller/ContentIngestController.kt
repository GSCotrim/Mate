package com.gscotrim.mate.content.controller

import com.gscotrim.mate.content.business.ContentIngestService
import com.gscotrim.mate.content.model.dto.ContentIngestRequest
import com.gscotrim.mate.content.model.dto.ContentIngestResponse
import com.gscotrim.mate.content.model.dto.toResponse
import com.gscotrim.mate.shared.exceptions.InvalidContentVersionException
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

@RestController
class ContentIngestController(
    private val contentIngestService: ContentIngestService
) {

    @PostMapping(INGEST_PATH)
    fun ingest(
        @RequestBody
        request: ContentIngestRequest
    ): ContentIngestResponse {
        if (!VERSION_PATTERN.matches(request.version)) {
            throw InvalidContentVersionException("version must match ${VERSION_PATTERN.pattern}")
        }
        return contentIngestService.ingest(request.version, request.releaseRef).toResponse()
    }

    companion object {
        const val INGEST_PATH = "/api/v1/content/ingest"
        private val VERSION_PATTERN = Regex("^content-v\\d+$")
    }
}
