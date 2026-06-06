package com.gscotrim.mate.lesson.model.dto

import java.net.URI

data class MediaRef(
    val key: String,
    val url: URI,
    val contentType: String,
    val altText: String,
    val width: Int?,
    val height: Int?
)
