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
    @Value("\${app.frontend.oauth-redirect-url:}") private val frontendRedirectUrl: String,
) : AuthenticationSuccessHandler {

    private val log = LoggerFactory.getLogger(OAuth2LoginSuccessHandler::class.java)

    override fun onAuthenticationSuccess(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authentication: Authentication
    ) {
        val token = authentication as OAuth2AuthenticationToken
        val provider = token.authorizedClientRegistrationId
        val principal = token.principal
        val subjectId = principal.getAttribute<String>("sub")
        val email = principal.getAttribute<String>("email")
        val name = principal.getAttribute<String>("name") ?: email?.substringBefore("@")

        if (subjectId == null || email == null || name == null) {
            log.error("OAuth2 principal missing required attributes: provider={}", provider)
            response.sendRedirect(redirect("error", "internal"))
            return
        }

        try {
            val externalUserInfo = ExternalUserInfo(provider, subjectId, email, name)
            val jwt = userService.authenticateExternalUser(externalUserInfo)
            response.sendRedirect(redirect("token", jwt.value))
        } catch (e: EmailAlreadyRegisteredException) {
            response.sendRedirect(redirect("error", "email_taken"))
        } catch (e: Exception) {
            log.error("OAuth2 login provisioning failed: provider={}", provider, e)
            response.sendRedirect(redirect("error", "internal"))
        }
    }

    private fun redirect(key: String, value: String): String =
        "$frontendRedirectUrl#$key=$value"
}