package com.gscotrim.mate.user.controller

import com.gscotrim.mate.user.business.UserService
import com.gscotrim.mate.user.model.dto.TokenResponse
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Profile
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@Profile("dev")
@ConditionalOnProperty("app.auth.dev-login-enabled", havingValue = "true")
class DevLoginController(
    private val userService: UserService
) {
    companion object {
        const val DEV_LOGIN_PATH = "/api/v1/dev/login"
        private const val DEV_EMAIL = "dev@mate.local"
        private const val DEV_NAME = "Dev User"
    }

    @PostMapping(DEV_LOGIN_PATH)
    @ResponseStatus(HttpStatus.OK)
    fun devLogin(): TokenResponse {
        val userId = userService.findOrCreateDevUser(DEV_EMAIL, DEV_NAME)
        val tokens = userService.issueTokens(userId)
        return TokenResponse(tokens.accessToken, tokens.refreshToken)
    }
}
