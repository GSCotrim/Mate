package com.gscotrim.mate.lesson.infrastructure

import com.gscotrim.mate.shared.config.MediaProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.testcontainers.containers.MinIOContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.utility.DockerImageName
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.S3Configuration
import software.amazon.awssdk.services.s3.model.CreateBucketRequest
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

@Tag("integration")
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class S3StoragePortIntegrationTest {

    private val bucket = "mate-media-it"
    private val accessKey = "minioadmin"
    private val secretKey = "minioadmin"
    private val region = "us-east-1"

    private lateinit var mediaProperties: MediaProperties
    private lateinit var storagePort: S3StoragePort

    private val httpClient = HttpClient.newHttpClient()

    @BeforeAll
    fun setUp() {
        val endpoint = minioContainer.s3URL

        val s3Client = S3Client.builder()
            .region(Region.of(region))
            .endpointOverride(URI.create(endpoint))
            .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)))
            .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
            .build()
        s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build())

        mediaProperties = MediaProperties(
            bucket = bucket,
            endpoint = endpoint,
            region = region,
            accessKey = accessKey,
            secretKey = secretKey,
            forcePathStyle = true,
            presignGetTtlSeconds = 3600,
            presignPutTtlSeconds = 600,
            maxUploadBytes = 8_388_608
        )
        storagePort = S3StoragePort(mediaProperties)
    }

    @Test
    fun `presigned PUT then GET round trips and head reports size and content type`() {
        val key = "media/${"a".repeat(64)}.svg"
        val contentType = "image/svg+xml"
        val payload = """<svg xmlns="http://www.w3.org/2000/svg"></svg>""".toByteArray()

        val presignedUpload = storagePort.presignPut(key, contentType)
        val putRequest = HttpRequest.newBuilder(presignedUpload.url)
            .header("Content-Type", contentType)
            .PUT(HttpRequest.BodyPublishers.ofByteArray(payload))
            .build()
        val putResponse = httpClient.send(putRequest, HttpResponse.BodyHandlers.ofString())
        assertThat(putResponse.statusCode()).isBetween(200, 299)

        assertThat(storagePort.exists(key)).isTrue()
        val storedObjectInfo = storagePort.head(key)
        assertThat(storedObjectInfo).isNotNull()
        assertThat(storedObjectInfo!!.byteSize).isEqualTo(payload.size.toLong())
        assertThat(storedObjectInfo.contentType).isEqualTo(contentType)

        val getResponse = httpClient.send(
            HttpRequest.newBuilder(storagePort.presignGet(key)).GET().build(),
            HttpResponse.BodyHandlers.ofByteArray()
        )
        assertThat(getResponse.statusCode()).isBetween(200, 299)
        assertThat(getResponse.body()).isEqualTo(payload)
    }

    @Test
    fun `head returns null and exists is false for an unknown key`() {
        val key = "media/${"f".repeat(64)}.png"

        assertThat(storagePort.head(key)).isNull()
        assertThat(storagePort.exists(key)).isFalse()
    }

    companion object {
        private const val MINIO_IMAGE = "quay.io/minio/minio:RELEASE.2025-09-07T16-13-09Z"
        private const val MINIO_COMPATIBLE_NAME = "minio/minio"

        @Container
        @JvmStatic
        val minioContainer: MinIOContainer = MinIOContainer(
            DockerImageName.parse(MINIO_IMAGE).asCompatibleSubstituteFor(MINIO_COMPATIBLE_NAME)
        )
            .withUserName("minioadmin")
            .withPassword("minioadmin")
    }
}
