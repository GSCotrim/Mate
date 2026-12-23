package com.gscotrim.mate.lesson.controller

import com.gscotrim.mate.lesson.business.MediaService
import com.gscotrim.mate.lesson.model.dto.MediaMintResponse
import com.gscotrim.mate.shared.config.MediaUploadSecurityConfig
import com.gscotrim.mate.shared.config.SecurityConfig
import com.gscotrim.mate.shared.exceptions.InvalidMediaRequestException
import com.gscotrim.mate.shared.exceptions.MediaDisabledException
import com.gscotrim.mate.shared.security.JwtService
import com.gscotrim.mate.shared.security.JwtToken
import com.gscotrim.mate.shared.security.MediaOperatorAuthorizationManager
import com.gscotrim.mate.shared.security.MediaOperatorSecretFixture
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.kotlin.any
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.TestPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockHttpServletRequestDsl
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.net.URI
import java.time.Instant
import java.util.UUID

@WebMvcTest(MediaController::class)
@Import(SecurityConfig::class, MediaUploadSecurityConfig::class)
@TestPropertySource(properties = [MediaOperatorSecretFixture.SECRET_PROPERTY])
class MediaControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var mediaService: MediaService

    @MockitoBean
    private lateinit var jwtService: JwtService

    private val mediaAssetId = UUID.fromString(MEDIA_ASSET_ID)
    private val key = "media/${"a".repeat(64)}.svg"

    private fun signedIn() =
        authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList()))

    private fun MockHttpServletRequestDsl.withOperatorSecret() {
        header(MediaOperatorAuthorizationManager.HEADER, MediaOperatorSecretFixture.SECRET)
    }

    private fun MockHttpServletRequestDsl.withWrongOperatorSecret() {
        header(MediaOperatorAuthorizationManager.HEADER, MediaOperatorSecretFixture.WRONG_SECRET)
    }

    private fun MockHttpServletRequestDsl.withBearerToken() {
        header(HttpHeaders.AUTHORIZATION, "$BEARER_PREFIX$ACCESS_TOKEN")
    }

    private fun ResultActionsDsl.andExpectRefusal(expectedStatus: HttpStatus, message: String) {
        andExpect {
            status { isEqualTo(expectedStatus.value()) }
            content { contentTypeCompatibleWith(MediaType.APPLICATION_JSON) }
            jsonPath("$.message") { value(message) }
        }
        verifyNoInteractions(mediaService)
    }

    private fun ResultActionsDsl.andExpectAuthenticationRequired() =
        andExpectRefusal(HttpStatus.UNAUTHORIZED, MediaUploadSecurityConfig.AUTHENTICATION_REQUIRED_MESSAGE)

    private fun ResultActionsDsl.andExpectOperatorOnly() =
        andExpectRefusal(HttpStatus.FORBIDDEN, MediaUploadSecurityConfig.OPERATOR_ONLY_MESSAGE)

    private fun mintedAsset() =
        MediaMintResponse(
            id = mediaAssetId,
            key = key,
            status = "PENDING",
            uploadUrl = URI.create("http://fake-bucket/$key?upload=true"),
            uploadExpiresAt = Instant.parse("2026-06-06T12:10:00Z")
        )

    @Test
    fun `POST media mints and returns the upload payload for the operator`() {
        whenever(mediaService.mint(any())).thenReturn(mintedAsset())

        mockMvc.post(MediaController.MINT_PATH) {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {"contentType":"image/svg+xml","byteSize":2048,"checksum":"${"a".repeat(64)}","altText":"A diagram","width":320,"height":240}
            """.trimIndent()
            withOperatorSecret()
        }.andExpect {
            status { isOk() }
            jsonPath("$.id") { value(mediaAssetId.toString()) }
            jsonPath("$.key") { value(key) }
            jsonPath("$.status") { value("PENDING") }
            jsonPath("$.uploadUrl") { value("http://fake-bucket/$key?upload=true") }
        }
    }

    @Test
    fun `POST media mints for the operator who is also signed in`() {
        whenever(mediaService.mint(any())).thenReturn(mintedAsset())

        mockMvc.post(MediaController.MINT_PATH) {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {"contentType":"image/svg+xml","byteSize":2048,"checksum":"${"a".repeat(64)}","altText":"A diagram","width":320,"height":240}
            """.trimIndent()
            withOperatorSecret()
            with(signedIn())
        }.andExpect {
            status { isOk() }
            jsonPath("$.id") { value(mediaAssetId.toString()) }
        }
    }

    @Test
    fun `POST media returns 400 when the service rejects the request`() {
        whenever(mediaService.mint(any())).thenThrow(InvalidMediaRequestException("Unsupported content type"))

        mockMvc.post(MediaController.MINT_PATH) {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {"contentType":"image/gif","byteSize":2048,"checksum":"${"a".repeat(64)}","altText":"x","width":null,"height":null}
            """.trimIndent()
            withOperatorSecret()
        }.andExpect {
            status { isBadRequest() }
        }
    }

    @Test
    fun `POST confirm flips the asset and returns confirmed status`() {
        whenever(mediaService.confirm(mediaAssetId)).thenReturn(
            MediaMintResponse(
                id = mediaAssetId,
                key = key,
                status = "CONFIRMED",
                uploadUrl = null,
                uploadExpiresAt = null
            )
        )

        mockMvc.post(CONFIRM_REQUEST_PATH) {
            withOperatorSecret()
        }.andExpect {
            status { isOk() }
            jsonPath("$.status") { value("CONFIRMED") }
        }
    }

    @Test
    fun `POST media returns 503 when media is disabled`() {
        whenever(mediaService.mint(any())).thenThrow(MediaDisabledException())

        mockMvc.post(MediaController.MINT_PATH) {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {"contentType":"image/svg+xml","byteSize":2048,"checksum":"${"a".repeat(64)}","altText":"A diagram","width":320,"height":240}
            """.trimIndent()
            withOperatorSecret()
        }.andExpect {
            status { isServiceUnavailable() }
            jsonPath("$.message") { value("Media is disabled") }
        }
    }

    @Test
    fun `POST confirm returns 503 when media is disabled`() {
        whenever(mediaService.confirm(mediaAssetId)).thenThrow(MediaDisabledException())

        mockMvc.post(CONFIRM_REQUEST_PATH) {
            withOperatorSecret()
        }.andExpect {
            status { isServiceUnavailable() }
            jsonPath("$.message") { value("Media is disabled") }
        }
    }

    @Test
    fun `POST media returns 401 when not authenticated`() {
        mockMvc.post(MediaController.MINT_PATH) {
            contentType = MediaType.APPLICATION_JSON
            content = "{}"
        }.andExpectAuthenticationRequired()
    }

    @Test
    fun `POST confirm returns 401 when not authenticated`() {
        mockMvc.post(CONFIRM_REQUEST_PATH).andExpectAuthenticationRequired()
    }

    @ParameterizedTest
    @ValueSource(strings = [MediaController.MINT_PATH, CONFIRM_REQUEST_PATH])
    fun `a signed-in user without the operator secret gets 403`(path: String) {
        mockMvc.post(path) {
            with(signedIn())
        }.andExpectOperatorOnly()
    }

    @ParameterizedTest
    @ValueSource(strings = [MediaController.MINT_PATH, CONFIRM_REQUEST_PATH])
    fun `a signed-in user with a wrong operator secret gets 403`(path: String) {
        mockMvc.post(path) {
            withWrongOperatorSecret()
            with(signedIn())
        }.andExpectOperatorOnly()
    }

    @ParameterizedTest
    @ValueSource(strings = [MediaController.MINT_PATH, CONFIRM_REQUEST_PATH])
    fun `an anonymous caller with a wrong operator secret gets 401`(path: String) {
        mockMvc.post(path) {
            withWrongOperatorSecret()
        }.andExpectAuthenticationRequired()
    }

    @ParameterizedTest
    @ValueSource(strings = [MediaController.MINT_PATH, CONFIRM_REQUEST_PATH])
    fun `a valid bearer token without the operator secret gets 403`(path: String) {
        whenever(jwtService.extractUserId(JwtToken(ACCESS_TOKEN))).thenReturn(UUID.randomUUID())

        mockMvc.post(path) {
            withBearerToken()
        }.andExpectOperatorOnly()
    }

    @ParameterizedTest
    @ValueSource(strings = [MediaController.MINT_PATH, CONFIRM_REQUEST_PATH])
    fun `a rejected bearer token without the operator secret gets 401`(path: String) {
        whenever(jwtService.extractUserId(JwtToken(ACCESS_TOKEN))).thenReturn(null)

        mockMvc.post(path) {
            withBearerToken()
        }.andExpectAuthenticationRequired()
    }

    @Test
    fun `GET on the media path is refused without the operator secret`() {
        mockMvc.get(MediaController.MINT_PATH).andExpectAuthenticationRequired()

        mockMvc.get(MediaController.MINT_PATH) {
            with(signedIn())
        }.andExpectOperatorOnly()
    }

    @Test
    fun `an unmapped path below media is refused without the operator secret`() {
        mockMvc.post(UNMAPPED_MEDIA_PATH).andExpectAuthenticationRequired()

        mockMvc.post(UNMAPPED_MEDIA_PATH) {
            with(signedIn())
        }.andExpectOperatorOnly()
    }

    private companion object {
        const val MEDIA_ASSET_ID = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
        const val CONFIRM_REQUEST_PATH = "/api/v1/media/$MEDIA_ASSET_ID/confirm"
        const val UNMAPPED_MEDIA_PATH = "/api/v1/media/unmapped/path"
        const val BEARER_PREFIX = "Bearer "
        const val ACCESS_TOKEN = "access-token"
    }
}
