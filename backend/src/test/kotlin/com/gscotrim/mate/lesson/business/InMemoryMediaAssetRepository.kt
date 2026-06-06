package com.gscotrim.mate.lesson.business

import com.gscotrim.mate.lesson.model.MediaAsset
import com.gscotrim.mate.lesson.repository.MediaAssetRepository
import java.util.UUID

class InMemoryMediaAssetRepository : MediaAssetRepository {

    private val assetsById = mutableMapOf<UUID, MediaAsset>()

    override fun findByStorageKey(storageKey: String): MediaAsset? =
        assetsById.values.firstOrNull { it.storageKey == storageKey }

    override fun findById(id: UUID): MediaAsset? = assetsById[id]

    override fun save(mediaAsset: MediaAsset): MediaAsset {
        assetsById[mediaAsset.id] = mediaAsset
        return mediaAsset
    }

    override fun deleteById(id: UUID) {
        assetsById.remove(id)
    }

    fun count(): Int = assetsById.size
}
