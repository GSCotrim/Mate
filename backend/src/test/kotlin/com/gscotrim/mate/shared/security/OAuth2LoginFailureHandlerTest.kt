package com.gscotrim.mate.shared.security

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.springframework.security.core.AuthenticationException

class OAuth2LoginFailureHandlerTest {

    private val frontendRedirectUrl = "https://app.example.com/auth/callback"
    private val handler = OAuth2LoginFailureHandler(frontendRedirectUrl)

    @Test
    fun `redirects with oauth_failed fragment on any authentication exception`() {
        val request = mock<HttpServletRequest>()
        val response = mock<HttpServletResponse>()
        val ex = object : AuthenticationException("invalid_grant") {}

        handler.onAuthenticationFailure(request, response, ex)

        verify(response).sendRedirect("$frontendRedirectUrl#error=oauth_failed")
    }
}
