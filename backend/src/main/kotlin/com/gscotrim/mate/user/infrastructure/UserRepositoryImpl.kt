package com.gscotrim.mate.user.infrastructure

import com.gscotrim.mate.user.model.User
import com.gscotrim.mate.user.model.UserCredentials
import com.gscotrim.mate.user.repository.UserRepository
import org.springframework.stereotype.Repository

@Repository
class UserRepositoryImpl(
    private val userJpaRepository: UserJpaRepository
) : UserRepository {
    override fun save(user: User, passwordHash: String?) {
        val userJpa = UserJpa(
            id = user.id,
            email = user.email,
            passwordHash = passwordHash,
            name = user.name,
        )

        userJpaRepository.saveAndFlush(userJpa)
    }

    override fun getUserCredentialsBy(email: String): UserCredentials? {
        return userJpaRepository.findUserByEmail(email)?.toUserCredentials()
    }

    override fun existsByEmail(email: String): Boolean {
        return userJpaRepository.existsByEmail(email)
    }
}