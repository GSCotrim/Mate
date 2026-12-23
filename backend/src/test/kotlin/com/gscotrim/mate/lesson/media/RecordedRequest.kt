package com.gscotrim.mate.lesson.media

class RecordedRequest(
    val method: String,
    val uri: String,
    private val headers: Map<String, List<String>>,
    val body: ByteArray
) {
    fun header(name: String): String? =
        headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.firstOrNull()
}
