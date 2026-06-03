package com.gscotrim.mate.user.infrastructure.google

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.gscotrim.mate.user.model.Provider
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Base64

// Signature verification is intentionally skipped: the id_token arrives over TLS direct from Google's
// token endpoint (OIDC Core §3.1.3.5), so iss/aud/azp/exp are validated as defence-in-depth instead.
@Component
class GoogleIdTokenDecoder(
    private val objectMapper: ObjectMapper,
    private val clock: Clock,
) {
    companion object {
        private val ACCEPTED_ISSUERS = setOf("accounts.google.com", "https://accounts.google.com")
        private val CLOCK_SKEW: Duration = Duration.ofSeconds(60)
    }

    private val log = LoggerFactory.getLogger(GoogleIdTokenDecoder::class.java)
    private val urlDecoder = Base64.getUrlDecoder()

    fun decode(idToken: String, expectedAudience: String): GoogleIdTokenClaims {
        val parts = idToken.split('.')
        if (parts.size != 3) {
            log.debug("id_token rejected: expected 3 segments, got {}", parts.size)
            throw InvalidIdTokenException("malformed id_token")
        }
        val payload = try {
            objectMapper.readValue<Map<String, Any?>>(urlDecoder.decode(addPadding(parts[1])))
        } catch (e: Exception) {
            log.debug("id_token rejected: payload not decodable: {}", e.message)
            throw InvalidIdTokenException("malformed id_token payload")
        }

        val iss = payload["iss"] as? String
        if (iss !in ACCEPTED_ISSUERS) {
            log.info("id_token rejected: unexpected iss={}", iss)
            throw InvalidIdTokenException("unexpected issuer")
        }

        val audiences: List<String> = when (val raw = payload["aud"]) {
            is String -> listOf(raw)
            is List<*> -> {
                if (raw.any { it !is String }) {
                    log.info("id_token rejected: aud list contains a non-string entry")
                    throw InvalidIdTokenException("unexpected audience")
                }
                @Suppress("UNCHECKED_CAST")
                (raw as List<String>).distinct()
            }
            else -> {
                log.info("id_token rejected: aud claim missing or wrong type")
                throw InvalidIdTokenException("unexpected audience")
            }
        }
        if (expectedAudience !in audiences) {
            log.info("id_token rejected: aud does not contain expected audience")
            throw InvalidIdTokenException("unexpected audience")
        }

        val azp = payload["azp"] as? String
        if (audiences.size > 1 && azp == null) {
            log.info("id_token rejected: aud is multi-valued but azp claim is missing")
            throw InvalidIdTokenException("missing azp for multi-aud token")
        }
        if (azp != null && azp != expectedAudience) {
            log.info("id_token rejected: azp does not match expected audience")
            throw InvalidIdTokenException("unexpected azp")
        }

        val exp = (payload["exp"] as? Number)?.toLong()
            ?: run {
                log.debug("id_token rejected: exp claim missing")
                throw InvalidIdTokenException("missing exp")
            }
        if (Instant.ofEpochSecond(exp).plus(CLOCK_SKEW).isBefore(Instant.now(clock))) {
            log.info("id_token rejected: expired (exp={})", exp)
            throw InvalidIdTokenException("expired id_token")
        }

        val sub = payload["sub"] as? String
            ?: run {
                log.debug("id_token rejected: sub claim missing")
                throw InvalidIdTokenException("missing sub")
            }
        val email = payload["email"] as? String
            ?: run {
                log.debug("id_token rejected: email claim missing")
                throw InvalidIdTokenException("missing email")
            }
        if (payload["email_verified"] == false) {
            log.info("id_token rejected: email not verified")
            throw InvalidIdTokenException("email not verified")
        }
        val name = (payload["name"] as? String)?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@")

        return GoogleIdTokenClaims(provider = Provider.GOOGLE, subjectId = sub, email = email, name = name)
    }

    private fun addPadding(segment: String): String {
        val mod = segment.length % 4
        return if (mod == 0) segment else segment + "=".repeat(4 - mod)
    }
}

data class GoogleIdTokenClaims(
    val provider: Provider,
    val subjectId: String,
    val email: String,
    val name: String,
)

class InvalidIdTokenException(message: String) : RuntimeException(message)
