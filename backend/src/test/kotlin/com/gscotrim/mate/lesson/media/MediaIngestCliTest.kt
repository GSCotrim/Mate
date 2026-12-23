package com.gscotrim.mate.lesson.media

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.gscotrim.mate.shared.security.MediaOperatorAuthorizationManager
import com.gscotrim.mate.shared.security.MediaOperatorSecretFixture
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest

class MediaIngestCliTest {

    private val objectMapper = ObjectMapper().registerKotlinModule()
    private val backendBaseUrl = "http://backend.test"
    private val operatorSecret = MediaOperatorSecretFixture.SECRET

    @Test
    fun `ingests a raster file by minting uploading and confirming`() {
        val payload = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 1, 2, 3, 4)
        val file = tempFile("diagram.png", payload)
        val checksum = sha256Hex(payload)
        val key = "media/$checksum.png"
        val assetId = "11111111-1111-1111-1111-111111111111"
        val uploadUrl = "http://storage.test/put/$key"

        val httpClient = FakeHttpClient { request ->
            when {
                request.method == "POST" && request.uri.endsWith("/api/v1/media") ->
                    200 to mintJson(assetId, key, "PENDING", uploadUrl)
                request.method == "PUT" && request.uri == uploadUrl -> 200 to ""
                request.method == "POST" && request.uri.endsWith("/api/v1/media/$assetId/confirm") ->
                    200 to mintJson(assetId, key, "CONFIRMED", null)
                else -> 404 to "unexpected ${request.method} ${request.uri}"
            }
        }

        val output = ingest(httpClient, file, "a labelled diagram")

        val mint = httpClient.requestFor("POST", "$backendBaseUrl/api/v1/media")
        assertThat(mint.header(MediaOperatorAuthorizationManager.HEADER)).isEqualTo(operatorSecret)
        assertThat(mint.header("Authorization")).isNull()
        assertThat(mint.header("Content-Type")).isEqualTo("application/json")
        val mintBody = objectMapper.readValue(mint.body, Map::class.java)
        assertThat(mintBody["contentType"]).isEqualTo("image/png")
        assertThat(mintBody["byteSize"]).isEqualTo(payload.size)
        assertThat(mintBody["checksum"]).isEqualTo(checksum)
        assertThat(mintBody["altText"]).isEqualTo("a labelled diagram")

        val put = httpClient.requestFor("PUT", uploadUrl)
        assertThat(put.header("Content-Type")).isEqualTo("image/png")
        assertThat(put.header(MediaOperatorAuthorizationManager.HEADER)).isNull()
        assertThat(put.header("Authorization")).isNull()
        assertThat(put.body).isEqualTo(payload)

        val confirm = httpClient.requestFor("POST", "$backendBaseUrl/api/v1/media/$assetId/confirm")
        assertThat(confirm.header(MediaOperatorAuthorizationManager.HEADER)).isEqualTo(operatorSecret)
        assertThat(confirm.header("Authorization")).isNull()

