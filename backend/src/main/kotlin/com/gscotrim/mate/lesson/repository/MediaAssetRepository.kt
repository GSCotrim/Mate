package com.gscotrim.mate.lesson.repository

import com.gscotrim.mate.lesson.model.MediaAsset
import java.util.UUID

interface MediaAssetRepository {

    fun findByStorageKey(storageKey: String): MediaAsset?

    fun findById(id: UUID): MediaAsset?

    fun save(mediaAsset: MediaAsset): MediaAsset

    fun deleteById(id: UUID)
}
