package com.gscotrim.mate.user.controller

import com.gscotrim.mate.shared.config.SecurityConfig
import com.gscotrim.mate.shared.security.JwtService
import com.gscotrim.mate.shared.security.OAuth2LoginFailureHandler
import com.gscotrim.mate.shared.security.OAuth2LoginSuccessHandler
import com.gscotrim.mate.user.business.UserService
import com.gscotrim.mate.user.model.AuthTokens
import com.gscotrim.mate.user.model.Platform
import com.gscotrim.mate.user.model.dto.OAuthExchangeRequest
import org.junit.jupiter.api.Test
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.TestPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post
import java.util.UUID

@WebMvcTest(UserController::class)
@Import(SecurityConfig::class)
@TestPropertySource(properties = ["app.auth.password-enabled=false"])
class UserControllerPasswordDisabledTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var userService: UserService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @MockitoBean
    private lateinit var oAuth2LoginSuccessHandler: OAuth2LoginSuccessHandler

    @MockitoBean
    private lateinit var oAuth2LoginFailureHandler: OAuth2LoginFailureHandler

    @Test
    fun `register returns 404 when password auth is disabled`() {
        mockMvc.post("/api/v1/users/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "Giovanni", "email": "new@example.com", "password": "Password1!"}"""
        }.andExpect {
            status { isNotFound() }
        }
        verifyNoInteractions(userService)
    }

    @Test
    fun `login returns 404 when password auth is disabled`() {
        mockMvc.post("/api/v1/users/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email": "user@example.com", "password": "password123"}"""
        }.andExpect {
            status { isNotFound() }
        }
        verifyNoInteractions(userService)
    }

    @Test
    fun `changePassword returns 404 when password auth is disabled`() {
        val userId = UUID.randomUUID()
        mockMvc.patch("/api/v1/users/me/password") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
            contentType = MediaType.APPLICATION_JSON
            content = """{"currentPassword": "OldPass1!", "newPassword": "NewPass1!"}"""
        }.andExpect {
            status { isNotFound() }
        }
        verifyNoInteractions(userService)
    }

    @Test
    fun `google exchange is still reachable when password auth is disabled`() {
        whenever(userService.exchangeGoogleAuthorizationCode(OAuthExchangeRequest("auth-code", "verifier", Platform.ANDROID)))
            .thenReturn(AuthTokens("issued.access.token", "issued.refresh.token"))

        mockMvc.post("/api/v1/users/oauth/google/exchange") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"code": "auth-code", "codeVerifier": "verifier", "platform": "ANDROID"}"""
        }.andExpect {
            status { isOk() }
        }
        verify(userService).exchangeGoogleAuthorizationCode(OAuthExchangeRequest("auth-code", "verifier", Platform.ANDROID))
    }
}
