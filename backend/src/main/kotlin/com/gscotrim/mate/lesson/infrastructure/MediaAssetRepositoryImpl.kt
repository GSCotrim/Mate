package com.gscotrim.mate.lesson.infrastructure

import com.gscotrim.mate.lesson.model.MediaAsset
import com.gscotrim.mate.lesson.model.MediaAssetStatus
import com.gscotrim.mate.lesson.repository.MediaAssetLookup
import com.gscotrim.mate.lesson.repository.MediaAssetRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class MediaAssetRepositoryImpl(
    private val mediaAssetJpaRepository: MediaAssetJpaRepository
) : MediaAssetRepository, MediaAssetLookup {

    override fun findByStorageKey(storageKey: String): MediaAsset? =
        mediaAssetJpaRepository.findByStorageKey(storageKey)?.toMediaAsset()

    override fun findById(id: UUID): MediaAsset? =
        mediaAssetJpaRepository.findById(id).orElse(null)?.toMediaAsset()

    override fun save(mediaAsset: MediaAsset): MediaAsset =
        mediaAssetJpaRepository.save(mediaAsset.toJpa()).toMediaAsset()

    override fun deleteById(id: UUID) =
        mediaAssetJpaRepository.deleteById(id)

    override fun isConfirmed(key: String): Boolean =
        mediaAssetJpaRepository.existsByStorageKeyAndStatus(key, MediaAssetStatus.CONFIRMED.name)

    override fun findConfirmed(keys: Collection<String>): List<MediaAsset> =
        if (keys.isEmpty()) {
            emptyList()
        } else {
            mediaAssetJpaRepository
                .findByStorageKeyInAndStatus(keys, MediaAssetStatus.CONFIRMED.name)
                .map { it.toMediaAsset() }
        }
}
