package com.gscotrim.mate.lesson.media

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class FakeStoragePortTest {

    private val storagePort = FakeStoragePort()

    private val key = "media/abc123.svg"
    private val contentType = "image/svg+xml"
    private val byteSize = 2048L

    @Test
    fun `presignPut returns a url containing the key`() {
        val presignedUpload = storagePort.presignPut(key, contentType)

        assertThat(presignedUpload.url.toString()).contains(key)
    }

    @Test
    fun `exists is false before a put and true after`() {
        assertThat(storagePort.exists(key)).isFalse()

        storagePort.put(key, byteSize, contentType)

        assertThat(storagePort.exists(key)).isTrue()
    }

    @Test
    fun `head returns the stored size and content type after a put`() {
        storagePort.put(key, byteSize, contentType)

        val storedObjectInfo = storagePort.head(key)

        assertThat(storedObjectInfo).isEqualTo(StoredObjectInfo(byteSize = byteSize, contentType = contentType))
    }

    @Test
    fun `head returns null when the key was never put`() {
        assertThat(storagePort.head(key)).isNull()
    }

    @Test
    fun `presignGet returns a stable url for a given key`() {
        val first = storagePort.presignGet(key)
        val second = storagePort.presignGet(key)

        assertThat(first).isEqualTo(second)
        assertThat(first.toString()).contains(key)
    }
}
