package com.gscotrim.mate.lesson.media

import java.net.URI
import java.time.Instant

class FakeStoragePort : StoragePort {

    private val objects = mutableMapOf<String, StoredObjectInfo>()

    fun put(key: String, byteSize: Long, contentType: String) {
        objects[key] = StoredObjectInfo(byteSize = byteSize, contentType = contentType)
    }

    fun remove(key: String) {
        objects.remove(key)
    }

    override fun presignPut(key: String, contentType: String): PresignedUpload =
        PresignedUpload(
            url = URI.create("$FAKE_BUCKET_BASE_URL/$key?upload=true"),
            expiresAt = Instant.parse(FAKE_EXPIRY)
        )

    override fun presignGet(key: String): URI =
        URI.create("$FAKE_BUCKET_BASE_URL/$key")

    override fun exists(key: String): Boolean = objects.containsKey(key)

    override fun head(key: String): StoredObjectInfo? = objects[key]

    companion object {
        const val FAKE_BUCKET_BASE_URL = "http://fake-bucket"
        private const val FAKE_EXPIRY = "2099-01-01T00:00:00Z"
    }
}
