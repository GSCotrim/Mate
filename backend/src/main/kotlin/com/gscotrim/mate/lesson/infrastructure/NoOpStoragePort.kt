package com.gscotrim.mate.lesson.infrastructure

import com.gscotrim.mate.lesson.media.PresignedUpload
import com.gscotrim.mate.lesson.media.StoragePort
import com.gscotrim.mate.lesson.media.StoredObjectInfo
import com.gscotrim.mate.shared.exceptions.MediaDisabledException
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component
import java.net.URI

@Component
@ConditionalOnProperty("app.media.enabled", havingValue = "false", matchIfMissing = true)
class NoOpStoragePort : StoragePort {

    override fun presignPut(key: String, contentType: String): PresignedUpload = throw MediaDisabledException()

    override fun presignGet(key: String): URI = throw MediaDisabledException()

    override fun exists(key: String): Boolean = throw MediaDisabledException()

    override fun head(key: String): StoredObjectInfo? = throw MediaDisabledException()
}
