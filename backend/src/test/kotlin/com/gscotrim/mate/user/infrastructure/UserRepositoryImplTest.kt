package com.gscotrim.mate.user.infrastructure

import com.gscotrim.mate.user.model.User
import com.gscotrim.mate.user.model.UserCredentials
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.Optional
import java.util.UUID

class UserRepositoryImplTest {

    private val userJpaRepository = mock<UserJpaRepository>()
    private val repository = UserRepositoryImpl(userJpaRepository)

    private val userId = UUID.randomUUID()
    private val email = "giovanni@mate.com"
    private val userJpa = UserJpa(
        id = userId,
        email = email,
        passwordHash = "hashed_password",
        name = "Giovanni"
    )

    @Test
    fun `getUserCredentialsBy returns UserCredentials when found`() {
        whenever(userJpaRepository.findUserByEmail(email)).thenReturn(userJpa)

        assertEquals(UserCredentials(userId, "hashed_password"), repository.getUserCredentialsBy(email))
    }

    @Test
    fun `getUserCredentialsBy returns null when not found`() {
        whenever(userJpaRepository.findUserByEmail(email)).thenReturn(null)

        assertNull(repository.getUserCredentialsBy(email))
    }

    @Test
    fun `save persists a new UserJpa via JpaRepository`() {
        val user = User(id = UUID.randomUUID(), email = "new@example.com", name = "Giovanni")
        val passwordHash = "hashed_password"

        repository.save(user, passwordHash)

        val captor = argumentCaptor<UserJpa>()
        verify(userJpaRepository).saveAndFlush(captor.capture())
        assertEquals(user.id, captor.firstValue.id)
        assertEquals(user.email, captor.firstValue.email)
        assertEquals(user.name, captor.firstValue.name)
        assertEquals(passwordHash, captor.firstValue.passwordHash)
    }

    @Test
    fun `existsByEmail returns true when JpaRepository reports the email exists`() {
        whenever(userJpaRepository.existsByEmail(email)).thenReturn(true)

        assertTrue(repository.existsByEmail(email))
    }

    @Test
    fun `existsByEmail returns false when JpaRepository reports the email is unknown`() {
        whenever(userJpaRepository.existsByEmail(email)).thenReturn(false)

        assertFalse(repository.existsByEmail(email))
    }

    @Test
    fun `getUserCredentialsBy(id) returns UserCredentials when found`() {
        whenever(userJpaRepository.findById(userId)).thenReturn(Optional.of(userJpa))

        assertEquals(UserCredentials(userId, "hashed_password"), repository.getUserCredentialsBy(userId))
    }

    @Test
    fun `getUserCredentialsBy(id) returns null when not found`() {
        whenever(userJpaRepository.findById(userId)).thenReturn(Optional.empty())

        assertNull(repository.getUserCredentialsBy(userId))
    }

    @Test
    fun `updatePassword saves a UserJpa with the new password hash`() {
        whenever(userJpaRepository.findById(userId)).thenReturn(Optional.of(userJpa))

        repository.updatePassword(userId, "newHashed")

        val captor = argumentCaptor<UserJpa>()
        verify(userJpaRepository).saveAndFlush(captor.capture())
        assertEquals(userId, captor.firstValue.id)
        assertEquals(email, captor.firstValue.email)
        assertEquals("newHashed", captor.firstValue.passwordHash)
        assertEquals("Giovanni", captor.firstValue.name)
    }

    @Test
    fun `deleteById delegates to the JpaRepository`() {
        repository.deleteById(userId)

        verify(userJpaRepository).deleteById(userId)
    }
}