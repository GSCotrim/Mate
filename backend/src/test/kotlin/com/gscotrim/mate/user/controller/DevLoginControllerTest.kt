package com.gscotrim.mate.user.controller

import com.gscotrim.mate.shared.config.DevSecurityConfig
import com.gscotrim.mate.shared.security.JwtService
import com.gscotrim.mate.user.business.UserService
import com.gscotrim.mate.user.model.AuthTokens
import org.junit.jupiter.api.Test
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.TestPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import java.util.UUID

@WebMvcTest(DevLoginController::class)
@Import(DevSecurityConfig::class)
@ActiveProfiles("dev")
@TestPropertySource(properties = ["app.auth.dev-login-enabled=true"])
class DevLoginControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var userService: UserService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @Test
    fun `dev login returns 200 with access and refresh tokens`() {
        val devUserId = UUID.fromString("00000000-0000-0000-0000-000000000001")
        whenever(userService.findOrCreateDevUser("dev@mate.local", "Dev User")).thenReturn(devUserId)
        whenever(userService.issueTokens(devUserId)).thenReturn(AuthTokens("dev.access.token", "dev.refresh.token"))

        mockMvc.post("/api/v1/dev/login").andExpect {
            status { isOk() }
            jsonPath("$.accessToken") { value("dev.access.token") }
            jsonPath("$.refreshToken") { value("dev.refresh.token") }
        }
        verify(userService).findOrCreateDevUser("dev@mate.local", "Dev User")
        verify(userService).issueTokens(devUserId)
    }
}
