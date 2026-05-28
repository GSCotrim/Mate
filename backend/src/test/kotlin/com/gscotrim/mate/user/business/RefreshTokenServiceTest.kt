package com.gscotrim.mate.user.business

import com.gscotrim.mate.shared.exceptions.InvalidRefreshTokenException
import com.gscotrim.mate.user.model.RefreshToken
import com.gscotrim.mate.user.repository.RefreshTokenRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant
import java.util.UUID

class RefreshTokenServiceTest {

    private val refreshTokenRepository = mock<RefreshTokenRepository>()
    private val service = RefreshTokenService(refreshTokenRepository)

    private val userId = UUID.randomUUID()

    @Test
    fun `issue persists the hash with a sliding 30-day expiry and returns a fresh plaintext`() {
        val plaintext = service.issue(userId)

        val captor = argumentCaptor<RefreshToken>()
        verify(refreshTokenRepository).save(captor.capture())
        val saved = captor.firstValue
        assertEquals(userId, saved.userId)
        assertEquals(sha256Hex(plaintext), saved.tokenHash)
        assertNull(saved.rotatedAt)
        assertTrue(saved.expiresAt.isAfter(Instant.now().plus(Duration.ofDays(29))))
        assertTrue(saved.expiresAt.isBefore(Instant.now().plus(Duration.ofDays(31))))
    }

    @Test
    fun `issue never persists the plaintext token`() {
        val plaintext = service.issue(userId)

        val captor = argumentCaptor<RefreshToken>()
        verify(refreshTokenRepository).save(captor.capture())
        assertNotEquals(plaintext, captor.firstValue.tokenHash)
        assertEquals(64, captor.firstValue.tokenHash.length) // SHA-256 hex
    }

    @Test
    fun `issue produces a different token on each call`() {
        assertNotEquals(service.issue(userId), service.issue(userId))
    }

    @Test
    fun `rotate retires an active token and returns the owner`() {
        val token = activeToken()
        whenever(refreshTokenRepository.findByTokenHash(any())).thenReturn(token)

        val result = service.rotate("plaintext")

        assertEquals(userId, result)
        verify(refreshTokenRepository).markRotated(eq(token.id), any())
    }

    @Test
    fun `rotate looks the token up by its hash`() {
        whenever(refreshTokenRepository.findByTokenHash(sha256Hex("plaintext"))).thenReturn(activeToken())

        service.rotate("plaintext")

        verify(refreshTokenRepository).findByTokenHash(sha256Hex("plaintext"))
    }

    @Test
    fun `rotate accepts a token reused within the grace window without re-retiring it`() {
        val token = activeToken().copy(rotatedAt = Instant.now().minusSeconds(2))
        whenever(refreshTokenRepository.findByTokenHash(any())).thenReturn(token)

        val result = service.rotate("plaintext")

        assertEquals(userId, result)
        verify(refreshTokenRepository, never()).markRotated(any(), any())
    }

    @Test
    fun `rotate rejects a token reused beyond the grace window`() {
        val token = activeToken().copy(rotatedAt = Instant.now().minusSeconds(60))
        whenever(refreshTokenRepository.findByTokenHash(any())).thenReturn(token)

        assertThrows<InvalidRefreshTokenException> { service.rotate("plaintext") }
        verify(refreshTokenRepository, never()).markRotated(any(), any())
    }

    @Test
    fun `rotate rejects an expired token`() {
        val token = activeToken().copy(expiresAt = Instant.now().minusSeconds(60))
        whenever(refreshTokenRepository.findByTokenHash(any())).thenReturn(token)

        assertThrows<InvalidRefreshTokenException> { service.rotate("plaintext") }
        verify(refreshTokenRepository, never()).markRotated(any(), any())
    }

    @Test
    fun `rotate rejects an unknown token`() {
        whenever(refreshTokenRepository.findByTokenHash(any())).thenReturn(null)

        assertThrows<InvalidRefreshTokenException> { service.rotate("plaintext") }
        verify(refreshTokenRepository, never()).markRotated(any(), any())
    }

    @Test
    fun `revoke deletes the token by its hash`() {
        service.revoke("plaintext")

        verify(refreshTokenRepository).deleteByTokenHash(sha256Hex("plaintext"))
    }

    @Test
    fun `revokeAll deletes every token for the user`() {
        service.revokeAll(userId)

        verify(refreshTokenRepository).deleteAllByUserId(userId)
    }

    private fun activeToken() =
        RefreshToken(
            id = UUID.randomUUID(),
            userId = userId,
            tokenHash = "hash",
            expiresAt = Instant.now().plus(Duration.ofDays(30)),
        )

    private fun sha256Hex(value: String): String =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
}
