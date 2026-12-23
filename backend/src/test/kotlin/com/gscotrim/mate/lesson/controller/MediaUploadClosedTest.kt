package com.gscotrim.mate.lesson.controller

import com.gscotrim.mate.lesson.business.MediaService
import com.gscotrim.mate.shared.config.MediaUploadSecurityConfig
import com.gscotrim.mate.shared.config.SecurityConfig
import com.gscotrim.mate.shared.security.JwtService
import com.gscotrim.mate.shared.security.MediaOperatorAuthorizationManager
import com.gscotrim.mate.shared.security.MediaOperatorSecretFixture
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.kotlin.verifyNoInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.post
import java.util.UUID

@WebMvcTest(MediaController::class)
@Import(SecurityConfig::class, MediaUploadSecurityConfig::class)
class MediaUploadClosedTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var mediaService: MediaService

    @MockitoBean
    private lateinit var jwtService: JwtService

    private fun signedIn() =
        authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList()))

    private fun ResultActionsDsl.andExpectOperatorOnly() =
        andExpect {
            status { isForbidden() }
            content { contentTypeCompatibleWith(MediaType.APPLICATION_JSON) }
            jsonPath("$.message") { value(MediaUploadSecurityConfig.OPERATOR_ONLY_MESSAGE) }
        }

    @AfterEach
    fun `the media service is never reached`() {
        verifyNoInteractions(mediaService)
    }

    @ParameterizedTest
    @ValueSource(strings = [MediaController.MINT_PATH, CONFIRM_REQUEST_PATH])
    fun `a signed-in user with an empty operator header gets 403`(path: String) {
        mockMvc.post(path) {
            header(MediaOperatorAuthorizationManager.HEADER, "")
            with(signedIn())
        }.andExpectOperatorOnly()
    }

    @ParameterizedTest
    @ValueSource(strings = [MediaController.MINT_PATH, CONFIRM_REQUEST_PATH])
    fun `a signed-in user with any operator header gets 403`(path: String) {
        mockMvc.post(path) {
            header(MediaOperatorAuthorizationManager.HEADER, MediaOperatorSecretFixture.SECRET)
            with(signedIn())
        }.andExpectOperatorOnly()
    }

    @ParameterizedTest
    @ValueSource(strings = [MediaController.MINT_PATH, CONFIRM_REQUEST_PATH])
    fun `a signed-in user without the operator header gets 403`(path: String) {
        mockMvc.post(path) {
            with(signedIn())
        }.andExpectOperatorOnly()
    }

    @ParameterizedTest
    @ValueSource(strings = [MediaController.MINT_PATH, CONFIRM_REQUEST_PATH])
    fun `an anonymous caller with any operator header gets 401`(path: String) {
        mockMvc.post(path) {
            header(MediaOperatorAuthorizationManager.HEADER, MediaOperatorSecretFixture.SECRET)
        }.andExpect {
            status { isUnauthorized() }
            content { contentTypeCompatibleWith(MediaType.APPLICATION_JSON) }
            jsonPath("$.message") { value(MediaUploadSecurityConfig.AUTHENTICATION_REQUIRED_MESSAGE) }
        }
    }

    private companion object {
        const val CONFIRM_REQUEST_PATH = "/api/v1/media/aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa/confirm"
    }
}
