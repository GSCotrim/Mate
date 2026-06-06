package com.gscotrim.mate.user.model.dto

import com.gscotrim.mate.user.model.dto.UserValidationLimits.NAME_MAX_LENGTH
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class UpdateProfileRequest(
    @field:NotBlank
    @field:Size(max = NAME_MAX_LENGTH)
    val name: String
)
