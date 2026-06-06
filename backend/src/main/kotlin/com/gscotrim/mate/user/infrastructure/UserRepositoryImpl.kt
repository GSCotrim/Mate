package com.gscotrim.mate.user.infrastructure

import com.gscotrim.mate.user.model.User
import com.gscotrim.mate.user.model.UserCredentials
import com.gscotrim.mate.user.repository.UserRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class UserRepositoryImpl(
    private val userJpaRepository: UserJpaRepository
) : UserRepository {
    override fun save(user: User, passwordHash: String?) {
        val userJpa = UserJpa(
            id = user.id,
            email = user.email,
            passwordHash = passwordHash,
            name = user.name
        )

        userJpaRepository.saveAndFlush(userJpa)
    }

    override fun getUserCredentialsBy(email: String): UserCredentials? {
        return userJpaRepository.findUserByEmail(email)?.toUserCredentials()
    }

    override fun getUserCredentialsBy(id: UUID): UserCredentials? {
        return userJpaRepository.findById(id).orElse(null)?.toUserCredentials()
    }

    override fun findById(id: UUID): User? {
        return userJpaRepository.findById(id).orElse(null)?.toUser()
    }

    override fun existsByEmail(email: String): Boolean {
        return userJpaRepository.existsByEmail(email)
    }

    override fun updateName(userId: UUID, name: String) {
        val existing = userJpaRepository.findById(userId).orElseThrow {
            IllegalStateException("User not found: $userId")
        }
        userJpaRepository.saveAndFlush(
            UserJpa(
                id = existing.id,
                email = existing.email,
                passwordHash = existing.passwordHash,
                name = name
            )
        )
    }

    override fun updatePassword(userId: UUID, passwordHash: String) {
        val existing = userJpaRepository.findById(userId).orElseThrow {
            IllegalStateException("User not found: $userId")
        }
        userJpaRepository.saveAndFlush(
            UserJpa(
                id = existing.id,
                email = existing.email,
                passwordHash = passwordHash,
                name = existing.name
            )
        )
    }

    override fun deleteById(userId: UUID) {
        userJpaRepository.deleteById(userId)
    }
}