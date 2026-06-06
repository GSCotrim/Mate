package com.gscotrim.mate.shared.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.media")
data class MediaProperties(
    val bucket: String,
    val endpoint: String,
    val region: String,
    val accessKey: String,
    val secretKey: String,
    val forcePathStyle: Boolean,
    val presignGetTtlSeconds: Long,
    val presignPutTtlSeconds: Long,
    val maxUploadBytes: Long
)
