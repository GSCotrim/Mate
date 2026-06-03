package com.gscotrim.mate.user.model.dto

import com.gscotrim.mate.user.model.Platform
import jakarta.validation.constraints.NotBlank

data class OAuthExchangeRequest(
    @field:NotBlank
    val code: String,
    @field:NotBlank
    val codeVerifier: String,
    val platform: Platform,
)