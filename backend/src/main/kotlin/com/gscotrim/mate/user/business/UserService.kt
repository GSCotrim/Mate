package com.gscotrim.mate.user.business

import com.gscotrim.mate.shared.exceptions.EmailAlreadyRegisteredException
import com.gscotrim.mate.shared.exceptions.InvalidCredentialsException
import com.gscotrim.mate.shared.exceptions.PasswordChangeNotAvailableException
import com.gscotrim.mate.shared.exceptions.UserNotFoundException
import com.gscotrim.mate.shared.security.JwtService
import com.gscotrim.mate.user.model.AuthTokens
import com.gscotrim.mate.user.model.dto.ChangePasswordRequest
import com.gscotrim.mate.user.model.dto.DeleteAccountRequest
import com.gscotrim.mate.user.model.ExternalAccount
import com.gscotrim.mate.user.model.UserCredentials
import com.gscotrim.mate.user.model.ExternalUserInfo
import com.gscotrim.mate.user.model.Provider
import com.gscotrim.mate.user.model.dto.LoginRequest
import com.gscotrim.mate.user.model.dto.OAuthExchangeRequest
import com.gscotrim.mate.user.model.dto.RegistrationRequest
import com.gscotrim.mate.user.model.dto.UserMeResponse
import com.gscotrim.mate.user.model.User
import com.gscotrim.mate.user.repository.ExternalAccountRepository
import com.gscotrim.mate.user.repository.UserRepository
import com.gscotrim.mate.user.security.ExternalIdentityExchanger
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class UserService(
    private val userRepository: UserRepository,
    private val externalAccountRepository: ExternalAccountRepository,
    private val refreshTokenService: RefreshTokenService,
    private val jwtService: JwtService,
    private val passwordEncoder: PasswordEncoder,
    private val externalIdentityExchanger: ExternalIdentityExchanger
) {
    private val log = LoggerFactory.getLogger(UserService::class.java)

    private val dummyPasswordHash by lazy { passwordEncoder.encode("timing-equalizer-not-a-real-password") }

    fun registerNewUser(registrationRequest: RegistrationRequest) {
        val email = registrationRequest.email.trim().lowercase()
        if (userRepository.existsByEmail(email)) {
            throw EmailAlreadyRegisteredException()
        }
        val user = User(UUID.randomUUID(), email, registrationRequest.name)
        val passwordHash = passwordEncoder.encode(registrationRequest.password)
        save(user, passwordHash)
        log.info("New user registered. userId={}", user.id)
    }

    fun loginUser(loginRequest: LoginRequest): AuthTokens {
        val email = loginRequest.email.trim().lowercase()
        val credentials = userRepository.getUserCredentialsBy(email)
        val passwordHash = credentials?.passwordHash
        if (credentials == null || passwordHash == null) {
            passwordEncoder.matches(loginRequest.password, dummyPasswordHash)
            log.debug("Login failed: no password account for given email")
            throw InvalidCredentialsException()
        }
        if (!passwordEncoder.matches(loginRequest.password, passwordHash)) {
            log.info("Login failed: incorrect password, userId={}", credentials.id)
            throw InvalidCredentialsException()
        }
        log.info("User authenticated via password, userId={}", credentials.id)
        return issueTokens(credentials.id)
    }

    @Transactional
    fun refresh(refreshToken: String): AuthTokens {
        val userId = refreshTokenService.rotate(refreshToken)
        log.info("Access token refreshed, userId={}", userId)
        return issueTokens(userId)
    }

    fun logout(refreshToken: String) {
        refreshTokenService.revoke(refreshToken)
    }

    fun getProfile(userId: UUID): UserMeResponse {
        val user = userRepository.findById(userId) ?: throw UserNotFoundException(userId)
        return UserMeResponse(name = user.name, email = user.email)
    }

    @Transactional
    fun updateName(userId: UUID, name: String): UserMeResponse {
        val user = userRepository.findById(userId) ?: throw UserNotFoundException(userId)
        val trimmedName = name.trim()
        userRepository.updateName(userId, trimmedName)
        log.info("Display name updated for userId={}", userId)
        return UserMeResponse(name = trimmedName, email = user.email)
    }

    fun logoutAll(userId: UUID) {
        refreshTokenService.revokeAll(userId)
        log.info("All sessions revoked, userId={}", userId)
    }

    fun findOrCreateDevUser(email: String, name: String): UUID =
        userRepository.getUserCredentialsBy(email)?.id
            ?: UUID.randomUUID().also { userRepository.save(User(it, email, name), passwordHash = null) }

    fun issueTokens(userId: UUID): AuthTokens =
        AuthTokens(
            accessToken = jwtService.generateToken(userId).value,
            refreshToken = refreshTokenService.issue(userId)
        )

    @Transactional
    fun changePassword(userId: UUID, request: ChangePasswordRequest) {
        val credentials = requireCredentials(userId, ::changePassword.name)
        val currentHash = credentials.passwordHash
            ?: run {
                log.info("Password change refused: account has no password (OAuth-only), userId={}", userId)
                throw PasswordChangeNotAvailableException()
            }
        if (!passwordEncoder.matches(request.currentPassword, currentHash)) {
            log.info("Password change failed: incorrect current password, userId={}", userId)
            throw InvalidCredentialsException()
        }
        val newHash = passwordEncoder.encode(request.newPassword)
        userRepository.updatePassword(userId, newHash)
        refreshTokenService.revokeAll(userId)
        log.info("Password changed for userId={}; all sessions revoked", userId)
    }

    @Transactional
    fun deleteAccount(userId: UUID, request: DeleteAccountRequest) {
        val credentials = requireCredentials(userId, ::deleteAccount.name)
        if (credentials.passwordHash != null) {
            val current = request.currentPassword
                ?: run {
                    log.info("Account deletion refused: currentPassword required for password user, userId={}", userId)
                    throw InvalidCredentialsException()
                }
            if (!passwordEncoder.matches(current, credentials.passwordHash)) {
                log.info("Account deletion failed: incorrect password, userId={}", userId)
                throw InvalidCredentialsException()
            }
        }
        userRepository.deleteById(userId)
        log.info("Account deleted for userId={}", userId)
    }

    private fun requireCredentials(userId: UUID, operation: String): UserCredentials =
        userRepository.getUserCredentialsBy(userId)
            ?: run {
                log.warn("{} called for unknown userId={}", operation, userId)
                throw InvalidCredentialsException()
            }

    @Transactional
    fun exchangeGoogleAuthorizationCode(request: OAuthExchangeRequest): AuthTokens {
        // Google network call MUST precede any repository access: Hibernate acquires its JDBC connection
        // lazily on first DB hit, so calling Google first avoids holding a pooled connection during it.
        val externalUserInfo = externalIdentityExchanger.exchange(
            platform = request.platform,
            code = request.code,
            codeVerifier = request.codeVerifier
        )
        val userId = authenticateExternalUser(externalUserInfo)
        return issueTokens(userId)
    }

    @Transactional
    fun authenticateExternalUser(userInfo: ExternalUserInfo): UUID {
        return loginIfLinked(userInfo.provider, userInfo.subjectId)
            ?: registerNewExternalUser(userInfo)
    }

    private fun loginIfLinked(provider: Provider, subjectId: String): UUID? {
        val userId = externalAccountRepository.findUserIdBy(provider, subjectId)
            ?: return null
        log.info("External user authenticated, userId={}, provider={}", userId, provider)
        return userId
    }

    private fun registerNewExternalUser(userInfo: ExternalUserInfo): UUID {
        val normalizedEmail = userInfo.email.trim().lowercase()
        if (userRepository.existsByEmail(normalizedEmail)) {
            log.info("External account refused: email already used by password account, provider={}", userInfo.provider)
            throw EmailAlreadyRegisteredException()
        }
        val newUser = User(UUID.randomUUID(), normalizedEmail, userInfo.name)
        userRepository.save(newUser, passwordHash = null)
        externalAccountRepository.save(ExternalAccount(newUser.id, userInfo.provider, userInfo.subjectId))
        log.info("New external user registered, userId={}, provider={}", newUser.id, userInfo.provider)
        return newUser.id
    }

    private fun save(user: User, passwordHash: String) {
        try {
            userRepository.save(user, passwordHash)
        } catch (e: DataIntegrityViolationException) {
            if (userRepository.existsByEmail(user.email)) {
                log.debug("Concurrent registration race detected, translating to EmailAlreadyRegisteredException")
                throw EmailAlreadyRegisteredException()
            }
            throw e
        }
    }
}
