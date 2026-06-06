package com.gscotrim.mate.lesson.media

import java.net.URI

interface StoragePort {

    fun presignPut(key: String, contentType: String): PresignedUpload

    fun presignGet(key: String): URI

    fun exists(key: String): Boolean

    fun head(key: String): StoredObjectInfo?
}
