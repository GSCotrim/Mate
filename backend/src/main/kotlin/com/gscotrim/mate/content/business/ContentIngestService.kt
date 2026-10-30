package com.gscotrim.mate.content.business

import com.gscotrim.mate.content.ingest.ArchiveUnpacker
import com.gscotrim.mate.content.ingest.BundleHasher
import com.gscotrim.mate.content.ingest.ReleaseArchive
import com.gscotrim.mate.content.ingest.ReleaseDownloader
import com.gscotrim.mate.content.model.ContentVersionDetails
import com.gscotrim.mate.content.repository.ContentVersionRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator

enum class IngestOutcome {
    SYNCED,
    UNCHANGED
}

data class IngestResult(
    val status: IngestOutcome,
    val version: String
)

@Service
class ContentIngestService(
    private val releaseDownloader: ReleaseDownloader,
    private val archiveUnpacker: ArchiveUnpacker,
    private val bundleHasher: BundleHasher,
    private val contentSyncService: ContentSyncService,
    private val contentVersionRepository: ContentVersionRepository
) {

    private val log = LoggerFactory.getLogger(javaClass)

    fun ingest(version: String, releaseRef: String?): IngestResult {
        var archive: ReleaseArchive? = null
        try {
            archive = releaseDownloader.download(version)
            val workingDirectory = Files.createTempDirectory(WORKING_DIRECTORY_PREFIX)
            try {
                archiveUnpacker.unpack(archive.file, workingDirectory)
                val bundleHash = bundleHasher.hash(workingDirectory)
                if (bundleHash == contentVersionRepository.findLatest()?.bundleHash) {
                    return IngestResult(IngestOutcome.UNCHANGED, version)
                }
                contentSyncService.syncAndRecord(
                    workingDirectory.toFile(),
                    ContentVersionDetails(version, releaseRef, bundleHash)
                )
                return IngestResult(IngestOutcome.SYNCED, version)
            } finally {
                deleteRecursively(workingDirectory)
            }
        } finally {
            archive?.file?.let { deleteQuietly(it) }
        }
    }

    private fun deleteRecursively(directory: Path) {
        try {
            if (!Files.exists(directory)) {
                return
            }
            Files.walk(directory).use { stream ->
                stream.sorted(Comparator.reverseOrder()).forEach { deleteQuietly(it) }
            }
        } catch (ex: IOException) {
            log.warn("Failed to clean up working directory {}: {}", directory, ex.message)
        }
    }

    private fun deleteQuietly(path: Path) {
        try {
            Files.deleteIfExists(path)
        } catch (ex: IOException) {
            log.warn("Failed to delete {}: {}", path, ex.message)
        }
    }

    companion object {
        private const val WORKING_DIRECTORY_PREFIX = "content-ingest"
    }
}
