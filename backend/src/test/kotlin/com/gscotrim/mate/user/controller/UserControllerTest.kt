package com.gscotrim.mate.user.controller

import com.gscotrim.mate.shared.config.SecurityConfig
import com.gscotrim.mate.shared.exceptions.EmailAlreadyRegisteredException
import com.gscotrim.mate.shared.exceptions.InvalidCredentialsException
import com.gscotrim.mate.shared.exceptions.InvalidRefreshTokenException
import com.gscotrim.mate.shared.exceptions.OAuthExchangeFailedException
import com.gscotrim.mate.shared.exceptions.PasswordChangeNotAvailableException
import com.gscotrim.mate.shared.security.JwtService
import com.gscotrim.mate.user.business.UserService
import com.gscotrim.mate.user.model.AuthTokens
import com.gscotrim.mate.user.model.dto.ChangePasswordRequest
import com.gscotrim.mate.user.model.dto.DeleteAccountRequest
import com.gscotrim.mate.user.model.dto.LoginRequest
import com.gscotrim.mate.user.model.dto.OAuthExchangeRequest
import com.gscotrim.mate.user.model.Platform
import com.gscotrim.mate.user.model.dto.RegistrationRequest
import com.gscotrim.mate.user.model.dto.UserMeResponse
import com.gscotrim.mate.user.model.dto.UserValidationLimits.NAME_MAX_LENGTH
import org.hamcrest.Matchers
import org.junit.jupiter.api.Test
import org.mockito.kotlin.eq
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.TestPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post
import java.util.UUID