        assertThat(httpClient.recorded.map { it.method to it.uri }).containsExactly(
            "POST" to "$backendBaseUrl/api/v1/media",
            "PUT" to uploadUrl,
            "POST" to "$backendBaseUrl/api/v1/media/$assetId/confirm"
        )
        assertThat(output).contains("mate-media:$key")
        assertThat(output).contains("alt: a labelled diagram")
        assertThat(output).doesNotContain(operatorSecret)
    }

    @Test
    fun `sanitizes svg content before hashing and uploading`() {
        val rawSvg = """<svg xmlns="http://www.w3.org/2000/svg"><script>alert(1)</script><rect/></svg>"""
        val file = tempFile("unsafe.svg", rawSvg.toByteArray(StandardCharsets.UTF_8))
        val sanitized = SvgSanitizer().sanitize(rawSvg).toByteArray(StandardCharsets.UTF_8)
        val checksum = sha256Hex(sanitized)
        val key = "media/$checksum.svg"
        val assetId = "22222222-2222-2222-2222-222222222222"
        val uploadUrl = "http://storage.test/put/$key"

        val httpClient = FakeHttpClient { request ->
            when {
                request.method == "POST" && request.uri.endsWith("/api/v1/media") ->
                    200 to mintJson(assetId, key, "PENDING", uploadUrl)
                request.method == "PUT" -> 200 to ""
                request.method == "POST" && request.uri.endsWith("/confirm") ->
                    200 to mintJson(assetId, key, "CONFIRMED", null)
                else -> 404 to "unexpected"
            }
        }

        ingest(httpClient, file, "vector")

        val put = httpClient.requestFor("PUT", uploadUrl)
        assertThat(String(put.body, StandardCharsets.UTF_8)).doesNotContain("script")
        assertThat(put.body).isEqualTo(sanitized)
        val mintBody = objectMapper.readValue(
            httpClient.requestFor("POST", "$backendBaseUrl/api/v1/media").body,
            Map::class.java
        )
        assertThat(mintBody["checksum"]).isEqualTo(checksum)
        assertThat(mintBody["byteSize"]).isEqualTo(sanitized.size)
    }

    @Test
    fun `skips upload and confirm when the asset already exists`() {
        val payload = byteArrayOf(1, 2, 3, 4, 5)
        val file = tempFile("existing.png", payload)
        val key = "media/${sha256Hex(payload)}.png"
        val assetId = "33333333-3333-3333-3333-333333333333"

        val httpClient = FakeHttpClient { request ->
            when {
                request.method == "POST" && request.uri.endsWith("/api/v1/media") ->
                    200 to mintJson(assetId, key, "CONFIRMED", null)
                else -> 500 to "should not be called"
            }
        }

        val output = ingest(httpClient, file, "already there")

        assertThat(httpClient.recorded.map { it.method }).containsExactly("POST")
        assertThat(output).contains("mate-media:$key")
    }

    @Test
    fun `rejects an unsupported file extension`() {
        val file = tempFile("notes.txt", "hello".toByteArray())
        val httpClient = FakeHttpClient { _ -> 200 to "" }

        assertThatThrownBy { ingest(httpClient, file, "alt") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("txt")
        assertThat(httpClient.recorded).isEmpty()
    }

    @Test
    fun `fails when the backend returns a non success status`() {
        val payload = byteArrayOf(9, 8, 7)
        val file = tempFile("broken.png", payload)
        val httpClient = FakeHttpClient { _ -> 500 to "boom" }

        assertThatThrownBy { ingest(httpClient, file, "alt") }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("500")
            .hasMessageNotContaining(operatorSecret)
            .hasMessageNotContaining(OPERATOR_KEY_HINT)
    }

    @ParameterizedTest
    @ValueSource(ints = [401, 403])
    fun `explains a refused operator key when minting is refused`(refusalStatus: Int) {
        val file = tempFile("refused.png", byteArrayOf(4, 5, 6))
        val httpClient = FakeHttpClient { _ -> refusalStatus to "" }

        assertThatThrownBy { ingest(httpClient, file, "alt") }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining(refusalStatus.toString())
            .hasMessageContaining(OPERATOR_KEY_HINT)
            .hasMessageNotContaining(operatorSecret)
    }

    @ParameterizedTest
    @ValueSource(ints = [401, 403])
    fun `explains a refused operator key when confirming is refused`(refusalStatus: Int) {
        val payload = byteArrayOf(7, 7, 7)
        val file = tempFile("refused-confirm.png", payload)
        val key = "media/${sha256Hex(payload)}.png"
        val assetId = "44444444-4444-4444-4444-444444444444"
        val httpClient = FakeHttpClient { request ->
            when {
                request.method == "POST" && request.uri.endsWith("/api/v1/media") ->
                    200 to mintJson(assetId, key, "PENDING", "http://storage.test/put/$key")
                request.method == "PUT" -> 200 to ""
                else -> refusalStatus to """{"message":"any body"}"""
            }
        }

        assertThatThrownBy { ingest(httpClient, file, "alt") }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("/confirm")
            .hasMessageContaining(OPERATOR_KEY_HINT)
            .hasMessageNotContaining(operatorSecret)
    }

    @Test
    fun `does not blame the operator key when storage refuses the upload`() {
        val payload = byteArrayOf(8, 8, 8)
        val file = tempFile("refused-upload.png", payload)
        val key = "media/${sha256Hex(payload)}.png"
        val httpClient = FakeHttpClient { request ->
            when (request.method) {
                "POST" -> 200 to mintJson("55555555-5555-5555-5555-555555555555", key, "PENDING", "http://storage.test/put/$key")
                else -> 401 to "storage says no"
            }
        }

        assertThatThrownBy { ingest(httpClient, file, "alt") }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("401")
            .hasMessageNotContaining(OPERATOR_KEY_HINT)
    }

    private fun ingest(httpClient: FakeHttpClient, file: Path, altText: String): String {
        val cli = MediaIngestCli(
            backendBaseUrl = backendBaseUrl,
            operatorSecret = operatorSecret,
            httpClient = httpClient
        )
        val originalOut = System.out
        val captured = ByteArrayOutputStream()
        System.setOut(PrintStream(captured, true, StandardCharsets.UTF_8))
        try {
            cli.ingest(file, altText)
        } finally {
            System.setOut(originalOut)
        }
        return captured.toString(StandardCharsets.UTF_8)
    }

    private fun mintJson(id: String, key: String, status: String, uploadUrl: String?): String {
        val uploadField = if (uploadUrl == null) "null" else "\"$uploadUrl\""
        val expiresField = if (uploadUrl == null) "null" else "\"2026-10-08T22:00:00Z\""
        return """{"id":"$id","key":"$key","status":"$status","uploadUrl":$uploadField,"uploadExpiresAt":$expiresField}"""
    }

    private fun tempFile(name: String, bytes: ByteArray): Path {
        val path = Files.createTempDirectory("media-cli").resolve(name)
        Files.write(path, bytes)
        return path
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }

    private companion object {
        const val OPERATOR_KEY_HINT =
            "the operator key is missing or wrong, here or on the server, or the backend is not running the " +
                "version with operator authorization; check MEDIA_OPERATOR_SECRET on both sides, the deployed " +
                "version and the logs"
    }
}
