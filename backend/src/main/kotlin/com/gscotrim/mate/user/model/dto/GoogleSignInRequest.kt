package com.gscotrim.mate.user.model.dto

import jakarta.validation.constraints.NotBlank

data class GoogleSignInRequest(
    @field:NotBlank
    val idToken: String
)
