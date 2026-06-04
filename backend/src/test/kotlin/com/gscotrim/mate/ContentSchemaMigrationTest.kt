package com.gscotrim.mate

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles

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
        assertEquals(true, tableExists("lesson_progress"), "lesson_progress should exist after V6")
        assertEquals(true, columnExists("lesson_progress", "user_id"), "lesson_progress.user_id must exist")
        assertEquals(true, columnExists("lesson_progress", "lesson_id"), "lesson_progress.lesson_id must exist")
        assertEquals(true, columnExists("lesson_progress", "completed_at"), "lesson_progress.completed_at must exist")
        assertEquals(false, columnExists("exercises", "lesson_id"), "exercises recreated without lesson_id")
        assertEquals(false, columnExists("lessons", "content_markdown"), "content moved to lesson_blocks")
        assertEquals(true, columnExists("lessons", "track_id"))
        assertEquals(true, columnExists("tracks", "subject_id"))
    }
}
