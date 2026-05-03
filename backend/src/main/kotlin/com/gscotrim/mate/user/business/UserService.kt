package com.gscotrim.mate.user.business

import com.gscotrim.mate.shared.exceptions.EmailAlreadyRegisteredException
import com.gscotrim.mate.shared.exceptions.InvalidCredentialsException
import com.gscotrim.mate.shared.security.JwtService
import com.gscotrim.mate.shared.security.JwtToken
import com.gscotrim.mate.user.model.LoginRequest
import com.gscotrim.mate.user.model.RegistrationRequest
import com.gscotrim.mate.user.model.User
import com.gscotrim.mate.user.repository.UserRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class UserService(
    private val userRepository: UserRepository,
    private val jwtService: JwtService,
    private val passwordEncoder: PasswordEncoder
) {

    fun registerNewUser(registrationRequest: RegistrationRequest) {
        val email = registrationRequest.email.trim().lowercase()
        if (userRepository.existsByEmail(email)) {
            throw EmailAlreadyRegisteredException()
        }
        val user = User(UUID.randomUUID(), email, registrationRequest.name)
        val passwordHash = passwordEncoder.encode(registrationRequest.password)
        save(user, passwordHash)
    }

    fun loginUser(loginRequest: LoginRequest): JwtToken {
        val email = loginRequest.email.trim().lowercase()
        val credentials = userRepository.getUserCredentialsBy(email)
            ?: throw InvalidCredentialsException()
        if (!passwordEncoder.matches(loginRequest.password, credentials.passwordHash)) {
            throw InvalidCredentialsException()
        }
        return jwtService.generateToken(credentials.id)
    }

    private fun save(user: User, passwordHash: String) {
        try {
            userRepository.save(user, passwordHash)
        } catch (e: DataIntegrityViolationException) {
            if (userRepository.existsByEmail(user.email)) {
                throw EmailAlreadyRegisteredException()
            }
            throw e
        }
    }
}
