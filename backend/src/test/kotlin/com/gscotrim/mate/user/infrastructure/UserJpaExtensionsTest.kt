package com.gscotrim.mate.user.infrastructure

import com.gscotrim.mate.user.model.User
import com.gscotrim.mate.user.model.UserCredentials
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.UUID

class UserJpaExtensionsTest {

    private val userId = UUID.randomUUID()
    private val userJpa = UserJpa(
        id = userId,
        email = "giovanni@mate.com",
        passwordHash = "hashed_password",
        name = "Giovanni",
        createdAt = Instant.EPOCH
    )

    @Test
    fun `toUser maps id, email and name`() {
        assertEquals(User(userId, "giovanni@mate.com", "Giovanni"), userJpa.toUser())
    }

    @Test
    fun `toUserCredentials maps id and passwordHash only`() {
        assertEquals(UserCredentials(userId, "hashed_password"), userJpa.toUserCredentials())
    }
}