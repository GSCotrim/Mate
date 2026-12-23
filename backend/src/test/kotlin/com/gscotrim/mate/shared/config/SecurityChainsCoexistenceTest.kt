package com.gscotrim.mate.shared.config

import com.gscotrim.mate.lesson.business.MediaService
import com.gscotrim.mate.lesson.controller.MediaController
import com.gscotrim.mate.shared.health.HealthController
import com.gscotrim.mate.shared.security.JwtService
import com.gscotrim.mate.user.business.UserService
import com.gscotrim.mate.user.controller.DevLoginController
import com.gscotrim.mate.user.model.AuthTokens
import org.junit.jupiter.api.Test
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.TestPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.util.UUID

@WebMvcTest(controllers = [DevLoginController::class, HealthController::class, MediaController::class])
@Import(SecurityConfig::class, DevSecurityConfig::class, MediaUploadSecurityConfig::class)
@ActiveProfiles("dev")
@TestPropertySource(properties = ["app.auth.dev-login-enabled=true"])
class SecurityChainsCoexistenceTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var userService: UserService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @MockitoBean
    private lateinit var mediaService: MediaService

    @Test
    fun `dev login still answers without credentials`() {
        val devUserId = UUID.fromString(DEV_USER_ID)
        whenever(userService.findOrCreateDevUser(DEV_EMAIL, DEV_NAME)).thenReturn(devUserId)
        whenever(userService.issueTokens(devUserId)).thenReturn(AuthTokens(ACCESS_TOKEN, REFRESH_TOKEN))

        mockMvc.post(DevLoginController.DEV_LOGIN_PATH).andExpect {
            status { isOk() }
            jsonPath("$.accessToken") { value(ACCESS_TOKEN) }
            jsonPath("$.refreshToken") { value(REFRESH_TOKEN) }
        }
    }

    @Test
    fun `health still answers without credentials`() {
        mockMvc.get(HealthController.HEALTH_PATH).andExpect {
            status { isOk() }
        }
    }

    @Test
    fun `the main chain still answers an anonymous caller with an empty 401`() {
        mockMvc.get("$LESSONS_PATH/${UUID.randomUUID()}").andExpect {
            status { isUnauthorized() }
            content { string("") }
        }
    }

    @Test
    fun `the media chain answers an anonymous caller with its own 401 body`() {
        mockMvc.post(MediaController.MINT_PATH).andExpect {
            status { isUnauthorized() }
            content { contentTypeCompatibleWith(MediaType.APPLICATION_JSON) }
            jsonPath("$.message") { value(MediaUploadSecurityConfig.AUTHENTICATION_REQUIRED_MESSAGE) }
        }
    }

    private companion object {
        const val DEV_USER_ID = "00000000-0000-0000-0000-000000000001"
        const val DEV_EMAIL = "dev@mate.local"
        const val DEV_NAME = "Dev User"
        const val ACCESS_TOKEN = "dev.access.token"
        const val REFRESH_TOKEN = "dev.refresh.token"
        const val LESSONS_PATH = "/api/v1/lessons"
    }
}
