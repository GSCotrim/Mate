package com.gscotrim.mate.user.model

import java.util.UUID

data class ExternalAccount(
    val userId: UUID,
    val provider: String,
    val subjectId: String,
)