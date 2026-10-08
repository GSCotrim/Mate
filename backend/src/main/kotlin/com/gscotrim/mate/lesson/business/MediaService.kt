package com.gscotrim.mate.lesson.business

import com.gscotrim.mate.lesson.media.StoragePort
import com.gscotrim.mate.lesson.model.MediaAsset
import com.gscotrim.mate.lesson.model.MediaAssetStatus
import com.gscotrim.mate.lesson.model.dto.MediaMintRequest
import com.gscotrim.mate.lesson.model.dto.MediaMintResponse
import com.gscotrim.mate.lesson.repository.MediaAssetRepository
import com.gscotrim.mate.shared.config.MediaProperties
import com.gscotrim.mate.shared.exceptions.InvalidMediaRequestException
import com.gscotrim.mate.shared.exceptions.MediaAssetNotFoundException
import com.gscotrim.mate.shared.exceptions.MediaConfirmationFailedException
import org.springframework.stereotype.Service
import java.time.Clock
import java.time.Instant
import java.util.UUID

@Service
class MediaService(
    private val mediaAssetRepository: MediaAssetRepository,
    private val storagePort: StoragePort,
    private val mediaProperties: MediaProperties,
    private val clock: Clock
) {

    fun mint(request: MediaMintRequest): MediaMintResponse {
        val mediaContentType = MediaContentType.fromMimeType(request.contentType)
            ?: throw InvalidMediaRequestException("Unsupported content type: ${request.contentType}")
        validateByteSize(request.byteSize)
        validateChecksum(request.checksum)

        val key = deriveKey(request.checksum, mediaContentType)

        val existingMedia = mediaAssetRepository.findByStorageKey(key)
        if (existingMedia != null) {
            return when (existingMedia.status) {
                MediaAssetStatus.CONFIRMED ->
                    toMintResponse(existingMedia, uploadUrl = null, uploadExpiresAt = null)
                MediaAssetStatus.PENDING -> {
                    val presignedUpload = storagePort.presignPut(key, existingMedia.contentType)
                    toMintResponse(existingMedia, presignedUpload.url, presignedUpload.expiresAt)
                }
            }
        }

        val mediaAsset = MediaAsset(
            id = UUID.randomUUID(),
            storageKey = key,
            contentType = mediaContentType.mimeType,
            byteSize = request.byteSize,
            checksum = request.checksum,
            width = request.width,
            height = request.height,
            altText = request.altText,
            status = MediaAssetStatus.PENDING,
            createdAt = Instant.now(clock)
        )
        val saved = mediaAssetRepository.save(mediaAsset)
        val presignedUpload = storagePort.presignPut(key, mediaContentType.mimeType)
        return toMintResponse(saved, presignedUpload.url, presignedUpload.expiresAt)
    }

    fun confirm(id: UUID): MediaMintResponse {
        val mediaAsset = mediaAssetRepository.findById(id)
            ?: throw MediaAssetNotFoundException(id)

        if (mediaAsset.status == MediaAssetStatus.CONFIRMED) {
            return toMintResponse(mediaAsset, uploadUrl = null, uploadExpiresAt = null)
        }

        val storedObjectInfo = storagePort.head(mediaAsset.storageKey)
        if (storedObjectInfo == null ||
            storedObjectInfo.byteSize != mediaAsset.byteSize ||
            storedObjectInfo.contentType != mediaAsset.contentType
        ) {
            mediaAssetRepository.deleteById(id)
            throw MediaConfirmationFailedException(
                "Uploaded object for key '${mediaAsset.storageKey}' is missing or does not match the minted metadata"
            )
        }

        val confirmed = mediaAssetRepository.save(mediaAsset.copy(status = MediaAssetStatus.CONFIRMED))
        return toMintResponse(confirmed, uploadUrl = null, uploadExpiresAt = null)
    }

    private fun validateByteSize(byteSize: Long) {
        if (byteSize <= MINIMUM_BYTE_SIZE) {
            throw InvalidMediaRequestException("Byte size must be greater than $MINIMUM_BYTE_SIZE")
        }
        if (byteSize > mediaProperties.maxUploadBytes) {
            throw InvalidMediaRequestException(
                "Byte size $byteSize exceeds the maximum of ${mediaProperties.maxUploadBytes}"
            )
        }
    }

    private fun validateChecksum(checksum: String) {
        if (!CHECKSUM_PATTERN.matches(checksum)) {
            throw InvalidMediaRequestException("Checksum must be a 64-character lowercase hex string")
        }
    }

    private fun deriveKey(checksum: String, mediaContentType: MediaContentType): String =
        "$KEY_PREFIX$checksum.${mediaContentType.fileExtension}"

    private fun toMintResponse(
        mediaAsset: MediaAsset,
        uploadUrl: java.net.URI?,
        uploadExpiresAt: Instant?
    ): MediaMintResponse =
        MediaMintResponse(
            id = mediaAsset.id,
            key = mediaAsset.storageKey,
            status = mediaAsset.status.name,
            uploadUrl = uploadUrl,
            uploadExpiresAt = uploadExpiresAt
        )

    companion object {
        const val KEY_PREFIX = "media/"
        private const val MINIMUM_BYTE_SIZE = 0L
        private val CHECKSUM_PATTERN = Regex("^[0-9a-f]{64}$")
    }
}
