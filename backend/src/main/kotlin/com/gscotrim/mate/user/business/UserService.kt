package com.gscotrim.mate.user.business

import com.gscotrim.mate.shared.exceptions.InvalidCredentialsException
import com.gscotrim.mate.shared.security.JwtService
import com.gscotrim.mate.shared.security.JwtToken
import com.gscotrim.mate.user.model.LoginRequest
import com.gscotrim.mate.user.model.RegistrationRequest
import com.gscotrim.mate.user.model.User
import com.gscotrim.mate.user.repository.UserRepository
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
        val user = User(UUID.randomUUID(), email, registrationRequest.name)
        val passwordHash = passwordEncoder.encode(registrationRequest.password)
        userRepository.save(user, passwordHash)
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
}
