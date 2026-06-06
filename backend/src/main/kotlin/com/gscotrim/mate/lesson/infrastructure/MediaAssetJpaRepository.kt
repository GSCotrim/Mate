package com.gscotrim.mate.lesson.infrastructure

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface MediaAssetJpaRepository : JpaRepository<MediaAssetJpa, UUID> {

    fun findByStorageKey(storageKey: String): MediaAssetJpa?

    fun findByStorageKeyInAndStatus(storageKeys: Collection<String>, status: String): List<MediaAssetJpa>

    fun existsByStorageKeyAndStatus(storageKey: String, status: String): Boolean
}
