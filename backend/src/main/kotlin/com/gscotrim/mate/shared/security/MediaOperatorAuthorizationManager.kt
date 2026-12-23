package com.gscotrim.mate.shared.security

import jakarta.servlet.http.HttpServletRequest
import org.springframework.security.authorization.AuthorizationDecision
import org.springframework.security.authorization.AuthorizationManager
import org.springframework.security.core.Authentication
import org.springframework.security.web.access.intercept.RequestAuthorizationContext
import java.security.MessageDigest
import java.util.function.Supplier

class MediaOperatorAuthorizationManager(
    configuredSecret: String
) : AuthorizationManager<RequestAuthorizationContext> {

    companion object {
        const val HEADER = "X-API-Key"
        const val MINIMUM_SECRET_LENGTH = 32
    }

    private val expectedSecret: ByteArray? = configuredSecret.trim()
        .takeIf { it.length >= MINIMUM_SECRET_LENGTH }
        ?.toByteArray(Charsets.UTF_8)

    val hasUsableSecret: Boolean = expectedSecret != null

    override fun check(
        authentication: Supplier<Authentication>,
        context: RequestAuthorizationContext
    ): AuthorizationDecision = AuthorizationDecision(presentsExpectedSecret(context.request))

    private fun presentsExpectedSecret(request: HttpServletRequest): Boolean {
        val expected = expectedSecret ?: return false
        val presented = request.getHeader(HEADER) ?: return false
        return MessageDigest.isEqual(expected, presented.toByteArray(Charsets.UTF_8))
    }
}
