package com.gscotrim.mate.shared.health

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
class HealthController {

    @GetMapping(HEALTH_PATH)
    @ResponseStatus(HttpStatus.OK)
    fun health(): Map<String, String> = mapOf("status" to "UP")

    companion object {
        const val HEALTH_PATH = "/health"
    }
}
