package com.gscotrim.mate.lesson.media

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import kotlin.system.exitProcess

class MediaIngestCli(
    private val backendBaseUrl: String,
    private val operatorSecret: String,
    private val httpClient: HttpClient = HttpClient.newHttpClient(),
    private val objectMapper: ObjectMapper = ObjectMapper().registerKotlinModule(),
    private val svgSanitizer: SvgSanitizer = SvgSanitizer()
) {

    fun ingest(filePath: Path, altText: String) {
        val mediaContentType = contentTypeForExtension(filePath)
        val bytes = readBytes(filePath, mediaContentType)
        val checksum = sha256Hex(bytes)

        val mintResponse = postMint(mediaContentType, bytes.size.toLong(), checksum, altText)
        val key = mintResponse.key

        if (mintResponse.uploadUrl != null) {
            uploadBytes(URI.create(mintResponse.uploadUrl), bytes, mediaContentType)
            postConfirm(mintResponse.id)
        }

        println("$MEDIA_TOKEN_PREFIX$key")
        println("alt: $altText")
    }

    private fun readBytes(filePath: Path, contentType: String): ByteArray {
        val rawBytes = Files.readAllBytes(filePath)
        return if (contentType == SVG_CONTENT_TYPE) {
            svgSanitizer.sanitize(rawBytes.toString(Charsets.UTF_8)).toByteArray(Charsets.UTF_8)
        } else {
            rawBytes
        }
    }

    private fun contentTypeForExtension(filePath: Path): String {
        val extension = filePath.fileName.toString().substringAfterLast('.', "").lowercase()
        return EXTENSION_TO_CONTENT_TYPE[extension]
            ?: throw IllegalArgumentException("Unsupported file extension: '$extension'")
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance(SHA_256_ALGORITHM)
            .digest(bytes)
            .joinToString("") { byte -> "%02x".format(byte) }

    private fun postMint(contentType: String, byteSize: Long, checksum: String, altText: String): MintResult {
        val payload = objectMapper.writeValueAsString(
            mapOf(
                "contentType" to contentType,
                "byteSize" to byteSize,
                "checksum" to checksum,
                "altText" to altText,
                "width" to null,
                "height" to null
            )
        )
        val request = authorizedRequestBuilder("$backendBaseUrl$MINT_PATH")
            .header(CONTENT_TYPE_HEADER, JSON_CONTENT_TYPE)
            .POST(HttpRequest.BodyPublishers.ofString(payload))
            .build()
        val response = sendToBackend(request)
        return objectMapper.readValue(response.body(), MintResult::class.java)
    }

    private fun uploadBytes(uploadUrl: URI, bytes: ByteArray, contentType: String) {
        val request = HttpRequest.newBuilder(uploadUrl)
            .header(CONTENT_TYPE_HEADER, contentType)
            .PUT(HttpRequest.BodyPublishers.ofByteArray(bytes))
            .build()
        sendToStorage(request)
    }

    private fun postConfirm(mediaAssetId: String) {
        val request = authorizedRequestBuilder("$backendBaseUrl$MINT_PATH/$mediaAssetId/confirm")
            .POST(HttpRequest.BodyPublishers.noBody())
            .build()
        sendToBackend(request)
    }

    private fun authorizedRequestBuilder(url: String): HttpRequest.Builder =
        HttpRequest.newBuilder(URI.create(url))
            .header(OPERATOR_KEY_HEADER, operatorSecret)

    private fun sendToBackend(request: HttpRequest): HttpResponse<String> {
        val response = exchange(request)
        if (response.statusCode() in OPERATOR_REFUSAL_STATUSES) {
            throw IllegalStateException("${failureMessage(response)}\n$OPERATOR_KEY_HINT")
        }
        return requireSuccess(response)
    }

    private fun sendToStorage(request: HttpRequest): HttpResponse<String> = requireSuccess(exchange(request))

    private fun exchange(request: HttpRequest): HttpResponse<String> =
        httpClient.send(request, HttpResponse.BodyHandlers.ofString())

    private fun requireSuccess(response: HttpResponse<String>): HttpResponse<String> {
        if (response.statusCode() !in SUCCESS_STATUS_RANGE) {
            throw IllegalStateException(failureMessage(response))
        }
        return response
    }

    private fun failureMessage(response: HttpResponse<String>): String =
        "Request to ${response.uri()} failed: ${response.statusCode()} ${response.body()}"

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class MintResult(
        val id: String,
        val key: String,
        val status: String,
        val uploadUrl: String?
    )

    companion object {
        const val MEDIA_TOKEN_PREFIX = "mate-media:"
        private const val MINT_PATH = "/api/v1/media"
        private const val SVG_CONTENT_TYPE = "image/svg+xml"
        private const val SHA_256_ALGORITHM = "SHA-256"
        private const val CONTENT_TYPE_HEADER = "Content-Type"
        private const val OPERATOR_KEY_HEADER = "X-API-Key"
        private const val JSON_CONTENT_TYPE = "application/json"
        private const val UNAUTHORIZED_STATUS = 401
        private const val FORBIDDEN_STATUS = 403
        private const val OPERATOR_KEY_HINT =
            "the operator key is missing or wrong, here or on the server, or the backend is not running the " +
                "version with operator authorization; check MEDIA_OPERATOR_SECRET on both sides, the deployed " +
                "version and the logs"
        private val OPERATOR_REFUSAL_STATUSES = setOf(UNAUTHORIZED_STATUS, FORBIDDEN_STATUS)
        private val SUCCESS_STATUS_RANGE = 200..299
        private val EXTENSION_TO_CONTENT_TYPE = mapOf(
            "svg" to "image/svg+xml",
            "png" to "image/png",
            "jpg" to "image/jpeg",
            "jpeg" to "image/jpeg",
            "webp" to "image/webp"
        )
    }
}

fun main(commandLineArguments: Array<String>) {
    exitProcess(MediaIngestCommand(System.getenv(), System.err, HttpClient.newHttpClient()).run(commandLineArguments))
}
