package com.gscotrim.mate.user.model

data class DeleteAccountRequest(
    val currentPassword: String? = null,
)