@WebMvcTest(UserController::class)
@Import(SecurityConfig::class)
@TestPropertySource(properties = ["app.auth.password-enabled=true"])
class UserControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var userService: UserService

    @MockitoBean // required by JwtAuthFilter, which SecurityConfig pulls in
    private lateinit var jwtService: JwtService

    @Test
    fun `register returns 201 for valid registration`() {
        mockMvc.post("/api/v1/users/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "Giovanni", "email": "new@example.com", "password": "Password1!"}"""
        }.andExpect {
            status { isCreated() }
            content { string("") }
        }
        verify(userService).registerNewUser(RegistrationRequest("Giovanni", "new@example.com", "Password1!"))
    }

    @Test
    fun `register returns 400 when name is blank`() {
        mockMvc.post("/api/v1/users/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "", "email": "user@example.com", "password": "Password1!"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value(Matchers.containsString("name")) }
        }
    }

    @Test
    fun `register returns 400 when email is malformed`() {
        mockMvc.post("/api/v1/users/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "Giovanni", "email": "notanemail", "password": "Password1!"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value(Matchers.containsString("email")) }
        }
    }

    @Test
    fun `register returns 400 when email has no TLD`() {
        mockMvc.post("/api/v1/users/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "Giovanni", "email": "test@email", "password": "Password1!"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value(Matchers.containsString("email")) }
        }
    }

    @Test
    fun `register returns 400 when password is too weak`() {
        mockMvc.post("/api/v1/users/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "Giovanni", "email": "user@example.com", "password": "weak"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value(Matchers.containsString("password")) }
        }
    }

    @Test
    fun `register returns 400 when name exceeds max length`() {
        val tooLongName = "a".repeat(NAME_MAX_LENGTH + 1)
        mockMvc.post("/api/v1/users/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "$tooLongName", "email": "user@example.com", "password": "Password1!"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value(Matchers.containsString("name")) }
        }
    }

    @Test
    fun `register returns 400 when request body is empty`() {
        mockMvc.post("/api/v1/users/register") {
            contentType = MediaType.APPLICATION_JSON
            content = ""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value("Invalid request body") }
        }
    }

    @Test
    fun `register returns 400 when request body is malformed`() {
        mockMvc.post("/api/v1/users/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "Giovanni"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value("Invalid request body") }
        }
    }

    @Test
    fun `register returns 409 when email is already registered`() {
        whenever(userService.registerNewUser(RegistrationRequest("Giovanni", "existing@example.com", "Password1!")))
            .thenThrow(EmailAlreadyRegisteredException())

        mockMvc.post("/api/v1/users/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "Giovanni", "email": "existing@example.com", "password": "Password1!"}"""
        }.andExpect {
            status { isConflict() }
            jsonPath("$.message") { value("Email already in use.") }
        }
    }

    @Test
    fun `register returns 400 with field name when a required field is missing`() {
        mockMvc.post("/api/v1/users/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "Giovanni", "email": "user@example.com"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value("password: must not be missing") }
        }
    }

    @Test
    fun `login returns 400 when request body is malformed`() {
        mockMvc.post("/api/v1/users/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email": "user@example.com"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value("Invalid request body") }
        }
    }

    @Test
    fun `login returns 200 with access and refresh tokens for valid credentials`() {
        whenever(userService.loginUser(LoginRequest("user@example.com", "password123")))
            .thenReturn(AuthTokens("mocked.access.token", "mocked.refresh.token"))

        mockMvc.post("/api/v1/users/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email": "user@example.com", "password": "password123"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.accessToken") { value("mocked.access.token") }
            jsonPath("$.refreshToken") { value("mocked.refresh.token") }
        }
        verify(userService).loginUser(LoginRequest("user@example.com", "password123"))
    }

    @Test
    fun `login returns 400 when email is blank`() {
        mockMvc.post("/api/v1/users/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email": "", "password": "password123"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value(Matchers.containsString("email")) }
        }
    }

    @Test
    fun `login returns 400 when password is blank`() {
        mockMvc.post("/api/v1/users/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email": "user@example.com", "password": ""}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value(Matchers.containsString("password")) }
        }
    }

    @Test
    fun `login returns 400 when email is malformed`() {
        mockMvc.post("/api/v1/users/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email": "notanemail", "password": "password123"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value(Matchers.containsString("email")) }
        }
    }

    @Test
    fun `login returns 400 when email has no TLD`() {
        mockMvc.post("/api/v1/users/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email": "test@email", "password": "password123"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value(Matchers.containsString("email")) }
        }
    }

    @Test
    fun `login returns 401 when user does not exist`() {
        whenever(userService.loginUser(LoginRequest("unknown@example.com", "password123")))
            .thenThrow(InvalidCredentialsException())

        mockMvc.post("/api/v1/users/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email": "unknown@example.com", "password": "password123"}"""
        }.andExpect {
            status { isUnauthorized() }
            jsonPath("$.message") { value("Invalid email or password.") }
        }
    }

    @Test
    fun `login returns 401 when credentials are invalid`() {
        whenever(userService.loginUser(LoginRequest("user@example.com", "wrongpassword")))
            .thenThrow(InvalidCredentialsException())

        mockMvc.post("/api/v1/users/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email": "user@example.com", "password": "wrongpassword"}"""
        }.andExpect {
            status { isUnauthorized() }
            jsonPath("$.message") { value("Invalid email or password.") }
        }
    }

    @Test
    fun `getProfile returns 200 with the authenticated user name and email`() {
        val userId = UUID.randomUUID()
        whenever(userService.getProfile(userId)).thenReturn(UserMeResponse("Dev User", "dev@mate.local"))

        mockMvc.get("/api/v1/users/me") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.name") { value("Dev User") }
            jsonPath("$.email") { value("dev@mate.local") }
        }
        verify(userService).getProfile(userId)
    }

    @Test
    fun `getProfile returns 401 when not authenticated`() {
        mockMvc.get("/api/v1/users/me").andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `updateProfile returns 200 with the updated name for the authenticated user`() {
        val userId = UUID.randomUUID()
        whenever(userService.updateName(userId, "New Name"))
            .thenReturn(UserMeResponse("New Name", "dev@mate.local"))

        mockMvc.patch("/api/v1/users/me") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "New Name"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.name") { value("New Name") }
            jsonPath("$.email") { value("dev@mate.local") }
        }
        verify(userService).updateName(eq(userId), eq("New Name"))
    }

    @Test
    fun `updateProfile returns 401 when not authenticated`() {
        mockMvc.patch("/api/v1/users/me") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "New Name"}"""
        }.andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `updateProfile returns 400 when name is blank`() {
        val userId = UUID.randomUUID()

        mockMvc.patch("/api/v1/users/me") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "   "}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value(Matchers.containsString("name")) }
        }
    }

    @Test
    fun `updateProfile returns 400 when name exceeds max length`() {
        val userId = UUID.randomUUID()
        val tooLongName = "a".repeat(NAME_MAX_LENGTH + 1)

        mockMvc.patch("/api/v1/users/me") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "$tooLongName"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value(Matchers.containsString("name")) }
        }
    }

    @Test
    fun `changePassword returns 204 for valid request with authenticated user`() {
        val userId = UUID.randomUUID()

        mockMvc.patch("/api/v1/users/me/password") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
            contentType = MediaType.APPLICATION_JSON
            content = """{"currentPassword": "OldPass1!", "newPassword": "NewPass1!"}"""
        }.andExpect {
            status { isNoContent() }
        }
        verify(userService).changePassword(eq(userId), eq(ChangePasswordRequest("OldPass1!", "NewPass1!")))
    }

    @Test
    fun `changePassword returns 401 when not authenticated`() {
        mockMvc.patch("/api/v1/users/me/password") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"currentPassword": "OldPass1!", "newPassword": "NewPass1!"}"""
        }.andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `changePassword returns 401 when current password is wrong`() {
        val userId = UUID.randomUUID()
        whenever(userService.changePassword(eq(userId), eq(ChangePasswordRequest("WrongPass1!", "NewPass1!"))))
            .thenThrow(InvalidCredentialsException())

        mockMvc.patch("/api/v1/users/me/password") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
            contentType = MediaType.APPLICATION_JSON
            content = """{"currentPassword": "WrongPass1!", "newPassword": "NewPass1!"}"""
        }.andExpect {
            status { isUnauthorized() }
            jsonPath("$.message") { value("Invalid email or password.") }
        }
    }

    @Test
    fun `changePassword returns 409 for OAuth-only user`() {
        val userId = UUID.randomUUID()
        whenever(userService.changePassword(eq(userId), eq(ChangePasswordRequest("OldPass1!", "NewPass1!"))))
            .thenThrow(PasswordChangeNotAvailableException())

        mockMvc.patch("/api/v1/users/me/password") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
            contentType = MediaType.APPLICATION_JSON
            content = """{"currentPassword": "OldPass1!", "newPassword": "NewPass1!"}"""
        }.andExpect {
            status { isConflict() }
            jsonPath("$.message") { value("This account does not use a password.") }
        }
    }

    @Test
    fun `changePassword returns 400 when new password is weak`() {
        val userId = UUID.randomUUID()

        mockMvc.patch("/api/v1/users/me/password") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
            contentType = MediaType.APPLICATION_JSON
            content = """{"currentPassword": "OldPass1!", "newPassword": "weak"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value(Matchers.containsString("newPassword")) }
        }
    }

    @Test
    fun `changePassword returns 400 when current password is blank`() {
        val userId = UUID.randomUUID()

        mockMvc.patch("/api/v1/users/me/password") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
            contentType = MediaType.APPLICATION_JSON
            content = """{"currentPassword": "", "newPassword": "NewPass1!"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value(Matchers.containsString("currentPassword")) }
        }
    }

    @Test
    fun `deleteAccount returns 204 for password user with correct password`() {
        val userId = UUID.randomUUID()

        mockMvc.delete("/api/v1/users/me") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
            contentType = MediaType.APPLICATION_JSON
            content = """{"currentPassword": "RightPass1!"}"""
        }.andExpect {
            status { isNoContent() }
        }
        verify(userService).deleteAccount(eq(userId), eq(DeleteAccountRequest("RightPass1!")))
    }

    @Test
    fun `deleteAccount returns 204 for OAuth-only user without a body`() {
        val userId = UUID.randomUUID()

        mockMvc.delete("/api/v1/users/me") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isNoContent() }
        }
        verify(userService).deleteAccount(eq(userId), eq(DeleteAccountRequest(currentPassword = null)))
    }

    @Test
    fun `deleteAccount returns 401 when not authenticated`() {
        mockMvc.delete("/api/v1/users/me") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"currentPassword": "RightPass1!"}"""
        }.andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `deleteAccount returns 401 when current password is wrong`() {
        val userId = UUID.randomUUID()
        whenever(userService.deleteAccount(eq(userId), eq(DeleteAccountRequest("WrongPass1!"))))
            .thenThrow(InvalidCredentialsException())

        mockMvc.delete("/api/v1/users/me") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
            contentType = MediaType.APPLICATION_JSON
            content = """{"currentPassword": "WrongPass1!"}"""
        }.andExpect {
            status { isUnauthorized() }
            jsonPath("$.message") { value("Invalid email or password.") }
        }
    }

    @Test
    fun `refresh returns 200 with a new token pair`() {
        whenever(userService.refresh("valid-refresh"))
            .thenReturn(AuthTokens("new.access.token", "new.refresh.token"))

        mockMvc.post("/api/v1/users/refresh") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"refreshToken": "valid-refresh"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.accessToken") { value("new.access.token") }
            jsonPath("$.refreshToken") { value("new.refresh.token") }
        }
        verify(userService).refresh("valid-refresh")
    }

    @Test
    fun `refresh returns 401 when the refresh token is invalid or expired`() {
        whenever(userService.refresh("bad-refresh")).thenThrow(InvalidRefreshTokenException())

        mockMvc.post("/api/v1/users/refresh") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"refreshToken": "bad-refresh"}"""
        }.andExpect {
            status { isUnauthorized() }
            jsonPath("$.message") { value("Invalid or expired refresh token.") }
        }
    }

    @Test
    fun `refresh returns 400 when refreshToken is blank`() {
        mockMvc.post("/api/v1/users/refresh") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"refreshToken": ""}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value(Matchers.containsString("refreshToken")) }
        }
    }

    @Test
    fun `logout returns 204 and revokes the presented token`() {
        mockMvc.post("/api/v1/users/logout") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"refreshToken": "some-refresh"}"""
        }.andExpect {
            status { isNoContent() }
        }
        verify(userService).logout("some-refresh")
    }

    @Test
    fun `logout returns 204 even for an unknown token`() {
        mockMvc.post("/api/v1/users/logout") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"refreshToken": "unknown-refresh"}"""
        }.andExpect {
            status { isNoContent() }
        }
        verify(userService).logout("unknown-refresh")
    }

    @Test
    fun `logout returns 400 when refreshToken is blank`() {
        mockMvc.post("/api/v1/users/logout") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"refreshToken": ""}"""
        }.andExpect {
            status { isBadRequest() }
        }
    }

    @Test
    fun `logoutAll returns 204 for an authenticated user`() {
        val userId = UUID.randomUUID()

        mockMvc.post("/api/v1/users/logout-all") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isNoContent() }
        }
        verify(userService).logoutAll(userId)
    }

    @Test
    fun `logoutAll returns 401 when not authenticated`() {
        mockMvc.post("/api/v1/users/logout-all").andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `exchangeGoogleAuthorizationCode returns 200 with token pair on success`() {
        whenever(userService.exchangeGoogleAuthorizationCode(OAuthExchangeRequest("auth-code", "verifier", Platform.ANDROID)))
            .thenReturn(AuthTokens("issued.access.token", "issued.refresh.token"))

        mockMvc.post("/api/v1/users/oauth/google/exchange") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"code": "auth-code", "codeVerifier": "verifier", "platform": "ANDROID"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.accessToken") { value("issued.access.token") }
            jsonPath("$.refreshToken") { value("issued.refresh.token") }
        }
        verify(userService).exchangeGoogleAuthorizationCode(OAuthExchangeRequest("auth-code", "verifier", Platform.ANDROID))
    }

    @Test
    fun `exchangeGoogleAuthorizationCode returns 401 when the service rejects the code`() {
        whenever(userService.exchangeGoogleAuthorizationCode(OAuthExchangeRequest("bad", "v", Platform.ANDROID)))
            .thenThrow(OAuthExchangeFailedException())

        mockMvc.post("/api/v1/users/oauth/google/exchange") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"code": "bad", "codeVerifier": "v", "platform": "ANDROID"}"""
        }.andExpect {
            status { isUnauthorized() }
            jsonPath("$.message") { value("Authentication failed.") }
        }
    }

    @Test
    fun `exchangeGoogleAuthorizationCode returns 409 when email already belongs to a password account`() {
        whenever(userService.exchangeGoogleAuthorizationCode(OAuthExchangeRequest("auth-code", "v", Platform.ANDROID)))
            .thenThrow(EmailAlreadyRegisteredException())

        mockMvc.post("/api/v1/users/oauth/google/exchange") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"code": "auth-code", "codeVerifier": "v", "platform": "ANDROID"}"""
        }.andExpect {
            status { isConflict() }
            jsonPath("$.message") { value("Email already in use.") }
        }
    }

    @Test
    fun `exchangeGoogleAuthorizationCode returns 400 when code is blank`() {
        mockMvc.post("/api/v1/users/oauth/google/exchange") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"code": "", "codeVerifier": "v", "platform": "ANDROID"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value(Matchers.containsString("code")) }
        }
    }

    @Test
    fun `exchangeGoogleAuthorizationCode returns 400 when codeVerifier is blank`() {
        mockMvc.post("/api/v1/users/oauth/google/exchange") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"code": "auth-code", "codeVerifier": "", "platform": "ANDROID"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value(Matchers.containsString("codeVerifier")) }
        }
    }

    @Test
    fun `exchangeGoogleAuthorizationCode returns 400 when a required field is missing`() {
        mockMvc.post("/api/v1/users/oauth/google/exchange") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"code": "auth-code", "platform": "ANDROID"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value("codeVerifier: must not be missing") }
        }
    }
}