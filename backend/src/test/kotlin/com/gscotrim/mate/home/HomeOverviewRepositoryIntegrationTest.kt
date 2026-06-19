package com.gscotrim.mate.home

import com.gscotrim.mate.TestcontainersConfiguration
import com.gscotrim.mate.lesson.repository.LessonRepository
import com.gscotrim.mate.progress.repository.ProgressRepository
import com.gscotrim.mate.track.repository.TrackRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.jdbc.Sql
import java.util.UUID

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("test")
class HomeOverviewRepositoryIntegrationTest {

    @Autowired
    private lateinit var trackRepository: TrackRepository

    @Autowired
    private lateinit var lessonRepository: LessonRepository

    @Autowired
    private lateinit var progressRepository: ProgressRepository

    private val subjectId1 = UUID.fromString("10000000-0000-0000-0000-000000000001")
    private val subjectId2 = UUID.fromString("10000000-0000-0000-0000-000000000002")
    private val trackId1 = UUID.fromString("20000000-0000-0000-0000-000000000001")
    private val trackId2 = UUID.fromString("20000000-0000-0000-0000-000000000002")
    private val lessonId1 = UUID.fromString("30000000-0000-0000-0000-000000000001")
    private val lessonId2 = UUID.fromString("30000000-0000-0000-0000-000000000002")
    private val lessonId3 = UUID.fromString("30000000-0000-0000-0000-000000000003")
    private val userId = UUID.fromString("40000000-0000-0000-0000-000000000001")

    @Test
    @Sql(statements = [
        "INSERT INTO subjects (id, name, description, order_index) VALUES ('10000000-0000-0000-0000-000000000001', 'Maths', NULL, 1)",
        "INSERT INTO subjects (id, name, description, order_index) VALUES ('10000000-0000-0000-0000-000000000002', 'Physics', NULL, 2)",
        "INSERT INTO tracks (id, subject_id, title, description, order_index) VALUES ('20000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000001', 'Algebra', NULL, 1)",
        "INSERT INTO tracks (id, subject_id, title, description, order_index) VALUES ('20000000-0000-0000-0000-000000000002', '10000000-0000-0000-0000-000000000002', 'Mechanics', NULL, 1)"
    ])
    @Sql(statements = [
        "DELETE FROM tracks",
        "DELETE FROM subjects"
    ], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    fun `findAllOrdered returns all tracks ordered by subjectId then orderIndex`() {
        val tracks = trackRepository.findAllOrdered()

        assertEquals(2, tracks.size)
        val trackSubjectIds = tracks.map { it.subjectId }
        assertTrue(trackSubjectIds.contains(subjectId1))
        assertTrue(trackSubjectIds.contains(subjectId2))
    }

    @Test
    @Sql(statements = [
        "INSERT INTO subjects (id, name, description, order_index) VALUES ('10000000-0000-0000-0000-000000000001', 'Maths', NULL, 1)",
        "INSERT INTO tracks (id, subject_id, title, description, order_index) VALUES ('20000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000001', 'Algebra', NULL, 1)",
        "INSERT INTO lessons (id, track_id, title, description, order_index, tags, summary) VALUES ('30000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', 'Lesson 1', NULL, 1, '[]', '[]')",
        "INSERT INTO lessons (id, track_id, title, description, order_index, tags, summary) VALUES ('30000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000001', 'Lesson 2', NULL, 2, '[]', '[]')",
        "INSERT INTO lessons (id, track_id, title, description, order_index, tags, summary) VALUES ('30000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000001', 'Lesson 3', NULL, 3, '[]', '[]')"
    ])
    @Sql(statements = [
        "DELETE FROM lessons",
        "DELETE FROM tracks",
        "DELETE FROM subjects"
    ], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    fun `totalLessonsByTrackIds returns correct counts for given track ids`() {
        val result = lessonRepository.totalLessonsByTrackIds(listOf(trackId1))

        assertEquals(1, result.size)
        assertEquals(3, result[trackId1])
    }

    @Test
    fun `totalLessonsByTrackIds returns empty map for empty input`() {
        val result = lessonRepository.totalLessonsByTrackIds(emptyList())

        assertTrue(result.isEmpty())
    }

    @Test
    @Sql(statements = [
        "INSERT INTO users (id, email, name) VALUES ('40000000-0000-0000-0000-000000000001', 'test@example.com', 'Test User')",
        "INSERT INTO subjects (id, name, description, order_index) VALUES ('10000000-0000-0000-0000-000000000001', 'Maths', NULL, 1)",
        "INSERT INTO tracks (id, subject_id, title, description, order_index) VALUES ('20000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000001', 'Algebra', NULL, 1)",
        "INSERT INTO lessons (id, track_id, title, description, order_index, tags, summary) VALUES ('30000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', 'Lesson 1', NULL, 1, '[]', '[]')",
        "INSERT INTO lessons (id, track_id, title, description, order_index, tags, summary) VALUES ('30000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000001', 'Lesson 2', NULL, 2, '[]', '[]')",
        "INSERT INTO lesson_progress (id, user_id, lesson_id, completed_at) VALUES ('50000000-0000-0000-0000-000000000001', '40000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', NOW())"
    ])
    @Sql(statements = [
        "DELETE FROM lesson_progress",
        "DELETE FROM lessons",
        "DELETE FROM tracks",
        "DELETE FROM subjects",
        "DELETE FROM users"
    ], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    fun `completedLessonsByTrackIds returns correct completed count for user`() {
        val result = progressRepository.completedLessonsByTrackIds(userId, listOf(trackId1))

        assertEquals(1, result.size)
        assertEquals(1, result[trackId1])
    }

    @Test
    fun `completedLessonsByTrackIds returns empty map for empty input`() {
        val result = progressRepository.completedLessonsByTrackIds(userId, emptyList())

        assertTrue(result.isEmpty())
    }
}
