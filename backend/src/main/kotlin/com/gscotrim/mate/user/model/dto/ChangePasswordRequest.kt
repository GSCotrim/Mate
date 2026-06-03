package com.gscotrim.mate.user.model.dto

import com.gscotrim.mate.shared.validation.ValidPassword
import jakarta.validation.constraints.NotBlank

data class ChangePasswordRequest(
    @field:NotBlank
    val currentPassword: String,
    @field:ValidPassword
    val newPassword: String,
)