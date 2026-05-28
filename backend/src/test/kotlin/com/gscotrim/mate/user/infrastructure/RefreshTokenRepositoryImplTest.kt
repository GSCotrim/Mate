package com.gscotrim.mate.user.infrastructure

import com.gscotrim.mate.user.model.RefreshToken
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Instant
import java.util.Optional
import java.util.UUID

class RefreshTokenRepositoryImplTest {

    private val jpaRepository = mock<RefreshTokenJpaRepository>()
    private val repository = RefreshTokenRepositoryImpl(jpaRepository)

    private val tokenId = UUID.randomUUID()
    private val userId = UUID.randomUUID()
    private val tokenHash = "abc123hash"
    private val expiresAt = Instant.now().plusSeconds(3600)

    @Test
    fun `save persists a new RefreshTokenJpa`() {
        repository.save(RefreshToken(tokenId, userId, tokenHash, expiresAt))

        val captor = argumentCaptor<RefreshTokenJpa>()
        verify(jpaRepository).saveAndFlush(captor.capture())
        assertEquals(tokenId, captor.firstValue.id)
        assertEquals(userId, captor.firstValue.userId)
        assertEquals(tokenHash, captor.firstValue.tokenHash)
        assertEquals(expiresAt, captor.firstValue.expiresAt)
        assertNull(captor.firstValue.rotatedAt)
    }

    @Test
    fun `findByTokenHash returns the mapped token when found`() {
        whenever(jpaRepository.findByTokenHash(tokenHash))
            .thenReturn(RefreshTokenJpa(tokenId, userId, tokenHash, expiresAt))

        assertEquals(RefreshToken(tokenId, userId, tokenHash, expiresAt), repository.findByTokenHash(tokenHash))
    }

    @Test
    fun `findByTokenHash returns null when not found`() {
        whenever(jpaRepository.findByTokenHash(tokenHash)).thenReturn(null)

        assertNull(repository.findByTokenHash(tokenHash))
    }

    @Test
    fun `markRotated loads the row, sets rotatedAt, and saves`() {
        whenever(jpaRepository.findById(tokenId))
            .thenReturn(Optional.of(RefreshTokenJpa(tokenId, userId, tokenHash, expiresAt)))
        val rotatedAt = Instant.now()

        repository.markRotated(tokenId, rotatedAt)

        val captor = argumentCaptor<RefreshTokenJpa>()
        verify(jpaRepository).saveAndFlush(captor.capture())
        assertEquals(tokenId, captor.firstValue.id)
        assertEquals(rotatedAt, captor.firstValue.rotatedAt)
    }

    @Test
    fun `deleteByTokenHash delegates to the JpaRepository`() {
        repository.deleteByTokenHash(tokenHash)

        verify(jpaRepository).deleteByTokenHash(tokenHash)
    }

    @Test
    fun `deleteAllByUserId delegates to the JpaRepository`() {
        repository.deleteAllByUserId(userId)

        verify(jpaRepository).deleteAllByUserId(userId)
    }
}
