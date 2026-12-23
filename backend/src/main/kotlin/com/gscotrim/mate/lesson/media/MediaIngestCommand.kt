package com.gscotrim.mate.lesson.media

import java.io.PrintStream
import java.net.URI
import java.net.URISyntaxException
import java.net.http.HttpClient
import java.nio.file.Path

class MediaIngestCommand(
    private val environment: Map<String, String>,
    private val errorStream: PrintStream,
    private val httpClient: HttpClient
) {

    fun run(arguments: Array<String>): Int {
        if (arguments.size != EXPECTED_ARGUMENT_COUNT) {
            return refuse(USAGE)
        }
        val backendBaseUrl = arguments[BACKEND_BASE_URL_INDEX].removeSuffix(PATH_SEPARATOR)
        val baseUrlRefusal = refusalFor(backendBaseUrl)
        if (baseUrlRefusal != null) {
            return refuse(baseUrlRefusal)
        }
        val operatorSecret = environment[OPERATOR_SECRET_VARIABLE]?.trim()
        if (operatorSecret.isNullOrEmpty()) {
            return refuse(OPERATOR_SECRET_REQUIRED)
        }
        if (!operatorSecret.all(::isVisibleAscii)) {
            return refuse(OPERATOR_SECRET_NOT_VISIBLE_ASCII)
        }
        MediaIngestCli(backendBaseUrl, operatorSecret, httpClient)
            .ingest(Path.of(arguments[FILE_PATH_INDEX]), arguments[ALT_TEXT_INDEX])
        return EXIT_SUCCESS
    }

    private fun refuse(message: String): Int {
        errorStream.println(message)
        return EXIT_FAILURE
    }

    private fun isVisibleAscii(character: Char): Boolean =
        character in FIRST_VISIBLE_ASCII_CHARACTER..LAST_VISIBLE_ASCII_CHARACTER

    private fun refusalFor(backendBaseUrl: String): String? {
        val uri = parse(backendBaseUrl)
        val scheme = uri?.scheme
        val host = uri?.host
        return when {
            scheme == null || host == null -> INVALID_BASE_URL
            scheme.equals(SECURE_SCHEME, ignoreCase = true) -> null
            !scheme.equals(PLAIN_SCHEME, ignoreCase = true) -> INVALID_BASE_URL
            host.lowercase() in PLAIN_HTTP_ALLOWED_HOSTS -> null
            else -> "$PLAIN_HTTP_REFUSAL_PREFIX$host"
        }
    }

    private fun parse(backendBaseUrl: String): URI? =
        try {
            URI(backendBaseUrl)
        } catch (exception: URISyntaxException) {
            null
        }

    companion object {
        private const val EXPECTED_ARGUMENT_COUNT = 3
        private const val BACKEND_BASE_URL_INDEX = 0
        private const val FILE_PATH_INDEX = 1
        private const val ALT_TEXT_INDEX = 2
        private const val EXIT_SUCCESS = 0
        private const val EXIT_FAILURE = 1
        private const val OPERATOR_SECRET_VARIABLE = "MEDIA_OPERATOR_SECRET"
        private const val FIRST_VISIBLE_ASCII_CHARACTER = '\u0021'
        private const val LAST_VISIBLE_ASCII_CHARACTER = '\u007E'
        private const val SECURE_SCHEME = "https"
        private const val PLAIN_SCHEME = "http"
        private const val PATH_SEPARATOR = "/"
        private const val USAGE = "Usage: MediaIngestCli <backendBaseUrl> <filePath> <altText>"
        private const val INVALID_BASE_URL = "Invalid backend base URL"
        private const val PLAIN_HTTP_REFUSAL_PREFIX = "Refusing to send the operator secret over plain HTTP to "
        private const val OPERATOR_SECRET_REQUIRED = "$OPERATOR_SECRET_VARIABLE environment variable is required"
        private const val OPERATOR_SECRET_NOT_VISIBLE_ASCII =
            "$OPERATOR_SECRET_VARIABLE must contain only visible ASCII characters"
        private val PLAIN_HTTP_ALLOWED_HOSTS = setOf("localhost", "127.0.0.1")
    }
}
