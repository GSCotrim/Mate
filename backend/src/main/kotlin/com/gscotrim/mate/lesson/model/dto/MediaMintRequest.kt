package com.gscotrim.mate.lesson.model.dto

data class MediaMintRequest(
    val contentType: String,
    val byteSize: Long,
    val checksum: String,
    val altText: String,
    val width: Int?,
    val height: Int?
)
