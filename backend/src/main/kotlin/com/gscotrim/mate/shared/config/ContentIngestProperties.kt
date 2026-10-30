package com.gscotrim.mate.shared.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.content.ingest")
data class ContentIngestProperties(
    val secret: String,
    val githubOwner: String,
    val githubRepo: String,
    val maxCompressedBytes: Long
)
