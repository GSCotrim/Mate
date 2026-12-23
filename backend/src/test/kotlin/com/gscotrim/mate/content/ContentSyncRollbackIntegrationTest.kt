package com.gscotrim.mate.content

import com.fasterxml.jackson.core.JacksonException
import com.gscotrim.mate.TestcontainersConfiguration
import com.gscotrim.mate.content.business.ContentSyncService
import com.gscotrim.mate.content.model.ContentBlock
import com.gscotrim.mate.content.model.ContentLesson
import com.gscotrim.mate.content.model.ContentManifest
import com.gscotrim.mate.content.model.ContentSubject
import com.gscotrim.mate.content.model.ContentTrack
import com.gscotrim.mate.content.repository.ContentSyncRepository
import com.gscotrim.mate.lesson.infrastructure.InteractiveSpecJson
import com.gscotrim.mate.lesson.infrastructure.LessonBlockJpaRepository
import com.gscotrim.mate.lesson.model.BlockType
import com.gscotrim.mate.lesson.model.InteractiveSpecSamples
import com.gscotrim.mate.lesson.repository.LessonRepository
import com.gscotrim.mate.subject.infrastructure.SubjectJpaRepository
import com.gscotrim.mate.track.infrastructure.TrackJpaRepository
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.context.jdbc.Sql
import org.springframework.transaction.IllegalTransactionStateException
import java.nio.file.Path
import kotlin.io.path.deleteIfExists
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.writeText

@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("test")
@Sql(
    statements = [
        "DELETE FROM lesson_position",
        "DELETE FROM lesson_progress",
        "DELETE FROM exercise_options",
        "DELETE FROM lesson_blocks",
        "DELETE FROM exercises",
        "DELETE FROM lessons",
        "DELETE FROM tracks",
        "DELETE FROM subjects",
        "DELETE FROM users"
    ],
    executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD
)
class ContentSyncRollbackIntegrationTest {

    @Autowired
    private lateinit var contentSyncService: ContentSyncService

    @Autowired
    private lateinit var subjectJpaRepository: SubjectJpaRepository

    @Autowired
    private lateinit var trackJpaRepository: TrackJpaRepository

    @Autowired
    private lateinit var contentSyncRepository: ContentSyncRepository

    @Autowired
    private lateinit var lessonBlockJpaRepository: LessonBlockJpaRepository

    @Autowired
    private lateinit var lessonRepository: LessonRepository

    private val mapper = ContentMapper()

    @AfterEach
    fun clearContentDir() {
        contentDir.listDirectoryEntries().forEach { it.deleteIfExists() }
    }

    @Test
    fun `a later file validation failure rolls back every earlier file in the same transaction`() {
        writeValidFile()
        contentDir.resolve(INVALID_FILE_NAME).writeText(
            """
            subject:
              slug: $INVALID_SUBJECT_SLUG
              name: Rollback Invalid
            tracks:
              - slug: rollback-track-2
                title: Rollback Track 2
                lessons:
                  - slug: rollback-lesson-2
                    title: Rollback Lesson 2
                    blocks:
                      - type: content
                        markdown: "# Missing key"
            """.trimIndent()
        )

        assertThrows<ContentValidationException> { contentSyncService.syncAll() }

        assertValidSubjectAbsent()
    }

    @Test
    fun `a later file yaml parse failure rolls back every earlier file in the same transaction`() {
        writeValidFile()
        contentDir.resolve(INVALID_FILE_NAME).writeText(
            """
            subject:
              slug: $INVALID_SUBJECT_SLUG
              name: Rollback Invalid
            tracks:
              - slug: rollback-track-2
                title: Rollback Track 2
                  lessons: [
            """.trimIndent()
        )

        val exception = assertThrows<ContentValidationException> { contentSyncService.syncAll() }

        assertTrue(exception.cause is JacksonException)
        assertValidSubjectAbsent()
    }

    @Test
    fun `a later file with an invalid interactive spec rolls back every earlier file in the same transaction`() {
        writeValidFile()
        contentDir.resolve(INVALID_FILE_NAME).writeText(
            """
            subject:
              slug: $INVALID_SUBJECT_SLUG
              name: Rollback Invalid
            tracks:
              - slug: rollback-track-2
                title: Rollback Track 2
                lessons:
                  - slug: rollback-lesson-2
                    title: Rollback Lesson 2
                    blocks:
                      - key: i1
                        type: interactive
                        interactive:
                          kind: function_explorer
                          parameters:
                            family: linear
                            coefficients:
                              a: { value: 1, range: { min: 3, max: -3, step: 0.5 } }
                              b: { value: 0 }
                            viewport: { x: { min: -6, max: 6 }, y: { min: -6, max: 6 } }
            """.trimIndent()
        )

        val exception = assertThrows<ContentValidationException> { contentSyncService.syncAll() }

        assertTrue(exception.message!!.contains("parameters.coefficients.a.range: min must be less than max"))
        assertValidSubjectAbsent()
    }

