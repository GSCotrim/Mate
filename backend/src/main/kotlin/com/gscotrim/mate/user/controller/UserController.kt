package com.gscotrim.mate.user.controller

import com.gscotrim.mate.user.business.UserService
import com.gscotrim.mate.user.model.AuthTokens
import com.gscotrim.mate.user.model.ChangePasswordRequest
import com.gscotrim.mate.user.model.DeleteAccountRequest
import com.gscotrim.mate.user.model.LoginRequest
import com.gscotrim.mate.user.model.LogoutRequest
import com.gscotrim.mate.user.model.RefreshRequest
import com.gscotrim.mate.user.model.RegistrationRequest
import com.gscotrim.mate.user.model.TokenResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
class UserController(
    private val userService: UserService
) {
    companion object {
        const val REGISTER_PATH = "/api/v1/users/register"
        const val LOGIN_PATH = "/api/v1/users/login"
        const val REFRESH_PATH = "/api/v1/users/refresh"
        const val LOGOUT_PATH = "/api/v1/users/logout"
        const val LOGOUT_ALL_PATH = "/api/v1/users/logout-all"
        const val ME_PATH = "/api/v1/users/me"
        const val ME_PASSWORD_PATH = "/api/v1/users/me/password"
    }

    @PostMapping(REGISTER_PATH)
    @ResponseStatus(HttpStatus.CREATED)
    fun registerNewUser(@Valid @RequestBody registrationRequest: RegistrationRequest) {
        userService.registerNewUser(registrationRequest)
    }

    @PostMapping(LOGIN_PATH)
    @ResponseStatus(HttpStatus.OK)
    fun loginUser(@Valid @RequestBody loginRequest: LoginRequest): TokenResponse {
        return userService.loginUser(loginRequest).toResponse()
    }

    @PostMapping(REFRESH_PATH)
    @ResponseStatus(HttpStatus.OK)
    fun refresh(@Valid @RequestBody request: RefreshRequest): TokenResponse {
        return userService.refresh(request.refreshToken).toResponse()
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

    @PatchMapping(ME_PASSWORD_PATH)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun changePassword(
        @AuthenticationPrincipal userId: UUID,
        @Valid @RequestBody request: ChangePasswordRequest,
    ) {
        userService.changePassword(userId, request)
    }

    @DeleteMapping(ME_PATH)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteAccount(
        @AuthenticationPrincipal userId: UUID,
        @RequestBody(required = false) request: DeleteAccountRequest?,
    ) {
        userService.deleteAccount(userId, request ?: DeleteAccountRequest())
    }
}

private fun AuthTokens.toResponse() = TokenResponse(accessToken, refreshToken)