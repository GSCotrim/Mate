package com.gscotrim.mate.user.infrastructure.google

import com.gscotrim.mate.shared.exceptions.OAuthExchangeFailedException
import com.gscotrim.mate.user.model.Provider
import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.KeyUse
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.security.oauth2.core.OAuth2Error
import org.springframework.security.oauth2.core.OAuth2TokenValidator
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtTimestampValidator
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import java.security.KeyPairGenerator
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.util.Date

class GoogleIdentityVerifierTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var rsaKey: RSAKey
    private lateinit var verifier: GoogleIdentityVerifier

    private val serverClientId = "server-client-id"
    private val androidClientId = "android-client-id"
    private val allowedAzpClientIds = setOf(androidClientId)
    private val kid = "test-key-id"

    @BeforeEach
    fun setUp() {
        val keyPairGen = KeyPairGenerator.getInstance("RSA")
        keyPairGen.initialize(2048)
        val keyPair = keyPairGen.generateKeyPair()
        rsaKey = RSAKey.Builder(keyPair.public as RSAPublicKey)
            .privateKey(keyPair.private as RSAPrivateKey)
            .keyUse(KeyUse.SIGNATURE)
            .keyID(kid)
            .build()

        mockWebServer = MockWebServer()
        mockWebServer.start()

        val decoder = buildDecoder(rsaKey, mockWebServer)
        verifier = GoogleIdentityVerifier(decoder, allowedAzpClientIds)
    }

    @AfterEach
    fun tearDown() {
        mockWebServer.shutdown()
    }

    private fun buildDecoder(keyForJwks: RSAKey, server: MockWebServer): NimbusJwtDecoder {
        val jwksUrl = server.url("/certs").toString()
        val decoder = NimbusJwtDecoder.withJwkSetUri(jwksUrl).build()
        decoder.setJwtValidator(
            DelegatingOAuth2TokenValidator(
                googleIssuerValidator(),
                JwtTimestampValidator(),
                audienceValidator(serverClientId)
            )
        )
        return decoder
    }

    private fun googleIssuerValidator(): OAuth2TokenValidator<Jwt> =
        OAuth2TokenValidator { jwt ->
            val iss = jwt.getClaimAsString("iss")
            if (iss in setOf("accounts.google.com", "https://accounts.google.com")) {
                OAuth2TokenValidatorResult.success()
            } else {
                OAuth2TokenValidatorResult.failure(
                    OAuth2Error("invalid_token", "Token issuer is not a Google issuer: $iss", null)
                )
            }
        }

    private fun audienceValidator(clientId: String): OAuth2TokenValidator<Jwt> =
        OAuth2TokenValidator { jwt ->
            if (clientId.isNotBlank() && clientId in jwt.audience) {
                OAuth2TokenValidatorResult.success()
            } else {
                OAuth2TokenValidatorResult.failure(
                    OAuth2Error("invalid_token", "Token audience does not contain the server client ID", null)
                )
            }
        }

    private fun enqueueJwks() {
        val jwkSet = JWKSet(rsaKey.toPublicJWK())
        mockWebServer.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(jwkSet.toString())
        )
    }

    private fun buildToken(
        iss: String = "https://accounts.google.com",
        aud: List<String> = listOf(serverClientId),
        azp: String? = androidClientId,
        sub: String? = "google-sub-123",
        email: String? = "user@example.com",
        emailVerified: Any? = true,
        name: String? = "Test User",
        expSeconds: Long = 3600L,
        signingKey: RSAKey = rsaKey,
        tokenKid: String = kid
    ): String {
        val now = Date()
        val exp = Date(now.time + expSeconds * 1000)
        val claimsBuilder = JWTClaimsSet.Builder()
            .issuer(iss)
            .audience(aud)
            .expirationTime(exp)
            .issueTime(now)
        sub?.let { claimsBuilder.subject(it) }
        email?.let { claimsBuilder.claim("email", it) }
        emailVerified?.let { claimsBuilder.claim("email_verified", it) }
        name?.let { claimsBuilder.claim("name", it) }
        azp?.let { claimsBuilder.claim("azp", it) }
        val claims = claimsBuilder.build()
        val header = JWSHeader.Builder(JWSAlgorithm.RS256).keyID(tokenKid).build()
        val signedJwt = SignedJWT(header, claims)
        signedJwt.sign(RSASSASigner(signingKey.toPrivateKey() as RSAPrivateKey))
        return signedJwt.serialize()
    }

    @Test
    fun `valid token returns correct ExternalUserInfo`() {
        enqueueJwks()
        val result = verifier.verify(buildToken())
        assertEquals(Provider.GOOGLE, result.provider)
        assertEquals("google-sub-123", result.subjectId)
        assertEquals("user@example.com", result.email)
        assertEquals("Test User", result.name)
    }

    @Test
    fun `valid token with bare issuer is accepted`() {
        enqueueJwks()
        val result = verifier.verify(buildToken(iss = "accounts.google.com"))
        assertEquals(Provider.GOOGLE, result.provider)
    }

    @Test
    fun `missing name claim falls back to email local-part`() {
        enqueueJwks()
        val result = verifier.verify(buildToken(name = null))
        assertEquals("user", result.name)
    }

    @Test
    fun `email_verified boolean false is rejected`() {
        enqueueJwks()
        assertThrows<OAuthExchangeFailedException> {
            verifier.verify(buildToken(emailVerified = false))
        }
    }

    @Test
    fun `email_verified string false is rejected`() {
        enqueueJwks()
        assertThrows<OAuthExchangeFailedException> {
            verifier.verify(buildToken(emailVerified = "false"))
        }
    }

    @Test
    fun `email_verified missing is rejected`() {
        enqueueJwks()
        assertThrows<OAuthExchangeFailedException> {
            verifier.verify(buildToken(emailVerified = null))
        }
    }

    @Test
    fun `email_verified boolean true is accepted`() {
        enqueueJwks()
        val result = verifier.verify(buildToken(emailVerified = true))
        assertEquals("user@example.com", result.email)
    }

    @Test
    fun `token signed by a different RSA key is rejected`() {
        val freshServer = MockWebServer()
        freshServer.start()
        try {
            val freshDecoder = buildDecoder(rsaKey, freshServer)
            val freshVerifier = GoogleIdentityVerifier(freshDecoder, allowedAzpClientIds)

            val differentKeyGen = KeyPairGenerator.getInstance("RSA")
            differentKeyGen.initialize(2048)
            val differentKeyPair = differentKeyGen.generateKeyPair()
            val differentKey = RSAKey.Builder(differentKeyPair.public as RSAPublicKey)
                .privateKey(differentKeyPair.private as RSAPrivateKey)
                .keyUse(KeyUse.SIGNATURE)
                .keyID(kid)
                .build()

            freshServer.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody(JWKSet(rsaKey.toPublicJWK()).toString())
            )

            assertThrows<OAuthExchangeFailedException> {
                freshVerifier.verify(buildToken(signingKey = differentKey))
            }
        } finally {
            freshServer.shutdown()
        }
    }

    @Test
    fun `wrong audience is rejected`() {
        enqueueJwks()
        assertThrows<OAuthExchangeFailedException> {
            verifier.verify(buildToken(aud = listOf("other-client-id")))
        }
    }

    @Test
    fun `evil issuer is rejected`() {
        enqueueJwks()
        assertThrows<OAuthExchangeFailedException> {
            verifier.verify(buildToken(iss = "https://evil.com"))
        }
    }

    @Test
    fun `expired token beyond skew is rejected`() {
        enqueueJwks()
        assertThrows<OAuthExchangeFailedException> {
            verifier.verify(buildToken(expSeconds = -120L))
        }
    }

    @Test
    fun `azp not in allow-list is rejected`() {
        enqueueJwks()
        assertThrows<OAuthExchangeFailedException> {
            verifier.verify(buildToken(azp = "not-allowed-client"))
        }
    }

    @Test
    fun `multi-valued aud with missing azp is rejected`() {
        enqueueJwks()
        assertThrows<OAuthExchangeFailedException> {
            verifier.verify(buildToken(aud = listOf(serverClientId, "other"), azp = null))
        }
    }

    @Test
    fun `missing sub is rejected`() {
        enqueueJwks()
        assertThrows<OAuthExchangeFailedException> {
            verifier.verify(buildToken(sub = null))
        }
    }

    @Test
    fun `missing email is rejected`() {
        enqueueJwks()
        assertThrows<OAuthExchangeFailedException> {
            verifier.verify(buildToken(email = null))
        }
    }

    @Test
    fun `malformed non-JWT string is rejected`() {
        assertThrows<OAuthExchangeFailedException> {
            verifier.verify("not-a-jwt")
        }
    }
}
