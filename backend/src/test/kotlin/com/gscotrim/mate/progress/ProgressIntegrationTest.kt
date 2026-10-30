package com.gscotrim.mate.progress

import com.gscotrim.mate.TestcontainersConfiguration
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.jdbc.Sql
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.util.UUID

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("test")
@Sql("/fixtures/progress.sql")
@Sql(statements = [
    "INSERT INTO lesson_blocks (id, lesson_id, block_key, order_index, type, content_markdown, exercise_id) VALUES ('d0d0d0d0-0000-0000-0000-000000000000', 'c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3', 'b0', 0, 'CONTENT', 'Block 0', NULL)",
    "INSERT INTO lesson_blocks (id, lesson_id, block_key, order_index, type, content_markdown, exercise_id) VALUES ('d0d0d0d0-0000-0000-0000-000000000001', 'c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3', 'b1', 1, 'CONTENT', 'Block 1', NULL)",
    "INSERT INTO lesson_blocks (id, lesson_id, block_key, order_index, type, content_markdown, exercise_id) VALUES ('d0d0d0d0-0000-0000-0000-000000000002', 'c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3', 'b2', 2, 'CONTENT', 'Block 2', NULL)"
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
class ProgressIntegrationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    private val userId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    private val lessonId = "c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3"
    private val trackId = "b2b2b2b2-b2b2-b2b2-b2b2-b2b2b2b2b2b2"
    private val secondBlockId = "d0d0d0d0-0000-0000-0000-000000000001"

    @Test
    fun `POST complete creates progress row`() {
        mockMvc.post("/api/v1/lessons/$lessonId/complete") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isNoContent() }
        }
    }

    @Test
    fun `POST complete is idempotent - second call still returns 204 and only one row exists`() {
        mockMvc.post("/api/v1/lessons/$lessonId/complete") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect { status { isNoContent() } }

        mockMvc.post("/api/v1/lessons/$lessonId/complete") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect { status { isNoContent() } }

        val count = jdbcTemplate.queryForObject(
            "SELECT count(*) FROM lesson_progress WHERE user_id = ? AND lesson_id = ?",
            Int::class.java,
            userId,
            UUID.fromString(lessonId)
        )
        assertEquals(1, count)
    }

    @Test
    fun `GET track progress returns completed and total after completion`() {
        mockMvc.post("/api/v1/lessons/$lessonId/complete") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect { status { isNoContent() } }

        mockMvc.get("/api/v1/tracks/$trackId/progress") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.completedLessons") { value(1) }
            jsonPath("$.totalLessons") { value(1) }
            jsonPath("$.lessons.length()") { value(1) }
            jsonPath("$.lessons[0].lessonId") { value(lessonId) }
            jsonPath("$.lessons[0].percent") { value(100) }
            jsonPath("$.lessons[0].completed") { value(true) }
        }
    }

    @Test
    fun `GET track progress lists the not-started lesson at 0 percent then 67 percent once positioned at block 2 of 3`() {
        mockMvc.get("/api/v1/tracks/$trackId/progress") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.lessons.length()") { value(1) }
            jsonPath("$.lessons[0].lessonId") { value(lessonId) }
            jsonPath("$.lessons[0].percent") { value(0) }
            jsonPath("$.lessons[0].completed") { value(false) }
        }

        mockMvc.put("/api/v1/lessons/$lessonId/position") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"blockId":"$secondBlockId"}"""
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect { status { isNoContent() } }

        mockMvc.get("/api/v1/tracks/$trackId/progress") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.lessons.length()") { value(1) }
            jsonPath("$.lessons[0].lessonId") { value(lessonId) }
            jsonPath("$.lessons[0].percent") { value(67) }
            jsonPath("$.lessons[0].completed") { value(false) }
        }
    }
}
