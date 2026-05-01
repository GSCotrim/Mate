package com.gscotrim.mate.user.business

import com.gscotrim.mate.shared.exceptions.InvalidCredentialsException
import com.gscotrim.mate.shared.security.JwtService
import com.gscotrim.mate.shared.security.JwtToken
import com.gscotrim.mate.user.model.LoginRequest
import com.gscotrim.mate.user.model.RegistrationRequest
import com.gscotrim.mate.user.model.User
import com.gscotrim.mate.user.model.UserCredentials
import com.gscotrim.mate.user.repository.UserRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.UUID

class UserServiceTest {

    private val userRepository = mock<UserRepository>()
    private val jwtService = mock<JwtService>()
    private val passwordEncoder = mock<PasswordEncoder>()
    private val userService = UserService(userRepository, jwtService, passwordEncoder)

    private val userId = UUID.randomUUID()
    private val email = "giovanni@mate.com"
    private val rawPassword = "password123"
    private val hashedPassword = "hashed_password"
    private val credentials = UserCredentials(userId, hashedPassword)
    private val expectedToken = JwtToken("mocked.jwt.token")

    @Test
    fun `loginUser returns a token for the authenticated user when credentials are valid`() {
        whenever(userRepository.getUserCredentialsBy(email)).thenReturn(credentials)
        whenever(passwordEncoder.matches(rawPassword, hashedPassword)).thenReturn(true)
        whenever(jwtService.generateToken(userId)).thenReturn(expectedToken)

        val token = userService.loginUser(LoginRequest(email, rawPassword))

        assertEquals(expectedToken, token)
        verify(userRepository).getUserCredentialsBy(email)
        verify(passwordEncoder).matches(rawPassword, hashedPassword)
        verify(jwtService).generateToken(userId)
    }

    @Test
    fun `loginUser throws InvalidCredentialsException when user does not exist`() {
        whenever(userRepository.getUserCredentialsBy(email)).thenReturn(null)

        val ex = assertThrows<InvalidCredentialsException> {
            userService.loginUser(LoginRequest(email, rawPassword))
        }
        assertEquals("Invalid email or password.", ex.message)
        verify(passwordEncoder, never()).matches(any(), any())
    }

    @Test
    fun `loginUser throws InvalidCredentialsException when password is wrong`() {
        whenever(userRepository.getUserCredentialsBy(email)).thenReturn(credentials)
        whenever(passwordEncoder.matches(rawPassword, hashedPassword)).thenReturn(false)

        val ex = assertThrows<InvalidCredentialsException> {
            userService.loginUser(LoginRequest(email, rawPassword))
        }
        assertEquals("Invalid email or password.", ex.message)
    }

    @Test
    fun `loginUser normalizes email to lowercase and trims whitespace before lookup`() {
        whenever(userRepository.getUserCredentialsBy(email)).thenReturn(credentials)
        whenever(passwordEncoder.matches(rawPassword, hashedPassword)).thenReturn(true)
        whenever(jwtService.generateToken(userId)).thenReturn(expectedToken)

        userService.loginUser(LoginRequest("  Giovanni@Mate.COM  ", rawPassword))

        verify(userRepository).getUserCredentialsBy(email)
    }

    @Test
    fun `registerNewUser hashes password and saves user`() {
        whenever(passwordEncoder.encode("Password1!")).thenReturn("hashedPassword")

        userService.registerNewUser(RegistrationRequest("Giovanni", "new@example.com", "Password1!"))

        val captor = argumentCaptor<User>()
        verify(userRepository).save(captor.capture(), eq("hashedPassword"))
        assertEquals("new@example.com", captor.firstValue.email)
        assertEquals("Giovanni", captor.firstValue.name)
    }

    @Test
    fun `registerNewUser normalizes email to lowercase and trims whitespace`() {
        whenever(passwordEncoder.encode("Password1!")).thenReturn("hashedPassword")

        userService.registerNewUser(RegistrationRequest("Giovanni", "  Foo@Example.COM  ", "Password1!"))

        val captor = argumentCaptor<User>()
        verify(userRepository).save(captor.capture(), eq("hashedPassword"))
        assertEquals("foo@example.com", captor.firstValue.email)
    }

    @Test
    fun `registerNewUser propagates exception from password encoder`() {
        whenever(passwordEncoder.encode("Password1!")).thenThrow(RuntimeException("encoding failed"))

        val ex = assertThrows<RuntimeException> {
            userService.registerNewUser(RegistrationRequest("Giovanni", "new@example.com", "Password1!"))
        }
        assertEquals("encoding failed", ex.message)
        verifyNoInteractions(userRepository)
    }

}