package com.gscotrim.mate.user.controller

import com.gscotrim.mate.user.business.UserService
import com.gscotrim.mate.user.model.LoginRequest
import com.gscotrim.mate.user.model.LoginResponse
import com.gscotrim.mate.user.model.RegistrationRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
class UserController(
    private val userService: UserService
) {
    companion object {
        const val REGISTER_PATH = "/api/v1/users/register"
        const val LOGIN_PATH = "/api/v1/users/login"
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
}