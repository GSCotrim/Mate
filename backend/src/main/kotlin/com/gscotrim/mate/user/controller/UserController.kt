package com.gscotrim.mate.user.controller

import com.gscotrim.mate.user.business.UserService
import com.gscotrim.mate.user.model.AuthTokens
import com.gscotrim.mate.user.model.dto.ChangePasswordRequest
import com.gscotrim.mate.user.model.dto.DeleteAccountRequest
import com.gscotrim.mate.user.model.dto.LoginRequest
import com.gscotrim.mate.user.model.dto.LogoutRequest
import com.gscotrim.mate.user.model.dto.OAuthExchangeRequest
import com.gscotrim.mate.user.model.dto.RefreshRequest
import com.gscotrim.mate.user.model.dto.RegistrationRequest
import com.gscotrim.mate.user.model.dto.TokenResponse
import com.gscotrim.mate.user.model.dto.UpdateProfileRequest
import com.gscotrim.mate.user.model.dto.UserMeResponse
import jakarta.validation.Valid
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@RestController
class UserController(
    private val userService: UserService,
    @param:Value("\${app.auth.password-enabled:false}")
    private val passwordAuthEnabled: Boolean
) {
    companion object {
        const val REGISTER_PATH = "/api/v1/users/register"
        const val LOGIN_PATH = "/api/v1/users/login"
        const val REFRESH_PATH = "/api/v1/users/refresh"
        const val LOGOUT_PATH = "/api/v1/users/logout"
        const val LOGOUT_ALL_PATH = "/api/v1/users/logout-all"
        const val ME_PATH = "/api/v1/users/me"
        const val ME_PASSWORD_PATH = "/api/v1/users/me/password"
        const val OAUTH_GOOGLE_EXCHANGE_PATH = "/api/v1/users/oauth/google/exchange"
    }

    @PostMapping(REGISTER_PATH)
    @ResponseStatus(HttpStatus.CREATED)
    fun registerNewUser(@Valid @RequestBody registrationRequest: RegistrationRequest) {
        requirePasswordAuthEnabled()
        userService.registerNewUser(registrationRequest)
    }

    @PostMapping(LOGIN_PATH)
    @ResponseStatus(HttpStatus.OK)
    fun loginUser(@Valid @RequestBody loginRequest: LoginRequest): TokenResponse {
        requirePasswordAuthEnabled()
        return userService.loginUser(loginRequest).toResponse()
    }

    @PostMapping(REFRESH_PATH)
    @ResponseStatus(HttpStatus.OK)
    fun refresh(@Valid @RequestBody request: RefreshRequest): TokenResponse {
        return userService.refresh(request.refreshToken).toResponse()
    }

    @PostMapping(OAUTH_GOOGLE_EXCHANGE_PATH)
    @ResponseStatus(HttpStatus.OK)
    fun exchangeGoogleAuthorizationCode(@Valid @RequestBody request: OAuthExchangeRequest): TokenResponse {
        return userService.exchangeGoogleAuthorizationCode(request).toResponse()
    }

    @PostMapping(LOGOUT_PATH)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(@Valid @RequestBody request: LogoutRequest) {
        userService.logout(request.refreshToken)
    }

    @PostMapping(LOGOUT_ALL_PATH)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logoutAll(@AuthenticationPrincipal userId: UUID) {
        userService.logoutAll(userId)
    }

    @GetMapping(ME_PATH)
    @ResponseStatus(HttpStatus.OK)
    fun getProfile(@AuthenticationPrincipal userId: UUID): UserMeResponse {
        return userService.getProfile(userId)
    }

    @PatchMapping(ME_PATH)
    @ResponseStatus(HttpStatus.OK)
    fun updateProfile(
        @AuthenticationPrincipal userId: UUID,
        @Valid @RequestBody request: UpdateProfileRequest
    ): UserMeResponse {
        return userService.updateName(userId, request.name)
    }

    @PatchMapping(ME_PASSWORD_PATH)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun changePassword(
        @AuthenticationPrincipal userId: UUID,
        @Valid @RequestBody request: ChangePasswordRequest
    ) {
        requirePasswordAuthEnabled()
        userService.changePassword(userId, request)
    }

    @DeleteMapping(ME_PATH)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteAccount(
        @AuthenticationPrincipal userId: UUID,
        @RequestBody(required = false) request: DeleteAccountRequest?
    ) {
        userService.deleteAccount(userId, request ?: DeleteAccountRequest())
    }

    private fun requirePasswordAuthEnabled() {
        if (!passwordAuthEnabled) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND)
        }
    }
}

private fun AuthTokens.toResponse() = TokenResponse(accessToken, refreshToken)