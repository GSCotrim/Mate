package com.gscotrim.mate.user.infrastructure.google

import com.gscotrim.mate.shared.exceptions.OAuthExchangeFailedException
import com.gscotrim.mate.user.model.ExternalUserInfo
import com.gscotrim.mate.user.model.Platform
import com.gscotrim.mate.user.security.ExternalIdentityExchanger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.util.LinkedMultiValueMap
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException

@Component
class GoogleIdentityExchanger(
    @Qualifier("googleRestClientBuilder")
    googleRestClientBuilder: RestClient.Builder,
    private val idTokenDecoder: GoogleIdTokenDecoder,
    @param:Value("\${app.oauth.google.token-endpoint:https://oauth2.googleapis.com/token}")
    private val tokenEndpoint: String,
    @param:Value("\${app.oauth.google.android.client-id:}")
    private val androidClientId: String,
    @param:Value("\${app.oauth.google.android.redirect-uri:}")
    private val androidRedirectUri: String,
    @param:Value("\${app.oauth.google.ios.client-id:}")
    private val iosClientId: String,
    @param:Value("\${app.oauth.google.ios.redirect-uri:}")
    private val iosRedirectUri: String,
) : ExternalIdentityExchanger {
    private val log = LoggerFactory.getLogger(GoogleIdentityExchanger::class.java)
    private val restClient: RestClient = googleRestClientBuilder.build()

    override fun exchange(platform: Platform, code: String, codeVerifier: String): ExternalUserInfo {
        val (clientId, redirectUri) = when (platform) {
            Platform.ANDROID -> androidClientId to androidRedirectUri
            Platform.IOS -> iosClientId to iosRedirectUri
        }
        if (clientId.isBlank() || redirectUri.isBlank()) {
            log.error("Google OAuth client not configured for platform={}; rejecting exchange request", platform)
            throw OAuthExchangeFailedException()
        }

        val response = try {
            restClient.post()
                .uri(tokenEndpoint)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .accept(MediaType.APPLICATION_JSON)
                .body(buildExchangeForm(code, codeVerifier, clientId, redirectUri))
                .retrieve()
                .body(GoogleTokenResponse::class.java)
        } catch (e: RestClientResponseException) {
            log.info(
                "Google token exchange rejected with HTTP {}: {}",
                e.statusCode.value(),
                e.responseBodyAsString.take(500),
            )
            throw OAuthExchangeFailedException()
        } catch (e: Exception) {
            log.warn("Google token exchange transport failure: {}", e.message)
            throw OAuthExchangeFailedException()
        }

        val idToken = response?.idToken
            ?: run {
                log.warn("Google token exchange returned no id_token")
                throw OAuthExchangeFailedException()
            }

        val claims = try {
            idTokenDecoder.decode(idToken, expectedAudience = clientId)
        } catch (e: InvalidIdTokenException) {
            log.info("Google id_token rejected: {}", e.message)
            throw OAuthExchangeFailedException()
        }

        return ExternalUserInfo(
            provider = claims.provider,
            subjectId = claims.subjectId,
            email = claims.email,
            name = claims.name,
        )
    }

    private fun buildExchangeForm(
        code: String,
        codeVerifier: String,
        clientId: String,
        redirectUri: String,
    ): LinkedMultiValueMap<String, String> =
        LinkedMultiValueMap<String, String>().apply {
            add("client_id", clientId)
            add("code", code)
            add("code_verifier", codeVerifier)
            add("grant_type", "authorization_code")
            add("redirect_uri", redirectUri)
        }
}
