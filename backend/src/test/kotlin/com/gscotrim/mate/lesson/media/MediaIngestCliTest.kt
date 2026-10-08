package com.gscotrim.mate.lesson.media

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpHeaders
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Flow
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLSession

class MediaIngestCliTest {

    private val objectMapper = ObjectMapper().registerKotlinModule()
    private val backendBaseUrl = "http://backend.test"
    private val bearerToken = "token-123"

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
        assertThat(mint.header("Authorization")).isEqualTo("Bearer $bearerToken")
        assertThat(mint.header("Content-Type")).isEqualTo("application/json")
        val mintBody = objectMapper.readValue(mint.body, Map::class.java)
        assertThat(mintBody["contentType"]).isEqualTo("image/png")
        assertThat(mintBody["byteSize"]).isEqualTo(payload.size)
        assertThat(mintBody["checksum"]).isEqualTo(checksum)
        assertThat(mintBody["altText"]).isEqualTo("a labelled diagram")

        val put = httpClient.requestFor("PUT", uploadUrl)
        assertThat(put.header("Content-Type")).isEqualTo("image/png")
        assertThat(put.body).isEqualTo(payload)

        assertThat(httpClient.recorded.map { it.method to it.uri }).containsExactly(
            "POST" to "$backendBaseUrl/api/v1/media",
            "PUT" to uploadUrl,
            "POST" to "$backendBaseUrl/api/v1/media/$assetId/confirm"
        )
        assertThat(output).contains("mate-media:$key")
        assertThat(output).contains("alt: a labelled diagram")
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
    }

    private fun ingest(httpClient: FakeHttpClient, file: Path, altText: String): String {
        val cli = MediaIngestCli(
            backendBaseUrl = backendBaseUrl,
            bearerToken = bearerToken,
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
}

private class RecordedRequest(
    val method: String,
    val uri: String,
    private val headers: Map<String, List<String>>,
    val body: ByteArray
) {
    fun header(name: String): String? =
        headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.firstOrNull()
}

private class FakeHttpClient(
    private val responder: (RecordedRequest) -> Pair<Int, String>
) : HttpClient() {

    val recorded = mutableListOf<RecordedRequest>()

    fun requestFor(method: String, uri: String): RecordedRequest =
        recorded.first { it.method == method && it.uri == uri }

    override fun <T : Any?> send(
        request: HttpRequest,
        responseBodyHandler: HttpResponse.BodyHandler<T>
    ): HttpResponse<T> {
        val recordedRequest = RecordedRequest(
            method = request.method(),
            uri = request.uri().toString(),
            headers = request.headers().map(),
            body = readBody(request)
        )
        recorded.add(recordedRequest)
        val (status, body) = responder(recordedRequest)
        @Suppress("UNCHECKED_CAST")
        return FakeHttpResponse(request, status, body) as HttpResponse<T>
    }

    private fun readBody(request: HttpRequest): ByteArray {
        val publisher = request.bodyPublisher().orElse(null) ?: return ByteArray(0)
        val output = ByteArrayOutputStream()
        val latch = CountDownLatch(1)
        publisher.subscribe(object : Flow.Subscriber<ByteBuffer> {
            override fun onSubscribe(subscription: Flow.Subscription) {
                subscription.request(Long.MAX_VALUE)
            }

            override fun onNext(item: ByteBuffer) {
                val chunk = ByteArray(item.remaining())
                item.get(chunk)
                output.write(chunk)
            }

            override fun onError(throwable: Throwable) = latch.countDown()
            override fun onComplete() = latch.countDown()
        })
        latch.await(5, TimeUnit.SECONDS)
        return output.toByteArray()
    }

    override fun cookieHandler() = throw UnsupportedOperationException()
    override fun connectTimeout() = throw UnsupportedOperationException()
    override fun followRedirects() = throw UnsupportedOperationException()
    override fun proxy() = throw UnsupportedOperationException()
    override fun sslContext() = throw UnsupportedOperationException()
    override fun sslParameters() = throw UnsupportedOperationException()
    override fun authenticator() = throw UnsupportedOperationException()
    override fun version() = throw UnsupportedOperationException()
    override fun executor() = throw UnsupportedOperationException()

    override fun <T : Any?> sendAsync(
        request: HttpRequest,
        responseBodyHandler: HttpResponse.BodyHandler<T>
    ): CompletableFuture<HttpResponse<T>> = throw UnsupportedOperationException()

    override fun <T : Any?> sendAsync(
        request: HttpRequest,
        responseBodyHandler: HttpResponse.BodyHandler<T>,
        pushPromiseHandler: HttpResponse.PushPromiseHandler<T>?
    ): CompletableFuture<HttpResponse<T>> = throw UnsupportedOperationException()
}

private class FakeHttpResponse(
    private val request: HttpRequest,
    private val statusCode: Int,
    private val body: String
) : HttpResponse<String> {
    override fun statusCode(): Int = statusCode
    override fun request(): HttpRequest = request
    override fun previousResponse(): java.util.Optional<HttpResponse<String>> = java.util.Optional.empty()
    override fun headers(): HttpHeaders = HttpHeaders.of(emptyMap()) { _, _ -> true }
    override fun body(): String = body
    override fun sslSession(): java.util.Optional<SSLSession> = java.util.Optional.empty()
    override fun uri(): URI = request.uri()
    override fun version(): HttpClient.Version = HttpClient.Version.HTTP_1_1
}
