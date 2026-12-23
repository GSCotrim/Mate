package com.gscotrim.mate.lesson.media

import com.gscotrim.mate.shared.security.MediaOperatorAuthorizationManager
import com.gscotrim.mate.shared.security.MediaOperatorSecretFixture
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.charset.StandardCharsets
import java.nio.file.Files

class MediaIngestCommandTest {

    private val operatorSecret = MediaOperatorSecretFixture.SECRET
    private val capturedErrors = ByteArrayOutputStream()
    private val httpClient = FakeHttpClient { _ -> SUCCESS_STATUS to ALREADY_CONFIRMED_ASSET }
    private val filePath = Files.createTempDirectory("media-command").resolve("diagram.png")
        .also { Files.write(it, byteArrayOf(1, 2, 3)) }
        .toString()

    @Test
    fun `refuses to run without the operator secret variable`() {
        val exitStatus = run(emptyMap(), LOCAL_BACKEND, filePath, ALT_TEXT)

        assertRefusedWith(exitStatus, "MEDIA_OPERATOR_SECRET environment variable is required")
    }

    @Test
    fun `refuses to run with a blank operator secret variable`() {
        val exitStatus = run(mapOf(OPERATOR_SECRET_VARIABLE to "   "), LOCAL_BACKEND, filePath, ALT_TEXT)

        assertRefusedWith(exitStatus, "MEDIA_OPERATOR_SECRET environment variable is required")
    }

    @ParameterizedTest
    @ValueSource(strings = ["\n", " ", "\t", "\u007F", "é", "\u0100"])
    fun `refuses an operator secret with a character that is not visible ascii`(embeddedCharacter: String) {
        val invalidSecret = "$operatorSecret$embeddedCharacter$operatorSecret"

        val exitStatus = run(mapOf(OPERATOR_SECRET_VARIABLE to invalidSecret), LOCAL_BACKEND, filePath, ALT_TEXT)

        assertRefusedWith(exitStatus, "MEDIA_OPERATOR_SECRET must contain only visible ASCII characters")
        assertThat(errors()).doesNotContain(invalidSecret)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            LOCAL_BACKEND,
            "http://127.0.0.1:8080",
            "http://LOCALHOST:8080",
            "https://backend.example.com",
            "HTTPS://backend.example.com"
        ]
    )
    fun `ingests with the secret from the environment`(backendBaseUrl: String) {
        val exitStatus = run(operatorEnvironment(), backendBaseUrl, filePath, ALT_TEXT)

        assertThat(exitStatus).isEqualTo(EXIT_SUCCESS)
        assertThat(httpClient.recorded).hasSize(1)
        assertThat(httpClient.recorded.single().uri).isEqualTo("$backendBaseUrl/api/v1/media")
        assertThat(httpClient.recorded.single().header(MediaOperatorAuthorizationManager.HEADER))
            .isEqualTo(operatorSecret)
        assertThat(errors()).isEmpty()
    }

    @Test
    fun `trims the operator secret read from the environment`() {
        val exitStatus = run(mapOf(OPERATOR_SECRET_VARIABLE to " $operatorSecret\n"), LOCAL_BACKEND, filePath, ALT_TEXT)

        assertThat(exitStatus).isEqualTo(EXIT_SUCCESS)
        assertThat(httpClient.recorded.single().header(MediaOperatorAuthorizationManager.HEADER))
            .isEqualTo(operatorSecret)
    }

    @Test
    fun `ignores one trailing slash on the base url`() {
        val exitStatus = run(operatorEnvironment(), "https://backend.example.com/", filePath, ALT_TEXT)

        assertThat(exitStatus).isEqualTo(EXIT_SUCCESS)
        assertThat(httpClient.recorded.single().uri).isEqualTo("https://backend.example.com/api/v1/media")
    }

    @Test
    fun `prints the usage for too few arguments`() {
        val exitStatus = run(operatorEnvironment(), LOCAL_BACKEND, filePath)

        assertRefusedWith(exitStatus, USAGE)
    }

    @Test
    fun `prints the usage for the former four argument call`() {
        val exitStatus = run(operatorEnvironment(), LOCAL_BACKEND, "former-bearer-token", filePath, ALT_TEXT)

        assertRefusedWith(exitStatus, USAGE)
    }

    @Test
    fun `refuses plain http to a host that is not local`() {
        val exitStatus = run(operatorEnvironment(), "http://backend.example.com", filePath, ALT_TEXT)

        assertRefusedWith(exitStatus, "Refusing to send the operator secret over plain HTTP to backend.example.com")
    }

    @Test
    fun `refuses plain http to the ipv6 loopback`() {
        val exitStatus = run(operatorEnvironment(), "http://[::1]:8080", filePath, ALT_TEXT)

        assertRefusedWith(exitStatus, "Refusing to send the operator secret over plain HTTP to [::1]")
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "backend.example.com",
            "https://",
            "localhost:8080",
            "not a url",
            "ftp://localhost:8080",
            "file://127.0.0.1/tmp",
            "ftp://backend.example.com"
        ]
    )
    fun `refuses a base url that is not an http url with a host`(backendBaseUrl: String) {
        val exitStatus = run(operatorEnvironment(), backendBaseUrl, filePath, ALT_TEXT)

        assertRefusedWith(exitStatus, "Invalid backend base URL")
    }

    @Test
    fun `checks the arguments before the base url and the base url before the secret`() {
        assertRefusedWith(run(emptyMap(), "http://backend.example.com"), USAGE)

        capturedErrors.reset()

        assertRefusedWith(
            run(emptyMap(), "http://backend.example.com", filePath, ALT_TEXT),
            "Refusing to send the operator secret over plain HTTP to backend.example.com"
        )
    }

    private fun run(environment: Map<String, String>, vararg arguments: String): Int =
        MediaIngestCommand(
            environment = environment,
            errorStream = PrintStream(capturedErrors, true, StandardCharsets.UTF_8),
            httpClient = httpClient
        ).run(arrayOf(*arguments))

    private fun operatorEnvironment() = mapOf(OPERATOR_SECRET_VARIABLE to operatorSecret)

    private fun errors() = capturedErrors.toString(StandardCharsets.UTF_8)

    private fun assertRefusedWith(exitStatus: Int, message: String) {
        assertThat(exitStatus).isEqualTo(EXIT_FAILURE)
        assertThat(errors()).contains(message)
        assertThat(errors()).doesNotContain(operatorSecret)
        assertThat(httpClient.recorded).isEmpty()
    }

    private companion object {
        const val OPERATOR_SECRET_VARIABLE = "MEDIA_OPERATOR_SECRET"
        const val LOCAL_BACKEND = "http://localhost:8080"
        const val ALT_TEXT = "a labelled diagram"
        const val USAGE = "Usage: MediaIngestCli <backendBaseUrl> <filePath> <altText>"
        const val EXIT_SUCCESS = 0
        const val EXIT_FAILURE = 1
        const val SUCCESS_STATUS = 200
        const val ALREADY_CONFIRMED_ASSET =
            """{"id":"66666666-6666-6666-6666-666666666666","key":"media/existing.png","status":"CONFIRMED","uploadUrl":null,"uploadExpiresAt":null}"""
    }
}
