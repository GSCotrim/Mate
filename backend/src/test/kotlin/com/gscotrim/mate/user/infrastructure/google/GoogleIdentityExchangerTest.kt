package com.gscotrim.mate.user.infrastructure.google

import com.gscotrim.mate.shared.exceptions.OAuthExchangeFailedException
import com.gscotrim.mate.user.model.ExternalUserInfo
import com.gscotrim.mate.user.model.Provider
import com.gscotrim.mate.user.model.Platform
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.content
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withServerError
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient

class GoogleIdentityExchangerTest {

    private val tokenEndpoint = "https://oauth2.googleapis.com/token"
    private val androidClientId = "android.client.id"
    private val androidRedirectUri = "com.example.android:/oauth2redirect"
    private val iosClientId = "ios.client.id"
    private val iosRedirectUri = "com.example.ios:/oauth2redirect"
    private val idTokenDecoder = mock<GoogleIdTokenDecoder>()

    @Test
    fun `exchange returns ExternalUserInfo when Google responds with an id_token for Android`() {
        val builder = RestClient.builder()
        val server = MockRestServiceServer.bindTo(builder).build()
        server.expect(requestTo(tokenEndpoint))
            .andExpect(method(HttpMethod.POST))
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
            .andExpect(content().formData(
                org.springframework.util.LinkedMultiValueMap<String, String>().apply {
                    add("client_id", androidClientId)
                    add("code", "auth-code")
                    add("code_verifier", "verifier")
                    add("grant_type", "authorization_code")
                    add("redirect_uri", androidRedirectUri)
                }
            ))
            .andRespond(withSuccess("""{"id_token":"a.b.c"}""", MediaType.APPLICATION_JSON))

        whenever(idTokenDecoder.decode("a.b.c", androidClientId))
            .thenReturn(GoogleIdTokenClaims(Provider.GOOGLE, "sub-1", "user@example.com", "Giovanni"))

        val info = exchanger(builder).exchange(Platform.ANDROID, "auth-code", "verifier")

        assertEquals(ExternalUserInfo(Provider.GOOGLE, "sub-1", "user@example.com", "Giovanni"), info)
        server.verify()
    }

    @Test
    fun `exchange uses the iOS client config when platform is IOS`() {
        val builder = RestClient.builder()
        val server = MockRestServiceServer.bindTo(builder).build()
        server.expect(requestTo(tokenEndpoint))
            .andExpect(method(HttpMethod.POST))
            .andExpect(content().formData(
                org.springframework.util.LinkedMultiValueMap<String, String>().apply {
                    add("client_id", iosClientId)
                    add("code", "auth-code")
                    add("code_verifier", "verifier")
                    add("grant_type", "authorization_code")
                    add("redirect_uri", iosRedirectUri)
                }
            ))
            .andRespond(withSuccess("""{"id_token":"i.j.k"}""", MediaType.APPLICATION_JSON))

        whenever(idTokenDecoder.decode("i.j.k", iosClientId))
            .thenReturn(GoogleIdTokenClaims(Provider.GOOGLE, "sub-2", "u@example.com", "U"))

        val info = exchanger(builder).exchange(Platform.IOS, "auth-code", "verifier")

        assertEquals(ExternalUserInfo(Provider.GOOGLE, "sub-2", "u@example.com", "U"), info)
        server.verify()
    }

    @Test
    fun `exchange throws OAuthExchangeFailedException when Android client_id is not configured`() {
        assertThrows<OAuthExchangeFailedException> {
            exchanger(RestClient.builder(), androidClientId = "").exchange(Platform.ANDROID, "c", "v")
        }
    }

    @Test
    fun `exchange throws OAuthExchangeFailedException when Android redirect_uri is not configured`() {
        assertThrows<OAuthExchangeFailedException> {
            exchanger(RestClient.builder(), androidRedirectUri = "").exchange(Platform.ANDROID, "c", "v")
        }
    }

    @Test
    fun `exchange throws OAuthExchangeFailedException when iOS client_id is not configured`() {
        assertThrows<OAuthExchangeFailedException> {
            exchanger(RestClient.builder(), iosClientId = "").exchange(Platform.IOS, "c", "v")
        }
    }

    @Test
    fun `exchange throws OAuthExchangeFailedException when iOS redirect_uri is not configured`() {
        assertThrows<OAuthExchangeFailedException> {
            exchanger(RestClient.builder(), iosRedirectUri = "").exchange(Platform.IOS, "c", "v")
        }
    }

    @Test
    fun `exchange short-circuits without calling Google when the requested platform is not configured`() {
        val builder = RestClient.builder()
        val server = MockRestServiceServer.bindTo(builder).build()

        assertThrows<OAuthExchangeFailedException> {
            exchanger(builder, iosClientId = "", iosRedirectUri = "")
                .exchange(Platform.IOS, "c", "v")
        }
        server.verify()
    }

    @Test
    fun `exchange throws OAuthExchangeFailedException when Google returns 4xx`() {
        val builder = RestClient.builder()
        val server = MockRestServiceServer.bindTo(builder).build()
        server.expect(requestTo(tokenEndpoint))
            .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""{"error":"invalid_grant"}"""))

        assertThrows<OAuthExchangeFailedException> {
            exchanger(builder).exchange(Platform.ANDROID, "bad", "v")
        }
    }

    @Test
    fun `exchange throws OAuthExchangeFailedException when Google returns 5xx`() {
        val builder = RestClient.builder()
        val server = MockRestServiceServer.bindTo(builder).build()
        server.expect(requestTo(tokenEndpoint)).andRespond(withServerError())

        assertThrows<OAuthExchangeFailedException> {
            exchanger(builder).exchange(Platform.ANDROID, "c", "v")
        }
    }

    @Test
    fun `exchange throws OAuthExchangeFailedException when response is missing id_token`() {
        val builder = RestClient.builder()
        val server = MockRestServiceServer.bindTo(builder).build()
        server.expect(requestTo(tokenEndpoint))
            .andRespond(withSuccess("""{"access_token":"a"}""", MediaType.APPLICATION_JSON))

        assertThrows<OAuthExchangeFailedException> {
            exchanger(builder).exchange(Platform.ANDROID, "c", "v")
        }
    }

    @Test
    fun `exchange throws OAuthExchangeFailedException when id_token decoder rejects the token`() {
        val builder = RestClient.builder()
        val server = MockRestServiceServer.bindTo(builder).build()
        server.expect(requestTo(tokenEndpoint))
            .andRespond(withSuccess("""{"id_token":"a.b.c"}""", MediaType.APPLICATION_JSON))

        whenever(idTokenDecoder.decode("a.b.c", androidClientId))
            .thenThrow(InvalidIdTokenException("expired id_token"))

        assertThrows<OAuthExchangeFailedException> {
            exchanger(builder).exchange(Platform.ANDROID, "c", "v")
        }
    }

    private fun exchanger(
        builder: RestClient.Builder,
        androidClientId: String = this.androidClientId,
        androidRedirectUri: String = this.androidRedirectUri,
        iosClientId: String = this.iosClientId,
        iosRedirectUri: String = this.iosRedirectUri,
    ): GoogleIdentityExchanger = GoogleIdentityExchanger(
        builder, idTokenDecoder, tokenEndpoint,
        androidClientId, androidRedirectUri,
        iosClientId, iosRedirectUri,
    )
}
