package com.gscotrim.mate.lesson.infrastructure

import com.gscotrim.mate.lesson.model.MediaAsset
import com.gscotrim.mate.lesson.model.MediaAssetStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.UUID

class MediaAssetJpaExtensionsTest {

    private val mediaAsset = MediaAsset(
        id = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"),
        storageKey = "media/abc123.svg",
        contentType = "image/svg+xml",
        byteSize = 4096L,
        checksum = "abc123",
        width = 320,
        height = 240,
        altText = "A diagram",
        status = MediaAssetStatus.CONFIRMED,
        createdAt = Instant.parse("2026-06-06T12:00:00Z")
    )

    @Test
    fun `toJpa stores status as its name string`() {
        val jpa = mediaAsset.toJpa()

        assertThat(jpa.status).isEqualTo("CONFIRMED")
    }

    @Test
    fun `round trip preserves all fields including status enum`() {
        val roundTripped = mediaAsset.toJpa().toMediaAsset()

        assertThat(roundTripped).isEqualTo(mediaAsset)
    }

    @Test
    fun `round trip preserves null width and height and pending status`() {
        val pendingWithoutDimensions = mediaAsset.copy(
            width = null,
            height = null,
            status = MediaAssetStatus.PENDING
        )

        val roundTripped = pendingWithoutDimensions.toJpa().toMediaAsset()

        assertThat(roundTripped).isEqualTo(pendingWithoutDimensions)
        assertThat(pendingWithoutDimensions.toJpa().status).isEqualTo("PENDING")
    }
}
