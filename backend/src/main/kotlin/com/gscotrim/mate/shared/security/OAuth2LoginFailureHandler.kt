package com.gscotrim.mate.shared.security

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.authentication.AuthenticationFailureHandler
import org.springframework.stereotype.Component

@Component
class OAuth2LoginFailureHandler(
    @param:Value("\${app.frontend.oauth-redirect-url:}")
    private val frontendRedirectUrl: String,
) : AuthenticationFailureHandler {

    private val logger = LoggerFactory.getLogger(OAuth2LoginFailureHandler::class.java)

    override fun onAuthenticationFailure(
        request: HttpServletRequest,
        response: HttpServletResponse,
        exception: AuthenticationException
    ) {
        logger.warn("OAuth2 authentication failed", exception)
        response.sendRedirect("$frontendRedirectUrl#error=oauth_failed")
    }
}