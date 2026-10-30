package com.gscotrim.mate.shared.security

import com.gscotrim.mate.shared.config.ContentIngestProperties
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.core.authority.AuthorityUtils
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken
import org.springframework.web.filter.OncePerRequestFilter
import java.security.MessageDigest

class IngestTokenFilter(
    properties: ContentIngestProperties
) : OncePerRequestFilter() {

    private val log = LoggerFactory.getLogger(javaClass)
    private val secretBytes: ByteArray

    init {
        require(properties.secret.isNotBlank()) { "app.content.ingest.secret must not be blank" }
        secretBytes = properties.secret.toByteArray(Charsets.UTF_8)
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        chain: FilterChain
    ) {
        val presented = request.getHeader(HEADER)
        if (presented != null && isValid(presented)) {
            authenticate()
        } else if (presented != null) {
            log.warn("Rejected ingest request with an invalid {} from {}", HEADER, request.remoteAddr)
        }
        try {
            chain.doFilter(request, response)
        } finally {
            SecurityContextHolder.clearContext()
        }
    }

    private fun isValid(presented: String): Boolean =
        MessageDigest.isEqual(presented.toByteArray(Charsets.UTF_8), secretBytes)

    private fun authenticate() {
        val authentication: AbstractAuthenticationToken = PreAuthenticatedAuthenticationToken(
            PRINCIPAL,
            null,
            AuthorityUtils.NO_AUTHORITIES
        )
        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = authentication
        SecurityContextHolder.setContext(context)
    }

    companion object {
        const val HEADER = "X-Ingest-Token"
        private const val PRINCIPAL = "content-ingest"
    }
}
