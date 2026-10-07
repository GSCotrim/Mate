package com.gscotrim.mate.lesson.infrastructure

import com.gscotrim.mate.lesson.media.PresignedUpload
import com.gscotrim.mate.lesson.media.StoragePort
import com.gscotrim.mate.lesson.media.StoredObjectInfo
import com.gscotrim.mate.shared.config.MediaProperties
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.core.exception.SdkException
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.S3Configuration
import software.amazon.awssdk.services.s3.model.GetObjectRequest
import software.amazon.awssdk.services.s3.model.HeadObjectRequest
import software.amazon.awssdk.services.s3.model.NoSuchKeyException
import software.amazon.awssdk.services.s3.model.PutObjectRequest
import software.amazon.awssdk.services.s3.presigner.S3Presigner
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest
import java.net.URI
import java.time.Duration
import java.time.Instant

@ConditionalOnProperty("app.media.enabled", havingValue = "true")
@Component
class S3StoragePort(
    private val mediaProperties: MediaProperties
) : StoragePort {

    private val credentialsProvider = StaticCredentialsProvider.create(
        AwsBasicCredentials.create(mediaProperties.accessKey, mediaProperties.secretKey)
    )

    private val serviceConfiguration = S3Configuration.builder()
        .pathStyleAccessEnabled(mediaProperties.forcePathStyle)
        .build()

    private val endpointOverride: URI? =
        if (mediaProperties.endpoint.isNotBlank()) URI.create(mediaProperties.endpoint) else null

    private val s3Client: S3Client = S3Client.builder()
        .region(Region.of(mediaProperties.region))
        .credentialsProvider(credentialsProvider)
        .serviceConfiguration(serviceConfiguration)
        .apply { endpointOverride?.let { endpointOverride(it) } }
        .build()

    private val s3Presigner: S3Presigner = S3Presigner.builder()
        .region(Region.of(mediaProperties.region))
        .credentialsProvider(credentialsProvider)
        .serviceConfiguration(serviceConfiguration)
        .apply { endpointOverride?.let { endpointOverride(it) } }
        .build()

    override fun presignPut(key: String, contentType: String): PresignedUpload {
        val expiration = Duration.ofSeconds(mediaProperties.presignPutTtlSeconds)
        val putObjectRequest = PutObjectRequest.builder()
            .bucket(mediaProperties.bucket)
            .key(key)
            .contentType(contentType)
            .build()
        val presignRequest = PutObjectPresignRequest.builder()
            .signatureDuration(expiration)
            .putObjectRequest(putObjectRequest)
            .build()
        val presigned = s3Presigner.presignPutObject(presignRequest)
        return PresignedUpload(
            url = presigned.url().toURI(),
            expiresAt = Instant.now().plus(expiration)
        )
    }

    override fun presignGet(key: String): URI {
        val getObjectRequest = GetObjectRequest.builder()
            .bucket(mediaProperties.bucket)
            .key(key)
            .build()
        val presignRequest = GetObjectPresignRequest.builder()
            .signatureDuration(Duration.ofSeconds(mediaProperties.presignGetTtlSeconds))
            .getObjectRequest(getObjectRequest)
            .build()
        return s3Presigner.presignGetObject(presignRequest).url().toURI()
    }

    override fun exists(key: String): Boolean = head(key) != null

    override fun head(key: String): StoredObjectInfo? {
        val headObjectRequest = HeadObjectRequest.builder()
            .bucket(mediaProperties.bucket)
            .key(key)
            .build()
        return try {
            val response = s3Client.headObject(headObjectRequest)
            StoredObjectInfo(
                byteSize = response.contentLength(),
                contentType = response.contentType()
            )
        } catch (notFound: NoSuchKeyException) {
            null
        } catch (sdkException: SdkException) {
            if (isNotFound(sdkException)) null else throw sdkException
        }
    }

    private fun isNotFound(sdkException: SdkException): Boolean {
        val message = sdkException.message ?: return false
        return message.contains(NOT_FOUND_STATUS_TEXT, ignoreCase = true)
    }

    companion object {
        private const val NOT_FOUND_STATUS_TEXT = "Status Code: 404"
    }
}
