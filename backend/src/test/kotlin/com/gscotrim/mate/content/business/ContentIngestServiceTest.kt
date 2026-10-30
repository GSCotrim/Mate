package com.gscotrim.mate.content.business

import com.gscotrim.mate.content.ingest.ArchiveUnpacker
import com.gscotrim.mate.content.ingest.BundleHasher
import com.gscotrim.mate.content.ingest.ReleaseArchive
import com.gscotrim.mate.content.ingest.ReleaseDownloader
import com.gscotrim.mate.content.model.ContentVersion
import com.gscotrim.mate.content.model.ContentVersionDetails
import com.gscotrim.mate.content.repository.ContentVersionRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.util.UUID

class ContentIngestServiceTest {

    private val downloader = mock<ReleaseDownloader>()
    private val unpacker = mock<ArchiveUnpacker>()
    private val hasher = mock<BundleHasher>()
    private val syncService = mock<ContentSyncService>()
    private val versionRepository = mock<ContentVersionRepository>()

    private val service = ContentIngestService(downloader, unpacker, hasher, syncService, versionRepository)

    @Test
    fun `applies when hash differs from latest`() {
        val archiveFile = Files.createTempFile("a", ".zip")
        whenever(downloader.download("content-v2")).thenReturn(ReleaseArchive(archiveFile))
        whenever(hasher.hash(any())).thenReturn("sha256:new")
        whenever(versionRepository.findLatest()).thenReturn(latest("sha256:old"))

        val outcome = service.ingest("content-v2", "ref")

        assertEquals(IngestOutcome.SYNCED, outcome.status)
        assertEquals("content-v2", outcome.version)
        verify(syncService).syncAndRecord(any(), eq(ContentVersionDetails("content-v2", "ref", "sha256:new")))
    }

    @Test
    fun `skips when hash equals latest and never syncs`() {
        val archiveFile = Files.createTempFile("a", ".zip")
        whenever(downloader.download("content-v2")).thenReturn(ReleaseArchive(archiveFile))
        whenever(hasher.hash(any())).thenReturn("sha256:same")
        whenever(versionRepository.findLatest()).thenReturn(latest("sha256:same"))

        val outcome = service.ingest("content-v2", null)

        assertEquals(IngestOutcome.UNCHANGED, outcome.status)
        verify(syncService, never()).syncAndRecord(any(), any())
    }

    @Test
    fun `deletes the temp archive even on the unchanged path`() {
        val archiveFile = Files.createTempFile("a", ".zip")
        whenever(downloader.download(any())).thenReturn(ReleaseArchive(archiveFile))
        whenever(hasher.hash(any())).thenReturn("sha256:same")
        whenever(versionRepository.findLatest()).thenReturn(latest("sha256:same"))

        service.ingest("content-v2", null)

        assertFalse(Files.exists(archiveFile))
    }

    private fun latest(hash: String) =
        ContentVersion(UUID.randomUUID(), "content-v1", null, hash, Instant.now())
}
