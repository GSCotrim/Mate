package com.gscotrim.mate.progress

import com.gscotrim.mate.TestcontainersConfiguration
import com.gscotrim.mate.progress.repository.LessonPositionRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.jdbc.Sql
import org.springframework.test.context.jdbc.SqlMergeMode
import java.util.UUID

@Tag("integration")
@SpringBootTest
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("test")
@Sql("/fixtures/lesson-position.sql")
@Sql(statements = [
    "INSERT INTO lessons (id, track_id, title, description, order_index) VALUES ('31313131-3131-3131-3131-313131313131', 'b2b2b2b2-b2b2-b2b2-b2b2-b2b2b2b2b2b2', 'Second Lesson', NULL, 2)",
    "INSERT INTO lesson_blocks (id, lesson_id, block_key, order_index, type, content_markdown, exercise_id) VALUES ('d1d1d1d1-0000-0000-0000-000000000001', '31313131-3131-3131-3131-313131313131', 'b0', 0, 'CONTENT', 'Second lesson block', NULL)",
    "INSERT INTO lesson_position (user_id, lesson_id, block_id, updated_at) VALUES ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3', 'd0d0d0d0-0000-0000-0000-000000000002', NOW())",
    "INSERT INTO lesson_position (user_id, lesson_id, block_id, updated_at) VALUES ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', '31313131-3131-3131-3131-313131313131', 'd1d1d1d1-0000-0000-0000-000000000001', NOW())",
    "INSERT INTO lessons (id, track_id, title, description, order_index) VALUES ('32323232-3232-3232-3232-323232323232', 'b2b2b2b2-b2b2-b2b2-b2b2-b2b2b2b2b2b2', 'Third Lesson', NULL, 3)",
    "INSERT INTO lesson_blocks (id, lesson_id, block_key, order_index, type, content_markdown, exercise_id) VALUES ('d2d2d2d2-0000-0000-0000-000000000001', '32323232-3232-3232-3232-323232323232', 'b0', 0, 'CONTENT', 'Third lesson block', NULL)",
    "INSERT INTO users (id, name, email, password_hash, created_at) VALUES ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Other User', 'other@example.com', NULL, NOW())",
    "INSERT INTO lesson_position (user_id, lesson_id, block_id, updated_at) VALUES ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', '32323232-3232-3232-3232-323232323232', 'd2d2d2d2-0000-0000-0000-000000000001', NOW())"
])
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
class LessonPositionRepositoryIntegrationTest {

    @Autowired
    private lateinit var lessonPositionRepository: LessonPositionRepository

    private val userId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    private val firstLessonId = UUID.fromString("c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3")
    private val secondLessonId = UUID.fromString("31313131-3131-3131-3131-313131313131")
    private val thirdLessonId = UUID.fromString("32323232-3232-3232-3232-323232323232")
    private val firstLessonPositionBlockId = UUID.fromString("d0d0d0d0-0000-0000-0000-000000000002")
    private val secondLessonPositionBlockId = UUID.fromString("d1d1d1d1-0000-0000-0000-000000000001")

    @Test
    fun `findAllInLessons returns positions only for requested lessons`() {
        val result = lessonPositionRepository.findAllInLessons(userId, listOf(firstLessonId))

        assertEquals(1, result.size)
        assertEquals(firstLessonPositionBlockId, result[firstLessonId]?.blockId)
    }

    @Test
    fun `findAllInLessons returns positions for all requested lessons keyed by lesson id`() {
        val result = lessonPositionRepository.findAllInLessons(userId, listOf(firstLessonId, secondLessonId))

        assertEquals(2, result.size)
        assertEquals(firstLessonPositionBlockId, result[firstLessonId]?.blockId)
        assertEquals(secondLessonPositionBlockId, result[secondLessonId]?.blockId)
    }

    @Test
    fun `findAllInLessons excludes positions belonging to other users`() {
        val result = lessonPositionRepository.findAllInLessons(
            userId,
            listOf(firstLessonId, secondLessonId, thirdLessonId)
        )

        assertEquals(2, result.size)
        assertNull(result[thirdLessonId])
    }

    @Test
    fun `findAllInLessons returns empty map for empty input`() {
        val result = lessonPositionRepository.findAllInLessons(userId, emptyList())

        assertTrue(result.isEmpty())
    }

    @Test
    @SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
    @Sql(statements = [
        "INSERT INTO users (id, name, email, password_hash, created_at) VALUES ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'Order User', 'order@example.com', NULL, NOW())",
        "INSERT INTO lesson_position (user_id, lesson_id, block_id, updated_at) VALUES ('cccccccc-cccc-cccc-cccc-cccccccccccc', '31313131-3131-3131-3131-313131313131', 'd1d1d1d1-0000-0000-0000-000000000001', '2026-01-01 00:00:00+00'::timestamptz)",
        "INSERT INTO lesson_position (user_id, lesson_id, block_id, updated_at) VALUES ('cccccccc-cccc-cccc-cccc-cccccccccccc', '32323232-3232-3232-3232-323232323232', 'd2d2d2d2-0000-0000-0000-000000000001', '2026-06-01 00:00:00+00'::timestamptz)"
    ])
    fun `findMostRecentLessonId returns the lesson with the newest updated_at`() {
        val orderUserId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc")

        val result = lessonPositionRepository.findMostRecentLessonId(orderUserId)

        assertEquals(thirdLessonId, result)
    }

    @Test
    fun `findMostRecentLessonId returns null when the user has no position`() {
        val result = lessonPositionRepository.findMostRecentLessonId(UUID.randomUUID())

        assertNull(result)
    }
}
