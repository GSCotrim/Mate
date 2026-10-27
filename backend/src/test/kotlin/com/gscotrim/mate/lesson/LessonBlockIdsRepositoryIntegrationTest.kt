package com.gscotrim.mate.lesson

import com.gscotrim.mate.TestcontainersConfiguration
import com.gscotrim.mate.lesson.repository.LessonRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.jdbc.Sql
import java.util.UUID

@Tag("integration")
@SpringBootTest
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("test")
@Sql("/fixtures/content.sql")
@Sql(statements = [
    "INSERT INTO lessons (id, track_id, title, description, order_index) VALUES ('31313131-3131-3131-3131-313131313131', 'b2b2b2b2-b2b2-b2b2-b2b2-b2b2b2b2b2b2', 'Second Lesson', NULL, 2)",
    "INSERT INTO lesson_blocks (id, lesson_id, block_key, order_index, type, content_markdown, exercise_id) VALUES ('42424242-4242-4242-4242-424242424242', '31313131-3131-3131-3131-313131313131', 'k2', 2, 'CONTENT', 'Later block', NULL)",
    "INSERT INTO lesson_blocks (id, lesson_id, block_key, order_index, type, content_markdown, exercise_id) VALUES ('51515151-5151-5151-5151-515151515151', '31313131-3131-3131-3131-313131313131', 'k1', 1, 'CONTENT', 'Earlier block', NULL)"
])
@Sql(
    statements = [
        "DELETE FROM exercise_options",
        "DELETE FROM lesson_blocks",
        "DELETE FROM exercises",
        "DELETE FROM lessons",
        "DELETE FROM tracks",
        "DELETE FROM subjects"
    ],
    executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD
)
class LessonBlockIdsRepositoryIntegrationTest {

    @Autowired
    private lateinit var lessonRepository: LessonRepository

    private val trackId = UUID.fromString("b2b2b2b2-b2b2-b2b2-b2b2-b2b2b2b2b2b2")
    private val firstLessonId = UUID.fromString("c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3")
    private val secondLessonId = UUID.fromString("31313131-3131-3131-3131-313131313131")
    private val firstLessonBlockOne = UUID.fromString("f6f6f6f6-f6f6-f6f6-f6f6-f6f6f6f6f6f6")
    private val firstLessonBlockTwo = UUID.fromString("17171717-1717-1717-1717-171717171717")
    private val firstLessonBlockThree = UUID.fromString("28282828-2828-2828-2828-282828282828")
    private val secondLessonEarlierBlock = UUID.fromString("51515151-5151-5151-5151-515151515151")
    private val secondLessonLaterBlock = UUID.fromString("42424242-4242-4242-4242-424242424242")

    @Test
    fun `findOrderedBlockIdsByTrack returns block ids per lesson ordered by order index`() {
        val result = lessonRepository.findOrderedBlockIdsByTrack(trackId)

        assertEquals(2, result.size)
        assertEquals(
            listOf(firstLessonBlockOne, firstLessonBlockTwo, firstLessonBlockThree),
            result[firstLessonId]
        )
        assertEquals(
            listOf(secondLessonEarlierBlock, secondLessonLaterBlock),
            result[secondLessonId]
        )
    }

    @Test
    fun `findOrderedBlockIdsByTrack returns empty map for unknown track`() {
        val result = lessonRepository.findOrderedBlockIdsByTrack(UUID.randomUUID())

        assertTrue(result.isEmpty())
    }
}
