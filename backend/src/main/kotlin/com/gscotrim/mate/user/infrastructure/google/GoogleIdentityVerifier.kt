package com.gscotrim.mate.user.infrastructure.google

import com.gscotrim.mate.shared.exceptions.OAuthExchangeFailedException
import com.gscotrim.mate.user.model.ExternalUserInfo
import com.gscotrim.mate.user.model.Provider
import com.gscotrim.mate.user.security.ExternalIdentityVerifier
import org.slf4j.LoggerFactory
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtException

class GoogleIdentityVerifier(
    private val decoder: JwtDecoder,
    private val allowedAzpClientIds: Set<String>
) : ExternalIdentityVerifier {

    companion object {
        private const val CLAIM_AZP = "azp"
        private const val CLAIM_EMAIL_VERIFIED = "email_verified"
        private const val CLAIM_EMAIL = "email"
        private const val CLAIM_NAME = "name"
        private const val CLAIM_SUB = "sub"
        private val log = LoggerFactory.getLogger(GoogleIdentityVerifier::class.java)
    }

    override fun verify(idToken: String): ExternalUserInfo {
        val jwt = try {
            decoder.decode(idToken)
        } catch (exception: JwtException) {
            log.info("ID token rejected by decoder: {}", exception.message)
            throw OAuthExchangeFailedException()
        }

        val emailVerified = jwt.claims[CLAIM_EMAIL_VERIFIED]
        if (emailVerified !is Boolean || emailVerified != true) {
            log.info("ID token rejected: email_verified is not boolean true")
            throw OAuthExchangeFailedException()
        }

        val subject = jwt.getClaimAsString(CLAIM_SUB)
        if (subject.isNullOrBlank()) {
            log.info("ID token rejected: missing sub claim")
            throw OAuthExchangeFailedException()
        }

        val email = jwt.getClaimAsString(CLAIM_EMAIL)
        if (email.isNullOrBlank()) {
            log.info("ID token rejected: missing email claim")
            throw OAuthExchangeFailedException()
        }

        val azp = jwt.getClaimAsString(CLAIM_AZP)
        if (azp != null && azp !in allowedAzpClientIds) {
            log.info("ID token rejected: azp not in allowed list")
            throw OAuthExchangeFailedException()
        }
        if (jwt.audience.size > 1 && azp == null) {
            log.info("ID token rejected: multi-valued aud requires azp claim")
            throw OAuthExchangeFailedException()
        }

        val nameRaw = jwt.getClaimAsString(CLAIM_NAME)
        val name = if (nameRaw.isNullOrBlank()) email.substringBefore("@") else nameRaw

        return ExternalUserInfo(
            provider = Provider.GOOGLE,
            subjectId = subject,
            email = email,
            name = name
        )
    }
}
