package com.gscotrim.mate.lesson

import com.fasterxml.jackson.databind.ObjectMapper
import com.gscotrim.mate.TestcontainersConfiguration
import com.gscotrim.mate.lesson.controller.MediaController
import com.gscotrim.mate.lesson.infrastructure.MediaAssetJpaRepository
import com.gscotrim.mate.shared.security.JwtService
import com.gscotrim.mate.shared.security.MediaOperatorAuthorizationManager
import com.gscotrim.mate.shared.security.MediaOperatorSecretFixture
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.context.annotation.Import
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.TestPropertySource
import java.util.UUID

@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("test")
@TestPropertySource(properties = [MediaOperatorSecretFixture.SECRET_PROPERTY])
class MediaUploadAuthorizationIntegrationTest {

    @Autowired
    private lateinit var restTemplate: TestRestTemplate

    @Autowired
    private lateinit var jwtService: JwtService

    @Autowired
    private lateinit var mediaAssetJpaRepository: MediaAssetJpaRepository

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    private val mintedAssetIds = mutableListOf<UUID>()

    @AfterEach
    fun deleteMintedAssets() {
        mediaAssetJpaRepository.deleteAllById(mintedAssetIds)
    }

    @ParameterizedTest
    @ValueSource(strings = [MediaController.MINT_PATH, CONFIRM_REQUEST_PATH])
    fun `an anonymous caller gets 401 with the json body`(path: String) {
        assertRefusal(post(path, HttpHeaders()), HttpStatus.UNAUTHORIZED, AUTHENTICATION_REQUIRED_BODY)
    }

    @ParameterizedTest
    @ValueSource(strings = [MediaController.MINT_PATH, CONFIRM_REQUEST_PATH])
    fun `an anonymous caller with a wrong operator secret gets 401 with the json body`(path: String) {
        val headers = HttpHeaders().withOperatorSecret(MediaOperatorSecretFixture.WRONG_SECRET)

        assertRefusal(post(path, headers), HttpStatus.UNAUTHORIZED, AUTHENTICATION_REQUIRED_BODY)
    }

    @ParameterizedTest
    @ValueSource(strings = [MediaController.MINT_PATH, CONFIRM_REQUEST_PATH])
    fun `a signed-in user without the operator secret gets 403 with the json body`(path: String) {
        assertRefusal(post(path, HttpHeaders().withUserToken()), HttpStatus.FORBIDDEN, OPERATOR_ONLY_BODY)
    }

    @ParameterizedTest
    @ValueSource(strings = [MediaController.MINT_PATH, CONFIRM_REQUEST_PATH])
    fun `a signed-in user with a wrong operator secret gets 403 with the json body`(path: String) {
        val headers = HttpHeaders().withUserToken().withOperatorSecret(MediaOperatorSecretFixture.WRONG_SECRET)

        assertRefusal(post(path, headers), HttpStatus.FORBIDDEN, OPERATOR_ONLY_BODY)
    }

    @Test
    fun `the operator mints without a user token`() {
        val headers = HttpHeaders().withOperatorSecret(MediaOperatorSecretFixture.SECRET)
        headers.contentType = MediaType.APPLICATION_JSON

        val response = post(MediaController.MINT_PATH, headers, MINT_REQUEST_BODY)

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        val minted = objectMapper.readTree(response.body)
        mintedAssetIds.add(UUID.fromString(minted.get("id").asText()))
        assertThat(minted.get("uploadUrl").isTextual).isTrue()
        assertThat(minted.get("uploadUrl").asText()).isNotBlank()
    }

    @Test
    fun `the operator reaches the service when confirming an unknown asset`() {
        val unknownAssetId = UUID.randomUUID()
        val headers = HttpHeaders().withOperatorSecret(MediaOperatorSecretFixture.SECRET)

        val response = post("${MediaController.MINT_PATH}/$unknownAssetId/confirm", headers)

        assertThat(response.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(objectMapper.readTree(response.body).get("message").asText())
            .isEqualTo("Media asset not found: $unknownAssetId")
    }

    @Test
    fun `the operator gets an empty 401 for a malformed asset id`() {
        val headers = HttpHeaders().withOperatorSecret(MediaOperatorSecretFixture.SECRET)

        val response = post(MALFORMED_CONFIRM_REQUEST_PATH, headers)

        assertThat(response.statusCode).isEqualTo(HttpStatus.UNAUTHORIZED)
        assertThat(response.body).isNullOrEmpty()
    }

    @Test
    fun `a signed-in user still reads lessons through the main chain`() {
        val unknownLessonId = UUID.randomUUID()

        val response = get("$LESSONS_PATH/$unknownLessonId", HttpHeaders().withUserToken())

        assertThat(response.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(objectMapper.readTree(response.body).get("message").asText())
            .isEqualTo("Lesson not found: $unknownLessonId")
    }

    @Test
    fun `the main chain still answers an anonymous caller with an empty 401`() {
        val response = get("$LESSONS_PATH/${UUID.randomUUID()}", HttpHeaders())

        assertThat(response.statusCode).isEqualTo(HttpStatus.UNAUTHORIZED)
        assertThat(response.body).isNullOrEmpty()
    }

    private fun HttpHeaders.withUserToken(): HttpHeaders {
        setBearerAuth(jwtService.generateToken(UUID.randomUUID()).toString())
        return this
    }

    private fun HttpHeaders.withOperatorSecret(secret: String): HttpHeaders {
        set(MediaOperatorAuthorizationManager.HEADER, secret)
        return this
    }

    private fun post(path: String, headers: HttpHeaders, body: String? = null): ResponseEntity<String> =
        restTemplate.exchange(path, HttpMethod.POST, HttpEntity(body, headers), String::class.java)

    private fun get(path: String, headers: HttpHeaders): ResponseEntity<String> =
        restTemplate.exchange(path, HttpMethod.GET, HttpEntity<String>(headers), String::class.java)

    private fun assertRefusal(response: ResponseEntity<String>, status: HttpStatus, body: String) {
        assertThat(response.statusCode).isEqualTo(status)
        assertThat(response.headers.contentType?.isCompatibleWith(MediaType.APPLICATION_JSON)).isTrue()
        assertThat(response.body).isEqualTo(body)
    }

    private companion object {
        const val CONFIRM_REQUEST_PATH = "/api/v1/media/aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa/confirm"
        const val MALFORMED_CONFIRM_REQUEST_PATH = "/api/v1/media/not-a-uuid/confirm"
        const val LESSONS_PATH = "/api/v1/lessons"
        const val AUTHENTICATION_REQUIRED_BODY = """{"message":"Authentication required."}"""
        const val OPERATOR_ONLY_BODY = """{"message":"Media upload is restricted to the operator."}"""
        const val MINT_REQUEST_BODY =
            """{"contentType":"image/png","byteSize":2048,"checksum":"0f1e2d3c4b5a69780f1e2d3c4b5a69780f1e2d3c4b5a69780f1e2d3c4b5a6978","altText":"Authorization check","width":null,"height":null}"""
    }
}
