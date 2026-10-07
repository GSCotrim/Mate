package com.gscotrim.mate.lesson.controller

import com.gscotrim.mate.lesson.business.MediaService
import com.gscotrim.mate.lesson.model.dto.MediaMintResponse
import com.gscotrim.mate.shared.config.SecurityConfig
import com.gscotrim.mate.shared.exceptions.InvalidMediaRequestException
import com.gscotrim.mate.shared.exceptions.MediaDisabledException
import com.gscotrim.mate.shared.security.JwtService
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import java.net.URI
import java.time.Instant
import java.util.UUID

@WebMvcTest(MediaController::class)
@Import(SecurityConfig::class)
class MediaControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var mediaService: MediaService

    @MockitoBean
    private lateinit var jwtService: JwtService

    private val mediaAssetId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    private val key = "media/${"a".repeat(64)}.svg"

    private fun authenticated() =
        authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList()))

    @Test
    fun `POST media mints and returns the upload payload when authenticated`() {
        whenever(mediaService.mint(any())).thenReturn(
            MediaMintResponse(
                id = mediaAssetId,
                key = key,
                status = "PENDING",
                uploadUrl = URI.create("http://fake-bucket/$key?upload=true"),
                uploadExpiresAt = Instant.parse("2026-06-06T12:10:00Z")
            )
        )

        mockMvc.post(MediaController.MINT_PATH) {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {"contentType":"image/svg+xml","byteSize":2048,"checksum":"${"a".repeat(64)}","altText":"A diagram","width":320,"height":240}
            """.trimIndent()
            with(authenticated())
        }.andExpect {
            status { isOk() }
            jsonPath("$.id") { value(mediaAssetId.toString()) }
            jsonPath("$.key") { value(key) }
            jsonPath("$.status") { value("PENDING") }
            jsonPath("$.uploadUrl") { value("http://fake-bucket/$key?upload=true") }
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
            with(authenticated())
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

        mockMvc.post("/api/v1/media/$mediaAssetId/confirm") {
            with(authenticated())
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
            with(authenticated())
        }.andExpect {
            status { isServiceUnavailable() }
            jsonPath("$.message") { value("Media is disabled") }
        }
    }

    @Test
    fun `POST confirm returns 503 when media is disabled`() {
        whenever(mediaService.confirm(mediaAssetId)).thenThrow(MediaDisabledException())

        mockMvc.post("/api/v1/media/$mediaAssetId/confirm") {
            with(authenticated())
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
        }.andExpect {
            status { isUnauthorized() }
        }
    }
}
