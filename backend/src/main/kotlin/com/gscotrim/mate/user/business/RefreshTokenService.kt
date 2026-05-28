package com.gscotrim.mate.user.business

import com.gscotrim.mate.shared.exceptions.InvalidRefreshTokenException
import com.gscotrim.mate.user.model.RefreshToken
import com.gscotrim.mate.user.repository.RefreshTokenRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.UUID

@Service
class RefreshTokenService(
    private val refreshTokenRepository: RefreshTokenRepository,
) {
    companion object {
        private val TOKEN_TTL: Duration = Duration.ofDays(30)
        private val GRACE_WINDOW: Duration = Duration.ofSeconds(5)
        private const val TOKEN_BYTES = 32
    }

    private val log = LoggerFactory.getLogger(RefreshTokenService::class.java)
    private val secureRandom = SecureRandom()
    private val encoder = Base64.getUrlEncoder().withoutPadding()

    fun issue(userId: UUID): String {
        val plaintext = generatePlaintextToken()
        refreshTokenRepository.save(
            RefreshToken(
                id = UUID.randomUUID(),
                userId = userId,
                tokenHash = hash(plaintext),
                expiresAt = Instant.now().plus(TOKEN_TTL),
            )
        )
        return plaintext
    }

    @Transactional
    fun rotate(plaintext: String): UUID {
        val token = refreshTokenRepository.findByTokenHash(hash(plaintext))
            ?: run {
                log.debug("Refresh rejected: token not found")
                throw InvalidRefreshTokenException()
            }
        val now = Instant.now()
        if (token.expiresAt.isBefore(now)) {
            log.debug("Refresh rejected: token expired, userId={}", token.userId)
            throw InvalidRefreshTokenException()
        }

        val rotatedAt = token.rotatedAt
        when {
            rotatedAt == null ->
                refreshTokenRepository.markRotated(token.id, now)

            Duration.between(rotatedAt, now) > GRACE_WINDOW -> {
                log.info("Refresh rejected: token reused beyond grace window, userId={}", token.userId)
                throw InvalidRefreshTokenException()
            }
        }
        return token.userId
    }

    @Transactional
    fun revoke(plaintext: String) {
        refreshTokenRepository.deleteByTokenHash(hash(plaintext))
    }

    @Transactional
    fun revokeAll(userId: UUID) {
        refreshTokenRepository.deleteAllByUserId(userId)
    }

    private fun generatePlaintextToken(): String {
        val bytes = ByteArray(TOKEN_BYTES)
        secureRandom.nextBytes(bytes)
        return encoder.encodeToString(bytes)
    }

    private fun hash(plaintext: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(plaintext.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
