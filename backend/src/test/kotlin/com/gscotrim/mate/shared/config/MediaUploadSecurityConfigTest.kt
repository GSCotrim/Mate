package com.gscotrim.mate.shared.config

import com.gscotrim.mate.shared.security.MediaOperatorSecretFixture
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension

@ExtendWith(OutputCaptureExtension::class)
class MediaUploadSecurityConfigTest {

    private val config = MediaUploadSecurityConfig()

    @Test
    fun `warns at startup when media is enabled and the operator secret is blank`(output: CapturedOutput) {
        val manager = config.mediaOperatorAuthorizationManager(operatorSecret = "", mediaEnabled = true)

        assertThat(manager.hasUsableSecret).isFalse()
        assertThat(output.all).contains(UPLOAD_CLOSED_WARNING)
    }

    @Test
    fun `warns without printing the value when the operator secret is too short`(output: CapturedOutput) {
        val manager = config.mediaOperatorAuthorizationManager(operatorSecret = SHORT_SECRET, mediaEnabled = true)

        assertThat(manager.hasUsableSecret).isFalse()
        assertThat(output.all).contains(UPLOAD_CLOSED_WARNING)
        assertThat(output.all).doesNotContain(SHORT_SECRET)
    }

    @Test
    fun `does not warn when media is enabled and the operator secret is usable`(output: CapturedOutput) {
        val manager = config.mediaOperatorAuthorizationManager(
            operatorSecret = MediaOperatorSecretFixture.SECRET,
            mediaEnabled = true
        )

        assertThat(manager.hasUsableSecret).isTrue()
        assertThat(output.all).doesNotContain(UPLOAD_CLOSED_WARNING)
    }

    @Test
    fun `does not warn when media is disabled and the operator secret is blank`(output: CapturedOutput) {
        val manager = config.mediaOperatorAuthorizationManager(operatorSecret = "", mediaEnabled = false)

        assertThat(manager.hasUsableSecret).isFalse()
        assertThat(output.all).doesNotContain(UPLOAD_CLOSED_WARNING)
    }

    private companion object {
        const val UPLOAD_CLOSED_WARNING =
            "Media upload is closed: MEDIA_OPERATOR_SECRET is missing or shorter than 32 characters"
        const val SHORT_SECRET = "0123456789abcdef0123456789abcde"
    }
}
