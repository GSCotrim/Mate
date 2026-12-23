package com.gscotrim.mate.lesson.controller

import com.gscotrim.mate.lesson.business.MediaService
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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import java.util.UUID

@WebMvcTest(MediaController::class)
@Import(SecurityConfig::class)
class MediaMainChainDenyTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var mediaService: MediaService

    @MockitoBean
    private lateinit var jwtService: JwtService

    private fun signedIn() =
        authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList()))

    @AfterEach
    fun `the media service is never reached`() {
        verifyNoInteractions(mediaService)
    }

    @ParameterizedTest
    @ValueSource(strings = [MediaController.MINT_PATH, CONFIRM_REQUEST_PATH])
    fun `the main chain alone refuses a signed-in user`(path: String) {
        mockMvc.post(path) {
            with(signedIn())
        }.andExpect {
            status { isForbidden() }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = [MediaController.MINT_PATH, CONFIRM_REQUEST_PATH])
    fun `the main chain alone refuses the operator secret`(path: String) {
        mockMvc.post(path) {
            header(MediaOperatorAuthorizationManager.HEADER, MediaOperatorSecretFixture.SECRET)
            with(signedIn())
        }.andExpect {
            status { isForbidden() }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = [MediaController.MINT_PATH, CONFIRM_REQUEST_PATH])
    fun `the main chain alone refuses an anonymous caller`(path: String) {
        mockMvc.post(path).andExpect {
            status { isUnauthorized() }
        }
    }

    private companion object {
        const val CONFIRM_REQUEST_PATH = "/api/v1/media/aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa/confirm"
    }
}
