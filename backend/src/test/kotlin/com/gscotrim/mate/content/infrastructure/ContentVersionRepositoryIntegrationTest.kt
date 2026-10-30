package com.gscotrim.mate.content.infrastructure

import com.gscotrim.mate.TestcontainersConfiguration
import com.gscotrim.mate.content.model.ContentVersion
import com.gscotrim.mate.content.repository.ContentVersionRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.jdbc.Sql
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

@Tag("integration")
@SpringBootTest
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("test")
class ContentVersionRepositoryIntegrationTest {

    @Autowired
    private lateinit var repository: ContentVersionRepository

    @Test
    fun `findLatest returns null when empty`() {
        assertNull(repository.findLatest())
    }

    @Test
    @Sql(statements = ["DELETE FROM content_version"], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    fun `append persists a row and findLatest reads it back`() {
        val row = ContentVersion(
            id = UUID.randomUUID(),
            version = "content-v1",
            releaseRef = "https://example/releases/1",
            bundleHash = "sha256:abc",
            loadedAt = Instant.now().truncatedTo(ChronoUnit.MILLIS)
        )

        repository.append(row)

        val latest = repository.findLatest()!!
        assertEquals(row.version, latest.version)
        assertEquals(row.bundleHash, latest.bundleHash)
        assertEquals(row.releaseRef, latest.releaseRef)
    }

    @Test
    @Sql(statements = ["DELETE FROM content_version"], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    fun `findLatest uses id tiebreak on identical loaded_at`() {
        val sameInstant = Instant.now().truncatedTo(ChronoUnit.MILLIS)
        val low = UUID.fromString("00000000-0000-0000-0000-000000000001")
        val high = UUID.fromString("ff000000-0000-0000-0000-000000000000")
        repository.append(ContentVersion(low, "content-v1", null, "sha256:a", sameInstant))
        repository.append(ContentVersion(high, "content-v2", null, "sha256:b", sameInstant))

        assertEquals("content-v2", repository.findLatest()!!.version)
    }
}
