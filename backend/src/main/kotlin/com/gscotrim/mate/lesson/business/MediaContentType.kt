package com.gscotrim.mate.lesson.business

enum class MediaContentType(val mimeType: String, val fileExtension: String) {
    SVG("image/svg+xml", "svg"),
    PNG("image/png", "png"),
    JPEG("image/jpeg", "jpg"),
    WEBP("image/webp", "webp");

    companion object {
        fun fromMimeType(mimeType: String): MediaContentType? =
            entries.firstOrNull { it.mimeType == mimeType }
    }
}
