package com.gscotrim.mate.lesson.business

import com.gscotrim.mate.lesson.media.FakeStoragePort
import com.gscotrim.mate.lesson.model.MediaAssetStatus
import com.gscotrim.mate.lesson.model.dto.MediaMintRequest
import com.gscotrim.mate.shared.config.MediaProperties
import com.gscotrim.mate.shared.exceptions.InvalidMediaRequestException
import com.gscotrim.mate.shared.exceptions.MediaAssetNotFoundException
import com.gscotrim.mate.shared.exceptions.MediaConfirmationFailedException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

class MediaServiceTest {

    private val checksum = "a".repeat(64)
    private val svgContentType = "image/svg+xml"
    private val maxUploadBytes = 8_388_608L

    private val repository = InMemoryMediaAssetRepository()
    private val storagePort = FakeStoragePort()
    private val mediaProperties = MediaProperties(
        bucket = "test-media",
        endpoint = "",
        region = "us-east-1",
        accessKey = "key",
        secretKey = "secret",
        forcePathStyle = true,
        presignGetTtlSeconds = 3600,
        presignPutTtlSeconds = 600,
        maxUploadBytes = maxUploadBytes
    )
    private val clock = Clock.fixed(Instant.parse("2026-06-06T12:00:00Z"), ZoneOffset.UTC)
    private val service = MediaService(repository, storagePort, mediaProperties, clock)

    private fun mintRequest(
        contentType: String = svgContentType,
        byteSize: Long = 2048L,
        checksumValue: String = checksum
    ) = MediaMintRequest(
        contentType = contentType,
        byteSize = byteSize,
        checksum = checksumValue,
        altText = "A diagram",
        width = 320,
        height = 240
    )

    @Test
    fun `mint derives a content-addressed key and returns an upload url for a new asset`() {
        val response = service.mint(mintRequest())

        assertThat(response.key).isEqualTo("media/$checksum.svg")
        assertThat(response.status).isEqualTo(MediaAssetStatus.PENDING.name)
        assertThat(response.uploadUrl).isNotNull()
        assertThat(response.uploadUrl.toString()).contains(response.key)
        assertThat(repository.count()).isEqualTo(1)
    }

    @Test
    fun `mint maps content types to the correct file extension`() {
        assertThat(service.mint(mintRequest(contentType = "image/png")).key).endsWith(".png")
        assertThat(service.mint(mintRequest(contentType = "image/jpeg", checksumValue = "b".repeat(64))).key)
            .endsWith(".jpg")
        assertThat(service.mint(mintRequest(contentType = "image/webp", checksumValue = "c".repeat(64))).key)
            .endsWith(".webp")
    }

    @Test
    fun `mint rejects a content type outside the allowlist`() {
        assertThatThrownBy { service.mint(mintRequest(contentType = "image/gif")) }
            .isInstanceOf(InvalidMediaRequestException::class.java)
    }

    @Test
    fun `mint rejects byte size over the maximum`() {
        assertThatThrownBy { service.mint(mintRequest(byteSize = maxUploadBytes + 1)) }
            .isInstanceOf(InvalidMediaRequestException::class.java)
    }

    @Test
    fun `mint rejects a non-positive byte size`() {
        assertThatThrownBy { service.mint(mintRequest(byteSize = 0)) }
            .isInstanceOf(InvalidMediaRequestException::class.java)
    }

    @Test
    fun `mint rejects a malformed checksum`() {
        assertThatThrownBy { service.mint(mintRequest(checksumValue = "not-a-hex")) }
            .isInstanceOf(InvalidMediaRequestException::class.java)
        assertThatThrownBy { service.mint(mintRequest(checksumValue = "A".repeat(64))) }
            .isInstanceOf(InvalidMediaRequestException::class.java)
    }

    @Test
    fun `mint re-issues an upload url for an existing pending asset without a new row`() {
        val first = service.mint(mintRequest())

        val second = service.mint(mintRequest())

        assertThat(second.id).isEqualTo(first.id)
        assertThat(second.uploadUrl).isNotNull()
        assertThat(second.uploadUrl.toString()).contains(second.key)
        assertThat(repository.count()).isEqualTo(1)
    }

    @Test
    fun `mint is a no-op for an existing confirmed asset without a new row`() {
        val minted = service.mint(mintRequest())
        storagePort.put(minted.key, byteSize = 2048L, contentType = svgContentType)
        service.confirm(minted.id)

        val remint = service.mint(mintRequest())

        assertThat(remint.id).isEqualTo(minted.id)
        assertThat(remint.uploadUrl).isNull()
        assertThat(repository.count()).isEqualTo(1)
    }

    @Test
    fun `confirm flips pending to confirmed when the head matches`() {
        val minted = service.mint(mintRequest())
        storagePort.put(minted.key, byteSize = 2048L, contentType = svgContentType)

        val confirmed = service.confirm(minted.id)

        assertThat(confirmed.status).isEqualTo(MediaAssetStatus.CONFIRMED.name)
        assertThat(repository.findById(minted.id)?.status).isEqualTo(MediaAssetStatus.CONFIRMED)
    }

    @Test
    fun `confirm returns 409 and deletes the row when the object is missing`() {
        val minted = service.mint(mintRequest())

        assertThatThrownBy { service.confirm(minted.id) }
            .isInstanceOf(MediaConfirmationFailedException::class.java)
        assertThat(repository.findById(minted.id)).isNull()
    }

    @Test
    fun `confirm returns 409 and deletes the row when the size mismatches`() {
        val minted = service.mint(mintRequest())
        storagePort.put(minted.key, byteSize = 9999L, contentType = svgContentType)

        assertThatThrownBy { service.confirm(minted.id) }
            .isInstanceOf(MediaConfirmationFailedException::class.java)
        assertThat(repository.findById(minted.id)).isNull()
    }

    @Test
    fun `confirm is a no-op when already confirmed`() {
        val minted = service.mint(mintRequest())
        storagePort.put(minted.key, byteSize = 2048L, contentType = svgContentType)
        service.confirm(minted.id)
        storagePort.remove(minted.key)

        val reconfirmed = service.confirm(minted.id)

        assertThat(reconfirmed.status).isEqualTo(MediaAssetStatus.CONFIRMED.name)
        assertThat(repository.findById(minted.id)).isNotNull()
    }

    @Test
    fun `confirm throws not found for an unknown id`() {
        assertThatThrownBy { service.confirm(UUID.randomUUID()) }
            .isInstanceOf(MediaAssetNotFoundException::class.java)
    }
}
