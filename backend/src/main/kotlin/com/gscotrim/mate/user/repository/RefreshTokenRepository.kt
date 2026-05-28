package com.gscotrim.mate.user.repository

import com.gscotrim.mate.user.model.RefreshToken
import java.time.Instant
import java.util.UUID

interface RefreshTokenRepository {

    fun save(token: RefreshToken)

    fun findByTokenHash(tokenHash: String): RefreshToken?

    fun markRotated(id: UUID, rotatedAt: Instant)

    fun deleteByTokenHash(tokenHash: String)

    fun deleteAllByUserId(userId: UUID)

}
