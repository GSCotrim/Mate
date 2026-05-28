package com.gscotrim.mate.user.infrastructure

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface RefreshTokenJpaRepository : JpaRepository<RefreshTokenJpa, UUID> {

    fun findByTokenHash(tokenHash: String): RefreshTokenJpa?

    fun deleteByTokenHash(tokenHash: String)

    fun deleteAllByUserId(userId: UUID)

}
