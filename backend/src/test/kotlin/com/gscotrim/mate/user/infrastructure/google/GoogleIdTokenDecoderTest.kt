package com.gscotrim.mate.user.infrastructure.google

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.gscotrim.mate.user.model.Provider
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Base64

class GoogleIdTokenDecoderTest {

    private val expectedAudience = "android.client.id"
    private val fixedNow = Instant.parse("2026-05-28T12:00:00Z")
    private val clock = Clock.fixed(fixedNow, ZoneOffset.UTC)
    private val objectMapper: ObjectMapper = jacksonObjectMapper()
    private val decoder = GoogleIdTokenDecoder(objectMapper, clock)

    @Test
    fun `decode returns claims for a well-formed token from accepted issuer`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            aud = expectedAudience,
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "google-sub-1",
            email = "user@example.com",
            name = "Giovanni",
        )

        val claims = decoder.decode(token, expectedAudience)

        assertEquals(GoogleIdTokenClaims(Provider.GOOGLE, "google-sub-1", "user@example.com", "Giovanni"), claims)
    }

    @Test
    fun `decode accepts the bare issuer variant`() {
        val token = buildIdToken(
            iss = "accounts.google.com",
            aud = expectedAudience,
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        decoder.decode(token, expectedAudience)
    }

    @Test
    fun `decode accepts aud as a list when it contains the expected audience and azp matches`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            audClaim = listOf("other.id", expectedAudience),
            azp = expectedAudience,
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        decoder.decode(token, expectedAudience)
    }

    @Test
    fun `decode accepts single-string aud without requiring azp`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            aud = expectedAudience,
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        decoder.decode(token, expectedAudience)
    }

    @Test
    fun `decode rejects a multi-aud token whose azp is missing`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            audClaim = listOf("other.id", expectedAudience),
            azp = null,
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        assertThrows<InvalidIdTokenException> { decoder.decode(token, expectedAudience) }
    }

    @Test
    fun `decode rejects a multi-aud token whose azp does not match expected audience`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            audClaim = listOf("other.id", expectedAudience),
            azp = "other.id",
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        assertThrows<InvalidIdTokenException> { decoder.decode(token, expectedAudience) }
    }

    @Test
    fun `decode treats a single-element aud list the same as a string aud (no azp required)`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            audClaim = listOf(expectedAudience),
            azp = null,
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        decoder.decode(token, expectedAudience)
    }

    @Test
    fun `decode treats a duplicate single-audience list as one audience (no azp required)`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            audClaim = listOf(expectedAudience, expectedAudience),
            azp = null,
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        decoder.decode(token, expectedAudience)
    }

    @Test
    fun `decode rejects a single-aud token whose azp is present but does not match`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            aud = expectedAudience,
            azp = "other.id",
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        assertThrows<InvalidIdTokenException> { decoder.decode(token, expectedAudience) }
    }

    @Test
    fun `decode rejects a token whose aud list contains a non-string entry`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            audClaim = listOf(expectedAudience, 42),
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        assertThrows<InvalidIdTokenException> { decoder.decode(token, expectedAudience) }
    }

    @Test
    fun `decode falls back to email local-part when name claim is missing`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            aud = expectedAudience,
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = "alice@example.com", name = null,
        )

        val claims = decoder.decode(token, expectedAudience)

        assertEquals("alice", claims.name)
    }

    @Test
    fun `decode falls back to email local-part when name claim is blank`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            aud = expectedAudience,
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = "alice@example.com", name = "   ",
        )

        val claims = decoder.decode(token, expectedAudience)

        assertEquals("alice", claims.name)
    }

    @Test
    fun `decode rejects a token that is not three dot-separated segments`() {
        assertThrows<InvalidIdTokenException> { decoder.decode("notajwt", expectedAudience) }
        assertThrows<InvalidIdTokenException> { decoder.decode("a.b", expectedAudience) }
    }

    @Test
    fun `decode rejects a token with an unexpected issuer`() {
        val token = buildIdToken(
            iss = "https://evil.example.com",
            aud = expectedAudience,
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        assertThrows<InvalidIdTokenException> { decoder.decode(token, expectedAudience) }
    }

    @Test
    fun `decode rejects a token whose audience does not match`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            aud = "wrong.audience",
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        assertThrows<InvalidIdTokenException> { decoder.decode(token, expectedAudience) }
    }

    @Test
    fun `decode rejects a token with aud as a list that does not contain expected audience`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            audClaim = listOf("a", "b"),
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        assertThrows<InvalidIdTokenException> { decoder.decode(token, expectedAudience) }
    }

    @Test
    fun `decode rejects a token whose exp is beyond the 60s clock-skew window`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            aud = expectedAudience,
            exp = fixedNow.minusSeconds(120).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        assertThrows<InvalidIdTokenException> { decoder.decode(token, expectedAudience) }
    }

    @Test
    fun `decode accepts a token whose exp equals now exactly`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            aud = expectedAudience,
            exp = fixedNow.epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        decoder.decode(token, expectedAudience)
    }

    @Test
    fun `decode accepts a token whose exp is within the 60s clock-skew window`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            aud = expectedAudience,
            exp = fixedNow.minusSeconds(30).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        decoder.decode(token, expectedAudience)
    }

    @Test
    fun `decode accepts a token at the inclusive edge of the skew window — exp equals now minus 60s`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            aud = expectedAudience,
            exp = fixedNow.minusSeconds(60).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        decoder.decode(token, expectedAudience)
    }

    @Test
    fun `decode rejects a token one second past the skew window — exp equals now minus 61s`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            aud = expectedAudience,
            exp = fixedNow.minusSeconds(61).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
        )

        assertThrows<InvalidIdTokenException> { decoder.decode(token, expectedAudience) }
    }

    @Test
    fun `decode rejects a token missing exp`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            aud = expectedAudience,
            exp = null,
            sub = "s", email = "u@e.com", name = "U",
        )

        assertThrows<InvalidIdTokenException> { decoder.decode(token, expectedAudience) }
    }

    @Test
    fun `decode rejects a token missing sub`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            aud = expectedAudience,
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = null, email = "u@e.com", name = "U",
        )

        assertThrows<InvalidIdTokenException> { decoder.decode(token, expectedAudience) }
    }

    @Test
    fun `decode rejects a token missing email`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            aud = expectedAudience,
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = null, name = "U",
        )

        assertThrows<InvalidIdTokenException> { decoder.decode(token, expectedAudience) }
    }

    @Test
    fun `decode rejects a token whose email_verified is explicitly false`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            aud = expectedAudience,
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
            emailVerified = false,
        )

        assertThrows<InvalidIdTokenException> { decoder.decode(token, expectedAudience) }
    }

    @Test
    fun `decode accepts a token whose email_verified is true`() {
        val token = buildIdToken(
            iss = "https://accounts.google.com",
            aud = expectedAudience,
            exp = fixedNow.plusSeconds(60).epochSecond,
            sub = "s", email = "u@e.com", name = "U",
            emailVerified = true,
        )

        decoder.decode(token, expectedAudience)
    }

    @Test
    fun `decode rejects a token whose payload is not valid JSON`() {
        val header = encode("""{"alg":"RS256","typ":"JWT"}""")
        val payload = Base64.getUrlEncoder().withoutPadding().encodeToString("not-json".toByteArray())
        val token = "$header.$payload.sig"

        assertThrows<InvalidIdTokenException> { decoder.decode(token, expectedAudience) }
    }

    private fun buildIdToken(
        iss: String,
        aud: String? = null,
        audClaim: Any? = aud,
        azp: String? = null,
        exp: Long?,
        sub: String?,
        email: String?,
        name: String?,
        emailVerified: Boolean? = null,
    ): String {
        val payload = mutableMapOf<String, Any?>("iss" to iss)
        if (audClaim != null) payload["aud"] = audClaim
        if (azp != null) payload["azp"] = azp
        if (exp != null) payload["exp"] = exp
        if (sub != null) payload["sub"] = sub
        if (email != null) payload["email"] = email
        if (name != null) payload["name"] = name
        if (emailVerified != null) payload["email_verified"] = emailVerified
        val header = encode("""{"alg":"RS256","typ":"JWT"}""")
        val body = encode(objectMapper.writeValueAsString(payload))
        return "$header.$body.signature-not-checked"
    }

    private fun encode(s: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(s.toByteArray())
}