    @Test
    fun `syncAll stores a valid interactive block written in YAML and the lesson read returns it`() {
        val spec = InteractiveSpecSamples.slopeExplorer()
        contentDir.resolve(VALID_FILE_NAME).writeText(
            """
            subject:
              slug: $VALID_SUBJECT_SLUG
              name: Rollback Valid
            tracks:
              - slug: $INTERACTIVE_TRACK_SLUG
                title: Interactive Track
                lessons:
                  - slug: $INTERACTIVE_LESSON_SLUG
                    title: Interactive Lesson
                    blocks:
                      - key: $INTERACTIVE_BLOCK_KEY
                        type: interactive
                        interactive:
                          kind: function_explorer
                          prompt: "${InteractiveSpecSamples.PROMPT}"
                          parameters:
                            family: linear
                            coefficients:
                              a: { value: 1, range: { min: -3, max: 3, step: 0.5 } }
                              b: { value: 0 }
                            viewport: { x: { min: -6, max: 6 }, y: { min: -6, max: 6 } }
            """.trimIndent()
        )
        val lessonId = ContentIds.lesson(VALID_SUBJECT_SLUG, INTERACTIVE_TRACK_SLUG, INTERACTIVE_LESSON_SLUG)

        contentSyncService.syncAll()

        val storedBlock = lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId).single()
        assertEquals(INTERACTIVE_BLOCK_KEY, storedBlock.blockKey)
        assertEquals(BlockType.INTERACTIVE.name, storedBlock.type)
        assertEquals(InteractiveSpecJson.encode(spec), storedBlock.interactiveSpec)
        val readBlock = lessonRepository.findFullLesson(lessonId)!!.blocks.single()
        assertEquals(storedBlock.id, readBlock.id)
        assertEquals(BlockType.INTERACTIVE, readBlock.type)
        assertEquals(spec, readBlock.interactive)
    }

    @Test
    fun `sync outside a transaction is rejected instead of autocommitting`() {
        val manifest = ContentManifest(
            subject = ContentSubject(slug = VALID_SUBJECT_SLUG, name = "Rollback Valid"),
            tracks = listOf(
                ContentTrack(
                    slug = "rollback-track",
                    title = "Rollback Track",
                    lessons = listOf(
                        ContentLesson(
                            slug = "rollback-lesson",
                            title = "Rollback Lesson",
                            blocks = listOf(ContentBlock(key = "intro", type = "content", markdown = "# Valid"))
                        )
                    )
                )
            )
        )

        assertThrows<IllegalTransactionStateException> { contentSyncRepository.sync(mapper.map(manifest)) }

        assertValidSubjectAbsent()
    }

    private fun writeValidFile() {
        contentDir.resolve(VALID_FILE_NAME).writeText(
            """
            subject:
              slug: $VALID_SUBJECT_SLUG
              name: Rollback Valid
            tracks:
              - slug: rollback-track
                title: Rollback Track
                lessons:
                  - slug: rollback-lesson
                    title: Rollback Lesson
                    blocks:
                      - key: intro
                        type: content
                        markdown: "# Valid"
            """.trimIndent()
        )
    }

    private fun assertValidSubjectAbsent() {
        val validSubjectId = ContentIds.subject(VALID_SUBJECT_SLUG)
        assertFalse(subjectJpaRepository.findById(validSubjectId).isPresent)
        assertTrue(trackJpaRepository.findAllBySubjectIdOrderByOrderIndexAsc(validSubjectId).isEmpty())
    }

    companion object {

        private const val VALID_SUBJECT_SLUG = "rollback-valid"
        private const val INVALID_SUBJECT_SLUG = "rollback-invalid"
        private const val VALID_FILE_NAME = "a-valid.yml"
        private const val INVALID_FILE_NAME = "z-invalid.yml"
        private const val INTERACTIVE_TRACK_SLUG = "interactive-track"
        private const val INTERACTIVE_LESSON_SLUG = "interactive-lesson"
        private const val INTERACTIVE_BLOCK_KEY = "i1"
        private const val CONTENT_DIR_PROPERTY = "app.content.dir"

        @JvmStatic
        @TempDir
        lateinit var contentDir: Path

        @JvmStatic
        @DynamicPropertySource
        fun contentProperties(registry: DynamicPropertyRegistry) {
            registry.add(CONTENT_DIR_PROPERTY) { contentDir.toString() }
        }
    }
}
