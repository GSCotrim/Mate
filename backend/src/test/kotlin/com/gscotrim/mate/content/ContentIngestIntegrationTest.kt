package com.gscotrim.mate.content

import com.gscotrim.mate.TestcontainersConfiguration
import com.gscotrim.mate.content.controller.ContentIngestController
import com.gscotrim.mate.content.ingest.ReleaseArchive
import com.gscotrim.mate.content.ingest.ReleaseDownloader
import com.gscotrim.mate.shared.security.IngestTokenFilter
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class, ContentIngestIntegrationTest.FakeDownloaderConfig::class)
@ActiveProfiles("test")
class ContentIngestIntegrationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @AfterEach
    fun cleanUpPersistedState() {
        jdbcTemplate.execute("DELETE FROM lesson_blocks")
        jdbcTemplate.execute("DELETE FROM exercise_options")
        jdbcTemplate.execute("DELETE FROM exercises")
        jdbcTemplate.execute("DELETE FROM lessons")
        jdbcTemplate.execute("DELETE FROM tracks")
        jdbcTemplate.execute("DELETE FROM topics")
        jdbcTemplate.execute("DELETE FROM subjects")
        jdbcTemplate.execute("DELETE FROM content_version")
    }

    @Test
    fun `valid token ingests a fresh bundle and records one content version row`() {
        FakeDownloaderConfig.nextArchive = zipOf(SUBJECT_ENTRY_NAME to VALID_SUBJECT_YAML)

        mockMvc.perform(
            post(ContentIngestController.INGEST_PATH)
                .header(IngestTokenFilter.HEADER, INGEST_SECRET)
                .contentType(MediaType.APPLICATION_JSON)
                .content(ingestRequestBody(CONTENT_VERSION))
        ).andExpect(status().isOk)

        assertEquals(1, contentVersionRowCount())
        assertEquals(1, subjectRowCountFor(FIXTURE_SUBJECT_SLUG))
    }

    @Test
    fun `re-ingesting the identical bundle reports unchanged and records no additional row`() {
        FakeDownloaderConfig.nextArchive = zipOf(SUBJECT_ENTRY_NAME to VALID_SUBJECT_YAML)

        mockMvc.perform(
            post(ContentIngestController.INGEST_PATH)
                .header(IngestTokenFilter.HEADER, INGEST_SECRET)
                .contentType(MediaType.APPLICATION_JSON)
                .content(ingestRequestBody(CONTENT_VERSION))
        ).andExpect(status().isOk)

        FakeDownloaderConfig.nextArchive = zipOf(SUBJECT_ENTRY_NAME to VALID_SUBJECT_YAML)

        mockMvc.perform(
            post(ContentIngestController.INGEST_PATH)
                .header(IngestTokenFilter.HEADER, INGEST_SECRET)
                .contentType(MediaType.APPLICATION_JSON)
                .content(ingestRequestBody(SECOND_CONTENT_VERSION))
        ).andExpect(status().isOk)

        assertEquals(1, contentVersionRowCount())
    }

    @Test
    fun `missing token is rejected with 401 and nothing is persisted`() {
        FakeDownloaderConfig.nextArchive = zipOf(SUBJECT_ENTRY_NAME to VALID_SUBJECT_YAML)

        mockMvc.perform(
            post(ContentIngestController.INGEST_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .content(ingestRequestBody(CONTENT_VERSION))
        ).andExpect(status().isUnauthorized)

        assertEquals(0, contentVersionRowCount())
    }

    @Test
    fun `invalid token is rejected with 401 and nothing is persisted`() {
        FakeDownloaderConfig.nextArchive = zipOf(SUBJECT_ENTRY_NAME to VALID_SUBJECT_YAML)

        mockMvc.perform(
            post(ContentIngestController.INGEST_PATH)
                .header(IngestTokenFilter.HEADER, WRONG_INGEST_SECRET)
                .contentType(MediaType.APPLICATION_JSON)
                .content(ingestRequestBody(CONTENT_VERSION))
        ).andExpect(status().isUnauthorized)

        assertEquals(0, contentVersionRowCount())
    }

    @Test
    fun `a version that does not match content-vN is rejected with 400 and nothing is persisted`() {
        FakeDownloaderConfig.nextArchive = zipOf(SUBJECT_ENTRY_NAME to VALID_SUBJECT_YAML)

        mockMvc.perform(
            post(ContentIngestController.INGEST_PATH)
                .header(IngestTokenFilter.HEADER, INGEST_SECRET)
                .contentType(MediaType.APPLICATION_JSON)
                .content(ingestRequestBody(MALFORMED_VERSION))
        ).andExpect(status().isBadRequest)

        assertEquals(0, contentVersionRowCount())
    }

    @Test
    fun `an invalid content block is rejected with 422 and nothing is persisted`() {
        FakeDownloaderConfig.nextArchive = zipOf(SUBJECT_ENTRY_NAME to INVALID_SUBJECT_YAML)

        mockMvc.perform(
            post(ContentIngestController.INGEST_PATH)
                .header(IngestTokenFilter.HEADER, INGEST_SECRET)
                .contentType(MediaType.APPLICATION_JSON)
                .content(ingestRequestBody(CONTENT_VERSION))
        ).andExpect(status().isUnprocessableEntity)

        assertEquals(0, contentVersionRowCount())
    }

    @Test
    fun `a zip-slip entry is rejected with 422 and nothing is persisted`() {
        FakeDownloaderConfig.nextArchive = zipOf(ZIP_SLIP_ENTRY_NAME to VALID_SUBJECT_YAML)

        mockMvc.perform(
            post(ContentIngestController.INGEST_PATH)
                .header(IngestTokenFilter.HEADER, INGEST_SECRET)
                .contentType(MediaType.APPLICATION_JSON)
                .content(ingestRequestBody(CONTENT_VERSION))
        ).andExpect(status().isUnprocessableEntity)

        assertEquals(0, contentVersionRowCount())
    }

    @Test
    fun `a bundle with no YAML entries is rejected with 422 and nothing is persisted`() {
        FakeDownloaderConfig.nextArchive = zipOf(README_ENTRY_NAME to README_BODY)

        mockMvc.perform(
            post(ContentIngestController.INGEST_PATH)
                .header(IngestTokenFilter.HEADER, INGEST_SECRET)
                .contentType(MediaType.APPLICATION_JSON)
                .content(ingestRequestBody(CONTENT_VERSION))
        ).andExpect(status().isUnprocessableEntity)

        assertEquals(0, contentVersionRowCount())
    }

    private fun ingestRequestBody(version: String): String =
        """{"version":"$version","releaseRef":"$RELEASE_REF"}"""

    private fun contentVersionRowCount(): Int =
        jdbcTemplate.queryForObject(CONTENT_VERSION_COUNT_SQL, Int::class.java) ?: 0

    private fun subjectRowCountFor(slug: String): Int =
        jdbcTemplate.queryForObject(SUBJECT_COUNT_SQL, Int::class.java, ContentIds.subject(slug)) ?: 0

    private fun zipOf(vararg entries: Pair<String, String>): Path {
        val buffer = ByteArrayOutputStream()
        ZipOutputStream(buffer).use { zip ->
            entries.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        val file = Files.createTempFile(FIXTURE_FILE_PREFIX, FIXTURE_FILE_SUFFIX)
        Files.write(file, buffer.toByteArray())
        return file
    }

    @TestConfiguration(proxyBeanMethods = false)
    class FakeDownloaderConfig {

        @Bean
        @Primary
        fun fakeReleaseDownloader(): ReleaseDownloader = ReleaseDownloader { ReleaseArchive(nextArchive) }

        companion object {
            lateinit var nextArchive: Path
        }
    }

    companion object {

        private const val INGEST_SECRET = "test-ingest-secret"
        private const val WRONG_INGEST_SECRET = "not-the-right-secret"
        private const val CONTENT_VERSION = "content-v1"
        private const val SECOND_CONTENT_VERSION = "content-v2"
        private const val MALFORMED_VERSION = "not-a-version"
        private const val RELEASE_REF = "refs/tags/content-v1"
        private const val SUBJECT_ENTRY_NAME = "subject.yml"
        private const val ZIP_SLIP_ENTRY_NAME = "../escaped.yml"
        private const val README_ENTRY_NAME = "README.txt"
        private const val README_BODY = "This bundle intentionally has no YAML manifests."
        private const val FIXTURE_SUBJECT_SLUG = "matematica"
        private const val FIXTURE_FILE_PREFIX = "content-ingest-fixture"
        private const val FIXTURE_FILE_SUFFIX = ".zip"

        private const val CONTENT_VERSION_COUNT_SQL = "SELECT count(*) FROM content_version"
        private const val SUBJECT_COUNT_SQL = "SELECT count(*) FROM subjects WHERE id = ?"

        private val VALID_SUBJECT_YAML = """
            subject:
              slug: matematica
              name: "Matemática"
              description: "Matemática para o ENEM"

            topics:
              - slug: funcoes
                name: "Funções"
              - slug: funcao-quadratica
                name: "Função quadrática"
                parent: funcoes

            tracks:
              - slug: funcoes-basicas
                title: "Funções Básicas"
                description: "Introdução às funções"
                lessons:
                  - slug: intro-funcao-quadratica
                    title: "Introdução à Função Quadrática"
                    description: "Aprenda os conceitos básicos"
                    blocks:
                      - key: intro-quadratica
                        type: content
                        markdown: "# Função Quadrática\n\nUma função quadrática tem a forma f(x) = ax² + bx + c."
                      - key: mc-forma-geral
                        type: exercise
                        exercise:
                          type: multiple_choice
                          prompt: "Qual é a forma geral da função quadrática?"
                          difficulty: easy
                          topic: funcao-quadratica
                          source:
                            exam: ENEM
                            year: 2022
                            ref: "Q136"
                          explanation: "A forma geral é f(x) = ax² + bx + c onde a ≠ 0."
                          options:
                            - text: "f(x) = ax² + bx + c"
                              correct: true
                              feedback: "Correto! Essa é a forma geral."
                            - text: "f(x) = ax + b"
                              correct: false
                              feedback: "Essa é uma função linear, não quadrática."
                            - text: "f(x) = a/x"
                              correct: false
                              feedback: "Essa é uma função inversa."
                      - key: written-vertice
                        type: exercise
                        exercise:
                          type: written
                          prompt: "Qual é o valor de x que maximiza f(x) = -x² + 4x - 3?"
                          difficulty: medium
                          correctAnswer: "2"
                          explanation: "O vértice ocorre em x = -b/(2a) = -4/(2*(-1)) = 2."
        """.trimIndent()

        private val INVALID_SUBJECT_YAML = """
            subject:
              slug: matematica
              name: "Matemática"
              description: "Matemática para o ENEM"

            topics: []

            tracks:
              - slug: funcoes-basicas
                title: "Funções Básicas"
                description: "Introdução às funções"
                lessons:
                  - slug: intro-funcao-quadratica
                    title: "Introdução à Função Quadrática"
                    description: "Aprenda os conceitos básicos"
                    blocks:
                      - key: intro-quadratica
                        type: content
        """.trimIndent()
    }
}
