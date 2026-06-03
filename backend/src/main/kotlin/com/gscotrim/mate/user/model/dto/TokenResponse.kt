package com.gscotrim.mate.user.model.dto

data class TokenResponse(
    val accessToken: String,
    val refreshToken: String,
)