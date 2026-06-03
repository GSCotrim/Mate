package com.gscotrim.mate.user.model.dto

data class DeleteAccountRequest(
    val currentPassword: String? = null,
)