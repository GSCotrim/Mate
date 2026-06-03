package com.gscotrim.mate.user.model

import java.util.UUID

data class ExternalAccount(
    val userId: UUID,
    val provider: Provider,
    val subjectId: String,
)
