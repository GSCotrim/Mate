package com.gscotrim.mate.shared.observability

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import java.util.UUID

class AuthenticatedSentryUserProviderTest {

    private val provider = AuthenticatedSentryUserProvider()

    @AfterEach
    fun clearContext() {
        SecurityContextHolder.clearContext()
    }

    @Test
    fun `returns user with id for an authenticated UUID principal`() {
        val userId = UUID.randomUUID()
        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = UsernamePasswordAuthenticationToken(
            userId,
            null,
            listOf(SimpleGrantedAuthority("ROLE_USER")),
        )
        SecurityContextHolder.setContext(context)

        val user = provider.provideUser()

        assertEquals(userId.toString(), user?.id)
    }

    @Test
    fun `returns null when the security context is empty`() {
        assertNull(provider.provideUser())
    }

    @Test
    fun `returns null for a non-UUID principal`() {
        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = UsernamePasswordAuthenticationToken(
            "anonymousUser",
            null,
            emptyList(),
        )
        SecurityContextHolder.setContext(context)

        assertNull(provider.provideUser())
    }
}
