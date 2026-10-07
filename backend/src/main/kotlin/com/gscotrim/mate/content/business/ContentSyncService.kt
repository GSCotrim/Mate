package com.gscotrim.mate.content.business

import com.gscotrim.mate.content.ContentMapper
import com.gscotrim.mate.content.ContentParser
import com.gscotrim.mate.content.ContentValidationException
import com.gscotrim.mate.content.MediaReferenceValidator
import com.gscotrim.mate.content.repository.ContentSyncRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.io.File

@Service
class ContentSyncService(
    private val parser: ContentParser,
    private val mapper: ContentMapper,
    private val syncRepository: ContentSyncRepository,
    private val mediaReferenceValidator: MediaReferenceValidator,
    @param:Value("\${app.content.dir:content}")
    private val contentDir: String
) {

    private val log = LoggerFactory.getLogger(javaClass)

    fun syncAll() {
        val contentDirectory = File(contentDir)
        if (!contentDirectory.isDirectory) {
            throw ContentValidationException(
                "Content sync: '${contentDirectory.absolutePath}' is not a directory"
            )
        }

        val files = contentDirectory.listFiles { file -> file.extension.lowercase() in CONTENT_FILE_EXTENSIONS }
            ?.sortedBy { it.name }
            .orEmpty()

        if (files.isEmpty()) {
            throw ContentValidationException(
                "Content sync: no YAML files found in '${contentDirectory.absolutePath}'"
            )
        }

        for (file in files) {
            log.info("Content sync: processing '{}'", file.name)
            val manifest = parser.parse(file.toPath())
            mediaReferenceValidator.validate(manifest)
            val tree = mapper.map(manifest)
            syncRepository.sync(tree)
            log.info("Content sync: '{}' synced successfully", file.name)
        }

        log.info("Content sync: completed — {} file(s) synced", files.size)
    }

    companion object {
        val CONTENT_FILE_EXTENSIONS = setOf("yml", "yaml")
    }
}
