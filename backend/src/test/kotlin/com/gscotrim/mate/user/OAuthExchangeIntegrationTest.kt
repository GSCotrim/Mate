package com.gscotrim.mate.user

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.gscotrim.mate.TestcontainersConfiguration
import com.gscotrim.mate.user.model.Provider
import com.gscotrim.mate.user.repository.ExternalAccountRepository
import com.gscotrim.mate.user.repository.UserRepository
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import java.time.Instant
import java.util.Base64

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("test")
class OAuthExchangeIntegrationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var userRepository: UserRepository

    @Autowired
    private lateinit var externalAccountRepository: ExternalAccountRepository

    companion object {
        private val googleTokenEndpoint = MockWebServer()
        private const val ANDROID_CLIENT_ID = "android.client.id"

        @JvmStatic
        @DynamicPropertySource
        fun googleProperties(registry: DynamicPropertyRegistry) {
            googleTokenEndpoint.start()
            registry.add("app.oauth.google.token-endpoint") { googleTokenEndpoint.url("/token").toString() }
            registry.add("app.oauth.google.android.client-id") { ANDROID_CLIENT_ID }
            registry.add("app.oauth.google.android.redirect-uri") { "com.example.android:/oauth2redirect" }
        }

        @JvmStatic
        @AfterAll
        fun shutDownGoogleStub() {
            googleTokenEndpoint.shutdown()
        }
    }

    @Test
    fun `exchange provisions a new external user and returns a token pair`() {
        enqueueGoogleIdToken(idToken(sub = "google-sub-int-1", email = "integration@example.com", emailVerified = true))

        mockMvc.post("/api/v1/users/oauth/google/exchange") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"code": "auth-code", "codeVerifier": "verifier", "platform": "ANDROID"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.accessToken") { exists() }
            jsonPath("$.refreshToken") { exists() }
        }

        assertTrue(userRepository.existsByEmail("integration@example.com"))
        assertNotNull(externalAccountRepository.findUserIdBy(Provider.GOOGLE, "google-sub-int-1"))
    }

    @Test
    fun `exchange returns 401 and provisions nothing when Google returns an unverified email`() {
        enqueueGoogleIdToken(idToken(sub = "google-sub-int-2", email = "unverified@example.com", emailVerified = false))

        mockMvc.post("/api/v1/users/oauth/google/exchange") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"code": "auth-code", "codeVerifier": "verifier", "platform": "ANDROID"}"""
        }.andExpect {
            status { isUnauthorized() }
        }

        assertFalse(userRepository.existsByEmail("unverified@example.com"))
        assertNull(externalAccountRepository.findUserIdBy(Provider.GOOGLE, "google-sub-int-2"))
    }

    private fun enqueueGoogleIdToken(idToken: String) {
        googleTokenEndpoint.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""{"id_token":"$idToken"}""")
        )
    }

    private val objectMapper: ObjectMapper = jacksonObjectMapper()

    private fun idToken(sub: String, email: String, emailVerified: Boolean): String {
        val payload = mapOf(
            "iss" to "https://accounts.google.com",
            "aud" to ANDROID_CLIENT_ID,
            "exp" to Instant.now().plusSeconds(3600).epochSecond,
            "sub" to sub,
            "email" to email,
            "email_verified" to emailVerified,
            "name" to "Integration User",
        )
        val header = encode("""{"alg":"RS256","typ":"JWT"}""")
        val body = encode(objectMapper.writeValueAsString(payload))
        return "$header.$body.signature-not-checked"
    }

    private fun encode(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray())
}
