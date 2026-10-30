package com.gscotrim.mate.content.infrastructure

import com.gscotrim.mate.content.model.ContentVersion
import com.gscotrim.mate.content.repository.ContentVersionRepository
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import java.sql.Timestamp

@Repository
class ContentVersionRepositoryImpl(
    private val contentVersionJpaRepository: ContentVersionJpaRepository,
    private val namedParameterJdbcTemplate: NamedParameterJdbcTemplate
) : ContentVersionRepository {

    override fun append(version: ContentVersion) {
        val parameters = MapSqlParameterSource()
            .addValue("id", version.id)
            .addValue("version", version.version)
            .addValue("releaseRef", version.releaseRef)
            .addValue("bundleHash", version.bundleHash)
            .addValue("loadedAt", Timestamp.from(version.loadedAt))
        namedParameterJdbcTemplate.update(INSERT_SQL, parameters)
    }

    override fun findLatest(): ContentVersion? =
        contentVersionJpaRepository.findLatest()?.toContentVersion()

    companion object {
        private val INSERT_SQL = """
            INSERT INTO content_version (id, version, release_ref, bundle_hash, loaded_at)
            VALUES (:id, :version, :releaseRef, :bundleHash, :loadedAt)
        """.trimIndent()
    }
}
