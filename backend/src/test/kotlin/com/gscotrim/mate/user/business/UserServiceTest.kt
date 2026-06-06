package com.gscotrim.mate.user.business

import com.gscotrim.mate.shared.exceptions.EmailAlreadyRegisteredException
import com.gscotrim.mate.shared.exceptions.InvalidCredentialsException
import com.gscotrim.mate.shared.exceptions.InvalidRefreshTokenException
import com.gscotrim.mate.shared.exceptions.OAuthExchangeFailedException
import com.gscotrim.mate.shared.exceptions.PasswordChangeNotAvailableException
import com.gscotrim.mate.shared.exceptions.UserNotFoundException
import com.gscotrim.mate.shared.security.JwtService
import com.gscotrim.mate.shared.security.JwtToken
import com.gscotrim.mate.user.model.AuthTokens
import com.gscotrim.mate.user.model.dto.ChangePasswordRequest
import com.gscotrim.mate.user.model.dto.DeleteAccountRequest
import com.gscotrim.mate.user.model.ExternalAccount
import com.gscotrim.mate.user.model.ExternalUserInfo
import com.gscotrim.mate.user.model.Provider
import com.gscotrim.mate.user.model.dto.LoginRequest
import com.gscotrim.mate.user.model.dto.OAuthExchangeRequest
import com.gscotrim.mate.user.model.Platform
import com.gscotrim.mate.user.model.dto.RegistrationRequest
import com.gscotrim.mate.user.model.User
import com.gscotrim.mate.user.model.UserCredentials
import com.gscotrim.mate.user.repository.ExternalAccountRepository
import com.gscotrim.mate.user.repository.UserRepository
import com.gscotrim.mate.user.security.ExternalIdentityExchanger
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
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
    private val externalAccountRepository = mock<ExternalAccountRepository>()
    private val refreshTokenService = mock<RefreshTokenService>()
    private val jwtService = mock<JwtService>()
    private val passwordEncoder = mock<PasswordEncoder>()
    private val externalIdentityExchanger = mock<ExternalIdentityExchanger>()
    private val userService =
        UserService(
            userRepository,
            externalAccountRepository,
            refreshTokenService,
            jwtService,
            passwordEncoder,
            externalIdentityExchanger,
        )

    private val userId = UUID.randomUUID()
    private val email = "giovanni@mate.com"
    private val rawPassword = "password123"
    private val hashedPassword = "hashed_password"
    private val credentials = UserCredentials(userId, hashedPassword)
    private val expectedToken = JwtToken("mocked.jwt.token")
    private val expectedRefreshToken = "refresh-token-plaintext"
    private val expectedTokens = AuthTokens(expectedToken.value, expectedRefreshToken)

    @Test
    fun `loginUser returns an access and refresh token pair when credentials are valid`() {
        whenever(userRepository.getUserCredentialsBy(email)).thenReturn(credentials)
        whenever(passwordEncoder.matches(rawPassword, hashedPassword)).thenReturn(true)
        whenever(jwtService.generateToken(userId)).thenReturn(expectedToken)
        whenever(refreshTokenService.issue(userId)).thenReturn(expectedRefreshToken)

        val tokens = userService.loginUser(LoginRequest(email, rawPassword))

        assertEquals(expectedTokens, tokens)
        verify(userRepository).getUserCredentialsBy(email)
        verify(passwordEncoder).matches(rawPassword, hashedPassword)
        verify(jwtService).generateToken(userId)
        verify(refreshTokenService).issue(userId)
    }

    @Test
    fun `loginUser throws InvalidCredentialsException when user does not exist`() {
        whenever(userRepository.getUserCredentialsBy(email)).thenReturn(null)

        val ex = assertThrows<InvalidCredentialsException> {
            userService.loginUser(LoginRequest(email, rawPassword))
        }
        assertEquals("Invalid email or password.", ex.message)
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
        whenever(refreshTokenService.issue(userId)).thenReturn(expectedRefreshToken)

        userService.loginUser(LoginRequest("  Giovanni@Mate.COM  ", rawPassword))

        verify(userRepository).getUserCredentialsBy(email)
    }

    @Test
    fun `loginUser performs a dummy password check for an unknown email to resist timing enumeration`() {
        whenever(userRepository.getUserCredentialsBy(email)).thenReturn(null)
        whenever(passwordEncoder.encode(any())).thenReturn("dummy-hash")

        assertThrows<InvalidCredentialsException> {
            userService.loginUser(LoginRequest(email, rawPassword))
        }
        verify(passwordEncoder).matches(eq(rawPassword), any<String>())
        verifyNoInteractions(jwtService, refreshTokenService)
    }

    @Test
    fun `loginUser performs a dummy password check for an OAuth-only account to resist timing enumeration`() {
        whenever(userRepository.getUserCredentialsBy(email)).thenReturn(UserCredentials(userId, null))
        whenever(passwordEncoder.encode(any())).thenReturn("dummy-hash")

        assertThrows<InvalidCredentialsException> {
            userService.loginUser(LoginRequest(email, rawPassword))
        }
        verify(passwordEncoder).matches(eq(rawPassword), any<String>())
        verifyNoInteractions(jwtService, refreshTokenService)
    }

    @Test
    fun `loginUser derives the dummy comparison hash from the password encoder`() {
        val encoder = mock<PasswordEncoder>()
        whenever(encoder.encode(any())).thenReturn("encoder-derived-dummy-hash")
        val service = UserService(
            userRepository,
            externalAccountRepository,
            refreshTokenService,
            jwtService,
            encoder,
            externalIdentityExchanger,
        )
        whenever(userRepository.getUserCredentialsBy(email)).thenReturn(null)

        assertThrows<InvalidCredentialsException> {
            service.loginUser(LoginRequest(email, rawPassword))
        }
        verify(encoder).matches(eq(rawPassword), eq("encoder-derived-dummy-hash"))
        verify(encoder, times(1)).encode(any())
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

    @Test
    fun `loginUser throws InvalidCredentialsException when stored password hash is null`() {
        whenever(userRepository.getUserCredentialsBy(email)).thenReturn(UserCredentials(userId, null))

        assertThrows<InvalidCredentialsException> {
            userService.loginUser(LoginRequest(email, rawPassword))
        }
    }

    @Test
    fun `authenticateExternalUser returns existing user id without touching users`() {
        whenever(externalAccountRepository.findUserIdBy(Provider.GOOGLE, "google-sub-1")).thenReturn(userId)

        val resolvedId = userService.authenticateExternalUser(ExternalUserInfo(Provider.GOOGLE, "google-sub-1", "user@example.com", "Giovanni"))

        assertEquals(userId, resolvedId)
        verifyNoInteractions(userRepository)
        verifyNoInteractions(jwtService)
    }

    @Test
    fun `authenticateExternalUser throws EmailAlreadyRegisteredException when email exists without identity`() {
        whenever(externalAccountRepository.findUserIdBy(Provider.GOOGLE, "google-sub-1")).thenReturn(null)
        whenever(userRepository.existsByEmail("user@example.com")).thenReturn(true)

        assertThrows<EmailAlreadyRegisteredException> {
            userService.authenticateExternalUser(ExternalUserInfo(Provider.GOOGLE, "google-sub-1", "user@example.com", "Giovanni"))
        }
        verify(userRepository, never()).save(any(), any())
        verify(externalAccountRepository, never()).save(any())
    }

    @Test
    fun `authenticateExternalUser creates new user and identity when neither exists`() {
        whenever(externalAccountRepository.findUserIdBy(Provider.GOOGLE, "google-sub-1")).thenReturn(null)
        whenever(userRepository.existsByEmail("user@example.com")).thenReturn(false)

        val resolvedId = userService.authenticateExternalUser(ExternalUserInfo(Provider.GOOGLE, "google-sub-1", "user@example.com", "Giovanni"))

        val userCaptor = argumentCaptor<User>()
        verify(userRepository).save(userCaptor.capture(), eq(null))
        assertEquals("user@example.com", userCaptor.firstValue.email)
        assertEquals("Giovanni", userCaptor.firstValue.name)
        assertEquals(userCaptor.firstValue.id, resolvedId)

        val accountCaptor = argumentCaptor<ExternalAccount>()
        verify(externalAccountRepository).save(accountCaptor.capture())
        assertEquals(userCaptor.firstValue.id, accountCaptor.firstValue.userId)
        assertEquals(Provider.GOOGLE, accountCaptor.firstValue.provider)
        assertEquals("google-sub-1", accountCaptor.firstValue.subjectId)
        verifyNoInteractions(jwtService)
    }

    @Test
    fun `authenticateExternalUser normalizes email before lookup and save`() {
        whenever(externalAccountRepository.findUserIdBy(Provider.GOOGLE, "google-sub-1")).thenReturn(null)
        whenever(userRepository.existsByEmail("user@example.com")).thenReturn(false)

        userService.authenticateExternalUser(ExternalUserInfo(Provider.GOOGLE, "google-sub-1", "  User@Example.COM  ", "Giovanni"))

        verify(userRepository).existsByEmail("user@example.com")
        val userCaptor = argumentCaptor<User>()
        verify(userRepository).save(userCaptor.capture(), eq(null))
        assertEquals("user@example.com", userCaptor.firstValue.email)
    }

    @Test
    fun `changePassword updates the hash for a password user with the correct current password`() {
        whenever(userRepository.getUserCredentialsBy(userId)).thenReturn(credentials)
        whenever(passwordEncoder.matches("oldPass1!", hashedPassword)).thenReturn(true)
        whenever(passwordEncoder.encode("NewPass1!")).thenReturn("newHashed")

        userService.changePassword(userId, ChangePasswordRequest("oldPass1!", "NewPass1!"))

        verify(userRepository).updatePassword(userId, "newHashed")
        verify(refreshTokenService).revokeAll(userId)
    }

    @Test
    fun `changePassword throws InvalidCredentialsException when user not found`() {
        whenever(userRepository.getUserCredentialsBy(userId)).thenReturn(null)

        assertThrows<InvalidCredentialsException> {
            userService.changePassword(userId, ChangePasswordRequest("oldPass1!", "NewPass1!"))
        }
        verify(userRepository, never()).updatePassword(any(), any())
    }

    @Test
    fun `changePassword throws PasswordChangeNotAvailableException for OAuth-only user`() {
        whenever(userRepository.getUserCredentialsBy(userId)).thenReturn(UserCredentials(userId, null))

        assertThrows<PasswordChangeNotAvailableException> {
            userService.changePassword(userId, ChangePasswordRequest("oldPass1!", "NewPass1!"))
        }
        verify(userRepository, never()).updatePassword(any(), any())
        verifyNoInteractions(passwordEncoder)
    }

    @Test
    fun `changePassword throws InvalidCredentialsException when current password is wrong`() {
        whenever(userRepository.getUserCredentialsBy(userId)).thenReturn(credentials)
        whenever(passwordEncoder.matches("wrongPass!", hashedPassword)).thenReturn(false)

        assertThrows<InvalidCredentialsException> {
            userService.changePassword(userId, ChangePasswordRequest("wrongPass!", "NewPass1!"))
        }
        verify(userRepository, never()).updatePassword(any(), any())
        verify(passwordEncoder, never()).encode(any())
    }

    @Test
    fun `deleteAccount deletes a password user when current password is correct`() {
        whenever(userRepository.getUserCredentialsBy(userId)).thenReturn(credentials)
        whenever(passwordEncoder.matches("rightPass!", hashedPassword)).thenReturn(true)

        userService.deleteAccount(userId, DeleteAccountRequest("rightPass!"))

        verify(userRepository).deleteById(userId)
    }

    @Test
    fun `deleteAccount throws InvalidCredentialsException for password user without currentPassword`() {
        whenever(userRepository.getUserCredentialsBy(userId)).thenReturn(credentials)

        assertThrows<InvalidCredentialsException> {
            userService.deleteAccount(userId, DeleteAccountRequest(currentPassword = null))
        }
        verify(userRepository, never()).deleteById(any())
        verify(passwordEncoder, never()).matches(any(), any())
    }

    @Test
    fun `deleteAccount throws InvalidCredentialsException when password is wrong`() {
        whenever(userRepository.getUserCredentialsBy(userId)).thenReturn(credentials)
        whenever(passwordEncoder.matches("wrongPass!", hashedPassword)).thenReturn(false)

        assertThrows<InvalidCredentialsException> {
            userService.deleteAccount(userId, DeleteAccountRequest("wrongPass!"))
        }
        verify(userRepository, never()).deleteById(any())
    }

    @Test
    fun `deleteAccount deletes an OAuth-only user without requiring a password`() {
        whenever(userRepository.getUserCredentialsBy(userId)).thenReturn(UserCredentials(userId, null))

        userService.deleteAccount(userId, DeleteAccountRequest(currentPassword = null))

        verify(userRepository).deleteById(userId)
        verifyNoInteractions(passwordEncoder)
    }

    @Test
    fun `deleteAccount ignores currentPassword for OAuth-only user`() {
        whenever(userRepository.getUserCredentialsBy(userId)).thenReturn(UserCredentials(userId, null))

        userService.deleteAccount(userId, DeleteAccountRequest("ignored"))

        verify(userRepository).deleteById(userId)
        verifyNoInteractions(passwordEncoder)
    }

    @Test
    fun `deleteAccount throws InvalidCredentialsException when user not found`() {
        whenever(userRepository.getUserCredentialsBy(userId)).thenReturn(null)

        assertThrows<InvalidCredentialsException> {
            userService.deleteAccount(userId, DeleteAccountRequest("anything"))
        }
        verify(userRepository, never()).deleteById(any())
    }

    @Test
    fun `refresh rotates the presented token and issues a new pair`() {
        whenever(refreshTokenService.rotate("old-refresh")).thenReturn(userId)
        whenever(jwtService.generateToken(userId)).thenReturn(expectedToken)
        whenever(refreshTokenService.issue(userId)).thenReturn(expectedRefreshToken)

        val tokens = userService.refresh("old-refresh")

        assertEquals(expectedTokens, tokens)
        val ordered = inOrder(refreshTokenService, jwtService)
        ordered.verify(refreshTokenService).rotate("old-refresh")
        ordered.verify(jwtService).generateToken(userId)
        ordered.verify(refreshTokenService).issue(userId)
    }

    @Test
    fun `refresh propagates InvalidRefreshTokenException and issues nothing`() {
        whenever(refreshTokenService.rotate("bad-token")).thenThrow(InvalidRefreshTokenException())

        assertThrows<InvalidRefreshTokenException> {
            userService.refresh("bad-token")
        }
        verify(refreshTokenService, never()).issue(any())
        verifyNoInteractions(jwtService)
    }

    @Test
    fun `getProfile returns the name and email of the user`() {
        whenever(userRepository.findById(userId)).thenReturn(User(userId, email, "Dev User"))

        val profile = userService.getProfile(userId)

        assertEquals("Dev User", profile.name)
        assertEquals(email, profile.email)
    }

    @Test
    fun `getProfile throws UserNotFoundException when the user is absent`() {
        whenever(userRepository.findById(userId)).thenReturn(null)

        assertThrows<UserNotFoundException> {
            userService.getProfile(userId)
        }
    }

    @Test
    fun `updateName persists the trimmed name and returns the updated profile`() {
        whenever(userRepository.findById(userId)).thenReturn(User(userId, email, "Old Name"))

        val profile = userService.updateName(userId, "  New Name  ")

        verify(userRepository).updateName(userId, "New Name")
        assertEquals("New Name", profile.name)
        assertEquals(email, profile.email)
    }

    @Test
    fun `updateName throws UserNotFoundException when the user is absent`() {
        whenever(userRepository.findById(userId)).thenReturn(null)

        assertThrows<UserNotFoundException> {
            userService.updateName(userId, "New Name")
        }
        verify(userRepository, never()).updateName(any(), any())
    }

    @Test
    fun `logout revokes the presented refresh token`() {
        userService.logout("some-refresh")

        verify(refreshTokenService).revoke("some-refresh")
    }

    @Test
    fun `logoutAll revokes every refresh token for the user`() {
        userService.logoutAll(userId)

        verify(refreshTokenService).revokeAll(userId)
    }

    @Test
    fun `exchangeGoogleAuthorizationCode issues tokens for existing identity without touching users`() {
        val externalInfo = ExternalUserInfo(Provider.GOOGLE, "google-sub-1", "user@example.com", "Giovanni")
        whenever(externalIdentityExchanger.exchange(Platform.ANDROID, "auth-code", "verifier"))
            .thenReturn(externalInfo)
        whenever(externalAccountRepository.findUserIdBy(Provider.GOOGLE, "google-sub-1")).thenReturn(userId)
        whenever(jwtService.generateToken(userId)).thenReturn(expectedToken)
        whenever(refreshTokenService.issue(userId)).thenReturn(expectedRefreshToken)

        val tokens = userService.exchangeGoogleAuthorizationCode(OAuthExchangeRequest("auth-code", "verifier", Platform.ANDROID))

        assertEquals(expectedTokens, tokens)
        verifyNoInteractions(userRepository)
    }

    @Test
    fun `exchangeGoogleAuthorizationCode provisions a new user when the identity is new`() {
        val externalInfo = ExternalUserInfo(Provider.GOOGLE, "google-sub-1", "new@example.com", "Giovanni")
        whenever(externalIdentityExchanger.exchange(Platform.ANDROID, "auth-code", "verifier"))
            .thenReturn(externalInfo)
        whenever(externalAccountRepository.findUserIdBy(Provider.GOOGLE, "google-sub-1")).thenReturn(null)
        whenever(userRepository.existsByEmail("new@example.com")).thenReturn(false)
        whenever(jwtService.generateToken(any())).thenReturn(expectedToken)
        whenever(refreshTokenService.issue(any())).thenReturn(expectedRefreshToken)

        val tokens = userService.exchangeGoogleAuthorizationCode(OAuthExchangeRequest("auth-code", "verifier", Platform.ANDROID))

        assertEquals(expectedTokens, tokens)
        val userCaptor = argumentCaptor<User>()
        verify(userRepository).save(userCaptor.capture(), eq(null))
        assertEquals("new@example.com", userCaptor.firstValue.email)
    }

    @Test
    fun `exchangeGoogleAuthorizationCode propagates EmailAlreadyRegisteredException without issuing tokens`() {
        val externalInfo = ExternalUserInfo(Provider.GOOGLE, "google-sub-1", "user@example.com", "Giovanni")
        whenever(externalIdentityExchanger.exchange(Platform.ANDROID, "auth-code", "verifier"))
            .thenReturn(externalInfo)
        whenever(externalAccountRepository.findUserIdBy(Provider.GOOGLE, "google-sub-1")).thenReturn(null)
        whenever(userRepository.existsByEmail("user@example.com")).thenReturn(true)

        assertThrows<EmailAlreadyRegisteredException> {
            userService.exchangeGoogleAuthorizationCode(OAuthExchangeRequest("auth-code", "verifier", Platform.ANDROID))
        }
        verifyNoInteractions(jwtService)
        verify(refreshTokenService, never()).issue(any())
    }

    @Test
    fun `exchangeGoogleAuthorizationCode propagates OAuthExchangeFailedException from the client`() {
        whenever(externalIdentityExchanger.exchange(Platform.ANDROID, "bad-code", "verifier"))
            .thenThrow(OAuthExchangeFailedException())

        assertThrows<OAuthExchangeFailedException> {
            userService.exchangeGoogleAuthorizationCode(OAuthExchangeRequest("bad-code", "verifier", Platform.ANDROID))
        }
        verifyNoInteractions(userRepository)
        verifyNoInteractions(externalAccountRepository)
        verifyNoInteractions(jwtService)
        verify(refreshTokenService, never()).issue(any())
    }

    @Test
    fun `exchangeGoogleAuthorizationCode calls Google before touching any repository`() {
        val externalInfo = ExternalUserInfo(Provider.GOOGLE, "google-sub-1", "user@example.com", "Giovanni")
        whenever(externalIdentityExchanger.exchange(Platform.ANDROID, "auth-code", "verifier"))
            .thenReturn(externalInfo)
        whenever(externalAccountRepository.findUserIdBy(Provider.GOOGLE, "google-sub-1")).thenReturn(userId)
        whenever(jwtService.generateToken(userId)).thenReturn(expectedToken)
        whenever(refreshTokenService.issue(userId)).thenReturn(expectedRefreshToken)

        userService.exchangeGoogleAuthorizationCode(OAuthExchangeRequest("auth-code", "verifier", Platform.ANDROID))

        val ordered = inOrder(externalIdentityExchanger, externalAccountRepository, userRepository, refreshTokenService)
        ordered.verify(externalIdentityExchanger).exchange(Platform.ANDROID, "auth-code", "verifier")
        ordered.verify(externalAccountRepository).findUserIdBy(Provider.GOOGLE, "google-sub-1")
        verifyNoInteractions(userRepository)
    }

    @Test
    fun `findOrCreateDevUser returns the existing user id when the dev email is already present`() {
        whenever(userRepository.getUserCredentialsBy("dev@mate.local")).thenReturn(UserCredentials(userId, null))

        val resolvedId = userService.findOrCreateDevUser("dev@mate.local", "Dev User")

        assertEquals(userId, resolvedId)
        verify(userRepository, never()).save(any(), any())
    }

    @Test
    fun `findOrCreateDevUser creates a no-password user and returns the new id when the dev email is absent`() {
        whenever(userRepository.getUserCredentialsBy("dev@mate.local")).thenReturn(null)

        val resolvedId = userService.findOrCreateDevUser("dev@mate.local", "Dev User")

        val userCaptor = argumentCaptor<User>()
        verify(userRepository).save(userCaptor.capture(), eq(null))
        assertEquals("dev@mate.local", userCaptor.firstValue.email)
        assertEquals("Dev User", userCaptor.firstValue.name)
        assertEquals(userCaptor.firstValue.id, resolvedId)
        verifyNoInteractions(externalAccountRepository)
    }

    @Test
    fun `exchangeGoogleAuthorizationCode is @Transactional with REQUIRED propagation and read-write semantics`() {
        val method = UserService::class.java.getMethod(
            "exchangeGoogleAuthorizationCode",
            OAuthExchangeRequest::class.java,
        )
        val annotation = method.getAnnotation(org.springframework.transaction.annotation.Transactional::class.java)
        assertNotNull(annotation, "exchangeGoogleAuthorizationCode must be @Transactional")
        assertEquals(
            org.springframework.transaction.annotation.Propagation.REQUIRED,
            annotation.propagation,
            "exchangeGoogleAuthorizationCode must use REQUIRED propagation so the inner @Transactional joins it",
        )
        assertFalse(
            annotation.readOnly,
            "exchangeGoogleAuthorizationCode writes (user + refresh-token rows); must not be readOnly",
        )
    }

}