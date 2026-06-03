package com.gscotrim.mate.shared.security

import com.gscotrim.mate.shared.exceptions.EmailAlreadyRegisteredException
import com.gscotrim.mate.user.business.UserService
import com.gscotrim.mate.user.model.ExternalUserInfo
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.web.authentication.AuthenticationSuccessHandler
import org.springframework.stereotype.Component

@Component
class OAuth2LoginSuccessHandler(
    private val userService: UserService,
    private val jwtService: JwtService,
    @param:Value("\${app.frontend.oauth-redirect-url:}")
    private val frontendRedirectUrl: String,
) : AuthenticationSuccessHandler {

    companion object {
        private const val REDIRECT_KEY_TOKEN = "token"
        private const val REDIRECT_KEY_ERROR = "error"
        private const val ERROR_INTERNAL = "internal"
        private const val ERROR_EMAIL_TAKEN = "email_taken"
    }

    private val logger = LoggerFactory.getLogger(OAuth2LoginSuccessHandler::class.java)

    override fun onAuthenticationSuccess(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authentication: Authentication
    ) {
        val token = authentication as OAuth2AuthenticationToken
        val externalUserInfo = extractExternalUserInfo(token) ?: run {
            logger.error("OAuth2 principal missing required attributes: provider={}", token.authorizedClientRegistrationId)
            return response.sendRedirect(redirectUrl(REDIRECT_KEY_ERROR, ERROR_INTERNAL))
        }

        try {
            val userId = userService.authenticateExternalUser(externalUserInfo)
            val jwt = jwtService.generateToken(userId)
            response.sendRedirect(redirectUrl(REDIRECT_KEY_TOKEN, jwt.value))
        } catch (_: EmailAlreadyRegisteredException) {
            response.sendRedirect(redirectUrl(REDIRECT_KEY_ERROR, ERROR_EMAIL_TAKEN))
        } catch (e: Exception) {
            logger.error("OAuth2 login provisioning failed: provider={}", externalUserInfo.provider, e)
            response.sendRedirect(redirectUrl(REDIRECT_KEY_ERROR, ERROR_INTERNAL))
        }
    }

    private fun extractExternalUserInfo(token: OAuth2AuthenticationToken): ExternalUserInfo? {
        val principal = token.principal
        val subjectId = principal.getAttribute<String>("sub") ?: return null
        val email = principal.getAttribute<String>("email") ?: return null
        val name = principal.getAttribute<String>("name") ?: email.substringBefore("@")
        return ExternalUserInfo(token.authorizedClientRegistrationId, subjectId, email, name)
    }

    private fun redirectUrl(key: String, value: String): String =
        "$frontendRedirectUrl#$key=$value"
}
