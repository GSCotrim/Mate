package com.gscotrim.mate.user.business

import com.gscotrim.mate.shared.exceptions.EmailAlreadyRegisteredException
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
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.dao.DataIntegrityViolationException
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

        val ordered = inOrder(userRepository, passwordEncoder)
        ordered.verify(userRepository).existsByEmail("new@example.com")
        ordered.verify(passwordEncoder).encode("Password1!")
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
        verify(userRepository).existsByEmail("new@example.com")
        verify(userRepository, never()).save(any(), any())
    }

    @Test
    fun `registerNewUser throws EmailAlreadyRegisteredException when email already exists`() {
        whenever(userRepository.existsByEmail("existing@example.com")).thenReturn(true)

        val ex = assertThrows<EmailAlreadyRegisteredException> {
            userService.registerNewUser(RegistrationRequest("Giovanni", "existing@example.com", "Password1!"))
        }
        assertEquals("Email already in use.", ex.message)
        verify(userRepository).existsByEmail("existing@example.com")
        verify(userRepository, never()).save(any(), any())
        verifyNoInteractions(passwordEncoder)
    }

    @Test
    fun `registerNewUser checks existence with normalized email`() {
        whenever(userRepository.existsByEmail("foo@example.com")).thenReturn(true)

        assertThrows<EmailAlreadyRegisteredException> {
            userService.registerNewUser(RegistrationRequest("Giovanni", "  Foo@Example.COM  ", "Password1!"))
        }
        verify(userRepository).existsByEmail("foo@example.com")
    }

    @Test
    fun `registerNewUser translates DataIntegrityViolationException to EmailAlreadyRegisteredException when email now exists`() {
        whenever(userRepository.existsByEmail("race@example.com"))
            .thenReturn(false)
            .thenReturn(true)
        whenever(passwordEncoder.encode("Password1!")).thenReturn("hashedPassword")
        whenever(userRepository.save(any(), eq("hashedPassword")))
            .thenThrow(DataIntegrityViolationException("constraint violation"))

        val ex = assertThrows<EmailAlreadyRegisteredException> {
            userService.registerNewUser(RegistrationRequest("Giovanni", "race@example.com", "Password1!"))
        }
        assertEquals("Email already in use.", ex.message)
        verify(userRepository, times(2)).existsByEmail("race@example.com")
    }

    @Test
    fun `registerNewUser rethrows DataIntegrityViolationException for non-email constraint violations`() {
        whenever(userRepository.existsByEmail("clean@example.com")).thenReturn(false)
        whenever(passwordEncoder.encode("Password1!")).thenReturn("hashedPassword")
        whenever(userRepository.save(any(), eq("hashedPassword")))
            .thenThrow(DataIntegrityViolationException("unrelated constraint"))

        val ex = assertThrows<DataIntegrityViolationException> {
            userService.registerNewUser(RegistrationRequest("Giovanni", "clean@example.com", "Password1!"))
        }
        assertEquals("unrelated constraint", ex.message)
    }

}