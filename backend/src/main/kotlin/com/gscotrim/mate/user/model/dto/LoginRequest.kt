package com.gscotrim.mate.user.model.dto

import com.gscotrim.mate.user.model.dto.UserValidationLimits.EMAIL_MAX_LENGTH
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class LoginRequest(
    @field:Email
    @field:NotBlank
    @field:Size(max = EMAIL_MAX_LENGTH)
    @field:Pattern(regexp = ".+@.+\\..+", message = "must contain a top-level domain")
    val email: String,
    @field:NotBlank
    val password: String
)