package com.gscotrim.mate.user.infrastructure

import com.gscotrim.mate.user.model.RefreshToken
import com.gscotrim.mate.user.repository.RefreshTokenRepository
import org.springframework.stereotype.Repository
import java.time.Instant
import java.util.UUID

@Repository
class RefreshTokenRepositoryImpl(
    private val refreshTokenJpaRepository: RefreshTokenJpaRepository
) : RefreshTokenRepository {

    override fun save(token: RefreshToken) {
        refreshTokenJpaRepository.saveAndFlush(
            RefreshTokenJpa(
                id = token.id,
                userId = token.userId,
                tokenHash = token.tokenHash,
                expiresAt = token.expiresAt,
                rotatedAt = token.rotatedAt,
            )
        )
    }

    override fun findByTokenHash(tokenHash: String): RefreshToken? {
        return refreshTokenJpaRepository.findByTokenHash(tokenHash)?.toRefreshToken()
    }

    override fun markRotated(id: UUID, rotatedAt: Instant) {
        val existing = refreshTokenJpaRepository.findById(id).orElseThrow {
            IllegalStateException("Refresh token not found: $id")
        }
        existing.rotatedAt = rotatedAt
        refreshTokenJpaRepository.saveAndFlush(existing)
    }

    override fun deleteByTokenHash(tokenHash: String) {
        refreshTokenJpaRepository.deleteByTokenHash(tokenHash)
    }

    override fun deleteAllByUserId(userId: UUID) {
        refreshTokenJpaRepository.deleteAllByUserId(userId)
    }
}

private fun RefreshTokenJpa.toRefreshToken() =
    RefreshToken(
        id = id,
        userId = userId,
        tokenHash = tokenHash,
        expiresAt = expiresAt,
        rotatedAt = rotatedAt,
    )
