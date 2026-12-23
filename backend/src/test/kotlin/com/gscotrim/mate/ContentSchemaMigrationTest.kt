package com.gscotrim.mate

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.jdbc.Sql
import java.util.UUID

@Tag("integration")
@SpringBootTest
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("test")
class ContentSchemaMigrationTest {
    @Autowired private lateinit var jdbc: JdbcTemplate

    private fun tableExists(name: String): Boolean =
        jdbc.queryForObject(
            "SELECT count(*) FROM information_schema.tables WHERE table_schema='public' AND table_name=?",
            Int::class.java, name,
        )!! > 0

    private fun columnExists(table: String, col: String): Boolean =
        jdbc.queryForObject(
            "SELECT count(*) FROM information_schema.columns WHERE table_name=? AND column_name=?",
            Int::class.java, table, col,
        )!! > 0

    @Test fun `new content tables exist`() {
        listOf("subjects", "topics", "tracks", "lessons", "lesson_blocks", "exercises", "exercise_options")
            .forEach { assertEquals(true, tableExists(it), "missing table $it") }
    }

    @Test fun `legacy content schema is replaced`() {
        assertEquals(true, tableExists("lesson_progress"), "lesson_progress should exist")
        assertEquals(true, columnExists("lesson_progress", "user_id"), "lesson_progress.user_id must exist")
        assertEquals(true, columnExists("lesson_progress", "lesson_id"), "lesson_progress.lesson_id must exist")
        assertEquals(true, columnExists("lesson_progress", "completed_at"), "lesson_progress.completed_at must exist")
        assertEquals(false, columnExists("exercises", "lesson_id"), "exercises recreated without lesson_id")
        assertEquals(false, columnExists("lessons", "content_markdown"), "content moved to lesson_blocks")
        assertEquals(true, columnExists("lessons", "track_id"))
        assertEquals(true, columnExists("tracks", "subject_id"))
    }

    @Test fun `lesson_blocks has the interactive_spec column`() {
        assertEquals(true, columnExists("lesson_blocks", "interactive_spec"))
    }

    @Test
    @Sql(statements = [INSERT_SUBJECT, INSERT_TRACK, INSERT_LESSON])
    @Sql(
        statements = ["DELETE FROM lesson_blocks", "DELETE FROM lessons", "DELETE FROM tracks", "DELETE FROM subjects"],
        executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD
    )
    fun `the block type shape accepts an interactive block with a spec and rejects the invalid shapes`() {
        insertBlock(type = "INTERACTIVE", contentMarkdown = null, interactiveSpec = "{}")

        assertThrows<DataIntegrityViolationException> {
            insertBlock(type = "INTERACTIVE", contentMarkdown = null, interactiveSpec = null)
        }
        assertThrows<DataIntegrityViolationException> {
            insertBlock(type = "CONTENT", contentMarkdown = "# Text", interactiveSpec = "{}")
        }
        assertThrows<DataIntegrityViolationException> {
            insertBlock(type = "INTERACTIVE", contentMarkdown = "# Text", interactiveSpec = "{}")
        }
    }

    private fun insertBlock(type: String, contentMarkdown: String?, interactiveSpec: String?) {
        jdbc.update(
            "INSERT INTO lesson_blocks (id, lesson_id, block_key, order_index, type, content_markdown, interactive_spec) " +
                "VALUES (?, ?::uuid, ?, 0, ?, ?, ?)",
            UUID.randomUUID(), SHAPE_LESSON_ID, UUID.randomUUID().toString(), type, contentMarkdown, interactiveSpec,
        )
    }

    private companion object {
        const val SHAPE_SUBJECT_ID = "5a5a5a5a-0000-0000-0000-000000000001"
        const val SHAPE_TRACK_ID = "5a5a5a5a-0000-0000-0000-000000000002"
        const val SHAPE_LESSON_ID = "5a5a5a5a-0000-0000-0000-000000000003"
        const val INSERT_SUBJECT =
            "INSERT INTO subjects (id, name, description, order_index) VALUES ('$SHAPE_SUBJECT_ID', 'Shape', NULL, 0)"
        const val INSERT_TRACK =
            "INSERT INTO tracks (id, subject_id, title, description, order_index) " +
                "VALUES ('$SHAPE_TRACK_ID', '$SHAPE_SUBJECT_ID', 'Shape', NULL, 0)"
        const val INSERT_LESSON =
            "INSERT INTO lessons (id, track_id, title, description, order_index) " +
                "VALUES ('$SHAPE_LESSON_ID', '$SHAPE_TRACK_ID', 'Shape', NULL, 0)"
    }
}
