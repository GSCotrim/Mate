package com.gscotrim.mate.user.repository

import com.gscotrim.mate.user.model.User
import com.gscotrim.mate.user.model.UserCredentials
import java.util.UUID

interface UserRepository {
    fun save(user: User, passwordHash: String?)

    fun getUserCredentialsBy(email: String): UserCredentials?

    fun getUserCredentialsBy(id: UUID): UserCredentials?

    fun findById(id: UUID): User?

    fun existsByEmail(email: String): Boolean

    fun updateName(userId: UUID, name: String)

    fun updatePassword(userId: UUID, passwordHash: String)

    fun deleteById(userId: UUID)
}
