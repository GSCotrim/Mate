package com.gscotrim.mate.shared.security

import com.gscotrim.mate.shared.exceptions.EmailAlreadyRegisteredException
import com.gscotrim.mate.user.business.UserService
import com.gscotrim.mate.user.model.ExternalUserInfo
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.oauth2.core.user.OAuth2User
import java.util.UUID

class OAuth2LoginSuccessHandlerTest {

    private val userService = mock<UserService>()
    private val jwtService = mock<JwtService>()
    private val frontendRedirectUrl = "https://app.example.com/auth/callback"
    private val handler = OAuth2LoginSuccessHandler(userService, jwtService, frontendRedirectUrl)

    private val request = mock<HttpServletRequest>()
    private val response = mock<HttpServletResponse>()

    @Test
    fun `redirects with token fragment on successful provisioning`() {
        val token = oauthToken(sub = "google-sub-1", email = "user@example.com", name = "Giovanni")
        val userId = UUID.randomUUID()
        whenever(userService.authenticateExternalUser(ExternalUserInfo("google", "google-sub-1", "user@example.com", "Giovanni")))
            .thenReturn(userId)
        whenever(jwtService.generateToken(userId)).thenReturn(JwtToken("issued.jwt.token"))

        handler.onAuthenticationSuccess(request, response, token)

        verify(response).sendRedirect("$frontendRedirectUrl#token=issued.jwt.token")
    }

    @Test
    fun `redirects with email_taken fragment when email already registered`() {
        val token = oauthToken(sub = "google-sub-1", email = "user@example.com", name = "Giovanni")
        whenever(userService.authenticateExternalUser(ExternalUserInfo("google", "google-sub-1", "user@example.com", "Giovanni")))
            .thenThrow(EmailAlreadyRegisteredException())

        handler.onAuthenticationSuccess(request, response, token)

        verify(response).sendRedirect("$frontendRedirectUrl#error=email_taken")
    }

    @Test
    fun `redirects with internal error fragment on unexpected exception`() {
        val token = oauthToken(sub = "google-sub-1", email = "user@example.com", name = "Giovanni")
        whenever(userService.authenticateExternalUser(ExternalUserInfo("google", "google-sub-1", "user@example.com", "Giovanni")))
            .thenThrow(RuntimeException("boom"))

        handler.onAuthenticationSuccess(request, response, token)

        verify(response).sendRedirect("$frontendRedirectUrl#error=internal")
    }

    @Test
    fun `redirects with internal error fragment when sub is missing`() {
        val token = oauthToken(sub = null, email = "user@example.com", name = "Giovanni")

        handler.onAuthenticationSuccess(request, response, token)

        verify(response).sendRedirect("$frontendRedirectUrl#error=internal")
    }

    @Test
    fun `redirects with internal error fragment when email is missing`() {
        val token = oauthToken(sub = "google-sub-1", email = null, name = "Giovanni")

        handler.onAuthenticationSuccess(request, response, token)

        verify(response).sendRedirect("$frontendRedirectUrl#error=internal")
    }

    @Test
    fun `falls back to email local-part when name attribute is missing`() {
        val token = oauthToken(sub = "google-sub-1", email = "user@example.com", name = null)
        val userId = UUID.randomUUID()
        whenever(userService.authenticateExternalUser(ExternalUserInfo("google", "google-sub-1", "user@example.com", "user")))
            .thenReturn(userId)
        whenever(jwtService.generateToken(userId)).thenReturn(JwtToken("issued.jwt.token"))

        handler.onAuthenticationSuccess(request, response, token)

        verify(response).sendRedirect("$frontendRedirectUrl#token=issued.jwt.token")
    }

    private fun oauthToken(sub: String?, email: String?, name: String?): OAuth2AuthenticationToken {
        val attributes = mutableMapOf<String, Any>()
        if (sub != null) attributes["sub"] = sub
        if (email != null) attributes["email"] = email
        if (name != null) attributes["name"] = name

        val principal = mock<OAuth2User>()
        whenever(principal.getAttribute<String>("sub")).thenReturn(sub)
        whenever(principal.getAttribute<String>("email")).thenReturn(email)
        whenever(principal.getAttribute<String>("name")).thenReturn(name)

        val token = mock<OAuth2AuthenticationToken>()
        whenever(token.principal).thenReturn(principal)
        whenever(token.authorizedClientRegistrationId).thenReturn("google")
        return token
    }
}
