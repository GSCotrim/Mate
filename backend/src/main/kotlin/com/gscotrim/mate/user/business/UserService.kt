package com.gscotrim.mate.user.business

import com.gscotrim.mate.shared.exceptions.EmailAlreadyRegisteredException
import com.gscotrim.mate.shared.exceptions.InvalidCredentialsException
import com.gscotrim.mate.shared.security.JwtService
import com.gscotrim.mate.shared.security.JwtToken
import com.gscotrim.mate.user.model.ExternalAccount
import com.gscotrim.mate.user.model.ExternalUserInfo
import com.gscotrim.mate.user.model.LoginRequest
import com.gscotrim.mate.user.model.RegistrationRequest
import com.gscotrim.mate.user.model.User
import com.gscotrim.mate.user.repository.ExternalAccountRepository
import com.gscotrim.mate.user.repository.UserRepository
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
    private val jwtService: JwtService,
    private val passwordEncoder: PasswordEncoder
) {
    private val log = LoggerFactory.getLogger(UserService::class.java)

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

    fun loginUser(loginRequest: LoginRequest): JwtToken {
        val email = loginRequest.email.trim().lowercase()
        val credentials = userRepository.getUserCredentialsBy(email)
            ?: run {
                log.debug("Login failed: no user for given email")
                throw InvalidCredentialsException()
            }
        val passwordHash = credentials.passwordHash
            ?: run {
                log.debug("Login failed: account has no password (OAuth-only), userId={}", credentials.id)
                throw InvalidCredentialsException()
            }
        if (!passwordEncoder.matches(loginRequest.password, passwordHash)) {
            log.info("Login failed: incorrect password, userId={}", credentials.id)
            throw InvalidCredentialsException()
        }
        log.info("User authenticated via password, userId={}", credentials.id)
        return jwtService.generateToken(credentials.id)
    }

    @Transactional
    fun authenticateExternalUser(userInfo: ExternalUserInfo): JwtToken {
        return loginIfLinked(userInfo.provider, userInfo.subjectId)
            ?: registerNewExternalUser(userInfo)
    }

    private fun loginIfLinked(provider: String, subjectId: String): JwtToken? {
        val userId = externalAccountRepository.findUserIdBy(provider, subjectId)
            ?: return null
        log.info("External user authenticated, userId={}, provider={}", userId, provider)
        return jwtService.generateToken(userId)
    }

    private fun registerNewExternalUser(userInfo: ExternalUserInfo): JwtToken {
        val normalizedEmail = userInfo.email.trim().lowercase()
        if (userRepository.existsByEmail(normalizedEmail)) {
            log.info("External account refused: email already used by password account, provider={}", userInfo.provider)
            throw EmailAlreadyRegisteredException()
        }
        val newUser = User(UUID.randomUUID(), normalizedEmail, userInfo.name)
        userRepository.save(newUser, passwordHash = null)
        externalAccountRepository.save(ExternalAccount(newUser.id, userInfo.provider, userInfo.subjectId))
        log.info("New external user registered, userId={}, provider={}", newUser.id, userInfo.provider)
        return jwtService.generateToken(newUser.id)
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
