package com.gscotrim.mate.lesson.media

import java.net.URI
import java.time.Instant

data class PresignedUpload(
    val url: URI,
    val expiresAt: Instant
)
