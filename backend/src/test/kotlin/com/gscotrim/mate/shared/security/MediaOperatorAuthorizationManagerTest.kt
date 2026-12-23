package com.gscotrim.mate.shared.security

import io.sentry.util.HttpUtils
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.security.authentication.TestingAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.web.access.intercept.RequestAuthorizationContext
import java.util.function.Supplier

class MediaOperatorAuthorizationManagerTest {

    private val secret = MediaOperatorSecretFixture.SECRET

    @Test
    fun `the fixture secrets are distinct and long enough to be usable`() {
        assertThat(secret).hasSize(FIXTURE_SECRET_LENGTH)
        assertThat(MediaOperatorSecretFixture.WRONG_SECRET).hasSize(FIXTURE_SECRET_LENGTH).isNotEqualTo(secret)
    }

    @Test
    fun `grants when the header carries the exact secret`() {
        val manager = MediaOperatorAuthorizationManager(secret)

        assertThat(manager.hasUsableSecret).isTrue()
        assertThat(isGranted(manager, secret)).isTrue()
    }

    @Test
    fun `denies when the header is absent`() {
        assertThat(isGranted(MediaOperatorAuthorizationManager(secret), null)).isFalse()
    }

    @Test
    fun `denies a wrong value an empty value a prefix and a padded value`() {
        val manager = MediaOperatorAuthorizationManager(secret)

        assertThat(isGranted(manager, MediaOperatorSecretFixture.WRONG_SECRET)).isFalse()
        assertThat(isGranted(manager, "")).isFalse()
        assertThat(isGranted(manager, secret.dropLast(1))).isFalse()
        assertThat(isGranted(manager, "$secret ")).isFalse()
    }

    @ParameterizedTest
    @ValueSource(strings = [" %s ", "%s\n", "\t%s\r\n"])
    fun `trims the configured secret before comparing`(paddingPattern: String) {
        val manager = MediaOperatorAuthorizationManager(paddingPattern.format(secret))

        assertThat(manager.hasUsableSecret).isTrue()
        assertThat(isGranted(manager, secret)).isTrue()
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "   ", SHORT_SECRET, "$SHORT_SECRET "])
    fun `denies every header when the configured secret is unusable`(configuredSecret: String) {
        val manager = MediaOperatorAuthorizationManager(configuredSecret)

        assertThat(manager.hasUsableSecret).isFalse()
        assertThat(isGranted(manager, null)).isFalse()
        assertThat(isGranted(manager, "")).isFalse()
        assertThat(isGranted(manager, configuredSecret)).isFalse()
        assertThat(isGranted(manager, configuredSecret.trim())).isFalse()
        assertThat(isGranted(manager, secret)).isFalse()
    }

    @Test
    fun `accepts a configured secret of exactly the minimum length`() {
        val manager = MediaOperatorAuthorizationManager(MINIMUM_LENGTH_SECRET)

        assertThat(MINIMUM_LENGTH_SECRET).hasSize(MediaOperatorAuthorizationManager.MINIMUM_SECRET_LENGTH)
        assertThat(manager.hasUsableSecret).isTrue()
        assertThat(isGranted(manager, MINIMUM_LENGTH_SECRET)).isTrue()
    }

    @Test
    fun `the secret travels in a header the error reporter removes`() {
        assertThat(MediaOperatorAuthorizationManager.HEADER).isEqualTo(EXPECTED_HEADER)
        assertThat(HttpUtils.containsSensitiveHeader(MediaOperatorAuthorizationManager.HEADER)).isTrue()
    }

    private fun isGranted(manager: MediaOperatorAuthorizationManager, presentedSecret: String?): Boolean {
        val request = MockHttpServletRequest()
        presentedSecret?.let { request.addHeader(MediaOperatorAuthorizationManager.HEADER, it) }
        return manager.check(ANY_AUTHENTICATION, RequestAuthorizationContext(request)).isGranted
    }

    private companion object {
        const val FIXTURE_SECRET_LENGTH = 64
        const val SHORT_SECRET = "0123456789abcdef0123456789abcde"
        const val MINIMUM_LENGTH_SECRET = "0123456789abcdef0123456789abcdef"
        const val EXPECTED_HEADER = "X-API-Key"
        val ANY_AUTHENTICATION = Supplier<Authentication> { TestingAuthenticationToken("anyone", "none") }
    }
}
