package com.gscotrim.mate.user.repository

import com.gscotrim.mate.user.model.User
import com.gscotrim.mate.user.model.UserCredentials

interface UserRepository {

    fun save(user: User, passwordHash: String?)

    fun getUserCredentialsBy(email: String): UserCredentials?

    fun existsByEmail(email: String): Boolean

}
