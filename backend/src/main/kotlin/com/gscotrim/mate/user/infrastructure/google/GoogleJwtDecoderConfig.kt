package com.gscotrim.mate.user.infrastructure.google

import com.gscotrim.mate.user.security.ExternalIdentityVerifier
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.core.OAuth2Error
import org.springframework.security.oauth2.core.OAuth2TokenValidator
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtTimestampValidator
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder

@Configuration
class GoogleJwtDecoderConfig(
    @param:Value("\${app.oauth.google.jwk-set-uri:https://www.googleapis.com/oauth2/v3/certs}")
    private val jwkSetUri: String,
    @param:Value("\${app.oauth.google.server-client-id:}")
    private val serverClientId: String
) {
    companion object {
        private const val ISSUER_CLAIM = "iss"
        private const val ISSUER_BARE = "accounts.google.com"
        private const val ISSUER_HTTPS = "https://accounts.google.com"
        private val ACCEPTED_ISSUERS = setOf(ISSUER_BARE, ISSUER_HTTPS)
    }

    @Bean(name = ["googleJwtDecoder"])
    fun googleJwtDecoder(): JwtDecoder {
        val decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build()
        decoder.setJwtValidator(
            DelegatingOAuth2TokenValidator(
                googleIssuerValidator(),
                JwtTimestampValidator(),
                googleAudienceValidator()
            )
        )
        return decoder
    }

    @Bean
    fun googleIdentityVerifier(
        @Qualifier("googleJwtDecoder") decoder: JwtDecoder,
        @Value("\${app.oauth.google.allowed-azp-client-ids:}") allowedAzpRaw: String
    ): ExternalIdentityVerifier = GoogleIdentityVerifier(
        decoder,
        allowedAzpRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
    )

    private fun googleIssuerValidator(): OAuth2TokenValidator<Jwt> =
        OAuth2TokenValidator { jwt ->
            val iss = jwt.getClaimAsString(ISSUER_CLAIM)
            if (iss in ACCEPTED_ISSUERS) {
                OAuth2TokenValidatorResult.success()
            } else {
                OAuth2TokenValidatorResult.failure(
                    OAuth2Error("invalid_token", "Token issuer is not a Google issuer: $iss", null)
                )
            }
        }

    private fun googleAudienceValidator(): OAuth2TokenValidator<Jwt> =
        OAuth2TokenValidator { jwt ->
            if (serverClientId.isNotBlank() && serverClientId in jwt.audience) {
                OAuth2TokenValidatorResult.success()
            } else {
                OAuth2TokenValidatorResult.failure(
                    OAuth2Error("invalid_token", "Token audience does not contain the server client ID", null)
                )
            }
        }
}
