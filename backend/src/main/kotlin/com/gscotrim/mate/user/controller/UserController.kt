package com.gscotrim.mate.user.controller

import com.gscotrim.mate.user.business.UserService
import com.gscotrim.mate.user.model.ChangePasswordRequest
import com.gscotrim.mate.user.model.DeleteAccountRequest
import com.gscotrim.mate.user.model.LoginRequest
import com.gscotrim.mate.user.model.LoginResponse
import com.gscotrim.mate.user.model.RegistrationRequest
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
    fun loginUser(@Valid @RequestBody loginRequest: LoginRequest): LoginResponse {
        return LoginResponse(userService.loginUser(loginRequest).value)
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