package com.gscotrim.mate.progress

import com.gscotrim.mate.TestcontainersConfiguration
import com.gscotrim.mate.progress.repository.ProgressRepository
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
@Sql("/fixtures/progress.sql")
@Sql(statements = [
    "INSERT INTO lessons (id, track_id, title, description, order_index) VALUES ('31313131-3131-3131-3131-313131313131', 'b2b2b2b2-b2b2-b2b2-b2b2-b2b2b2b2b2b2', 'Incomplete Lesson', NULL, 2)",
    "INSERT INTO tracks (id, subject_id, title, description, order_index) VALUES ('20202020-2020-2020-2020-202020202020', 'a1a1a1a1-a1a1-a1a1-a1a1-a1a1a1a1a1a1', 'Geometry', NULL, 2)",
    "INSERT INTO lessons (id, track_id, title, description, order_index) VALUES ('34343434-3434-3434-3434-343434343434', '20202020-2020-2020-2020-202020202020', 'Other Track Lesson', NULL, 1)",
    "INSERT INTO lesson_progress (id, user_id, lesson_id, completed_at) VALUES ('50505050-0000-0000-0000-000000000001', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3', NOW())",
    "INSERT INTO lesson_progress (id, user_id, lesson_id, completed_at) VALUES ('50505050-0000-0000-0000-000000000002', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', '34343434-3434-3434-3434-343434343434', NOW())"
])
@Sql(
    statements = [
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
class ProgressRepositoryIntegrationTest {

    @Autowired
    private lateinit var progressRepository: ProgressRepository

    private val userId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    private val trackId = UUID.fromString("b2b2b2b2-b2b2-b2b2-b2b2-b2b2b2b2b2b2")
    private val completedLessonId = UUID.fromString("c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3")

    @Test
    fun `completedLessonIds returns exactly the completed lessons for the track`() {
        val result = progressRepository.completedLessonIds(userId, trackId)

        assertEquals(setOf(completedLessonId), result)
    }

    @Test
    fun `completedLessonIds returns empty set when nothing is completed in the track`() {
        val result = progressRepository.completedLessonIds(UUID.randomUUID(), trackId)

        assertTrue(result.isEmpty())
    }
}
