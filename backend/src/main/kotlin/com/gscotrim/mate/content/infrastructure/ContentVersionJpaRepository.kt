package com.gscotrim.mate.content.infrastructure

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.util.UUID

interface ContentVersionJpaRepository : JpaRepository<ContentVersionJpa, UUID> {

    @Query(
        value = "SELECT * FROM content_version ORDER BY loaded_at DESC, id DESC LIMIT 1",
        nativeQuery = true
    )
    fun findLatest(): ContentVersionJpa?
}
