package com.gscotrim.mate.lesson.infrastructure

import com.gscotrim.mate.lesson.media.StoragePort
import com.gscotrim.mate.shared.config.MediaConfig
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.runner.ApplicationContextRunner

class StoragePortSelectionTest {

    private val contextRunner = ApplicationContextRunner()
        .withUserConfiguration(
            MediaConfig::class.java,
            S3StoragePort::class.java,
            NoOpStoragePort::class.java
        )
        .withPropertyValues(
            "app.media.bucket=test-media",
            "app.media.endpoint=http://localhost:9000",
            "app.media.region=us-east-1",
            "app.media.access-key=test-access-key",
            "app.media.secret-key=test-secret-key",
            "app.media.force-path-style=true",
            "app.media.presign-get-ttl-seconds=3600",
            "app.media.presign-put-ttl-seconds=600",
            "app.media.max-upload-bytes=8388608"
        )

    @Test
    fun `disabled flag selects NoOpStoragePort`() {
        contextRunner
            .withPropertyValues("app.media.enabled=false")
            .run { context ->
                assertThat(context).hasSingleBean(StoragePort::class.java)
                assertThat(context.getBean(StoragePort::class.java)).isInstanceOf(NoOpStoragePort::class.java)
            }
    }

    @Test
    fun `enabled flag selects S3StoragePort`() {
        contextRunner
            .withPropertyValues("app.media.enabled=true")
            .run { context ->
                assertThat(context).hasSingleBean(StoragePort::class.java)
                assertThat(context.getBean(StoragePort::class.java)).isInstanceOf(S3StoragePort::class.java)
            }
    }

    @Test
    fun `absent flag selects NoOpStoragePort`() {
        contextRunner
            .run { context ->
                assertThat(context).hasSingleBean(StoragePort::class.java)
                assertThat(context.getBean(StoragePort::class.java)).isInstanceOf(NoOpStoragePort::class.java)
            }
    }
}
