package com.gscotrim.mate.user.model

data class ExternalUserInfo(
    val provider: Provider,
    val subjectId: String,
    val email: String,
    val name: String,
)