package com.gscotrim.mate.shared.security

import com.gscotrim.mate.shared.config.ContentIngestProperties
import jakarta.servlet.FilterChain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder

class IngestTokenFilterTest {

    private val secret = "super-secret-value"

    @AfterEach
    fun clear() = SecurityContextHolder.clearContext()

    private fun properties(secret: String) =
        ContentIngestProperties(secret, "owner", "repo", 1024L)

    @Test
    fun `blank secret fails fast at construction`() {
        assertThrows(IllegalArgumentException::class.java) { IngestTokenFilter(properties("   ")) }
    }

    @Test
    fun `valid token authenticates during the chain`() {
        val filter = IngestTokenFilter(properties(secret))
        val request = MockHttpServletRequest().apply { addHeader(IngestTokenFilter.HEADER, secret) }
        var observed: Authentication? = null
        val chain = FilterChain { _, _ -> observed = SecurityContextHolder.getContext().authentication }

        filter.doFilter(request, MockHttpServletResponse(), chain)

        assertTrue(observed != null)
        assertTrue(observed!!.authorities.isEmpty())
    }

    @Test
    fun `clears the security context after the chain runs`() {
        val filter = IngestTokenFilter(properties(secret))
        val request = MockHttpServletRequest().apply { addHeader(IngestTokenFilter.HEADER, secret) }
        val chain = FilterChain { _, _ -> }

        filter.doFilter(request, MockHttpServletResponse(), chain)

        assertNull(SecurityContextHolder.getContext().authentication)
    }

    @Test
    fun `wrong token does not authenticate`() {
        val filter = IngestTokenFilter(properties(secret))
        val request = MockHttpServletRequest().apply { addHeader(IngestTokenFilter.HEADER, "nope") }
        var observed: Authentication? = null
        val chain = FilterChain { _, _ -> observed = SecurityContextHolder.getContext().authentication }

        filter.doFilter(request, MockHttpServletResponse(), chain)

        assertNull(observed)
    }

    @Test
    fun `missing token does not authenticate`() {
        val filter = IngestTokenFilter(properties(secret))
        var observed: Authentication? = null
        val chain = FilterChain { _, _ -> observed = SecurityContextHolder.getContext().authentication }

        filter.doFilter(MockHttpServletRequest(), MockHttpServletResponse(), chain)

        assertNull(observed)
    }
}
