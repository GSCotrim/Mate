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
@Sql("/fixtures/lesson-position.sql")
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
class LessonPositionIntegrationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    private val userId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    private val lessonId = "c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3"
    private val block1 = "d0d0d0d0-0000-0000-0000-000000000001"
    private val block2 = "d0d0d0d0-0000-0000-0000-000000000002"
    private val block3 = "d0d0d0d0-0000-0000-0000-000000000003"

    private fun put(blockId: String) =
        mockMvc.put("/api/v1/lessons/$lessonId/position") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"blockId":"$blockId"}"""
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }

    @Test
    fun `PUT then GET round trips the resume position and percent`() {
        put(block1).andExpect { status { isNoContent() } }

        mockMvc.get("/api/v1/lessons/$lessonId/position") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.resumeBlockId") { value(block1) }
            jsonPath("$.blocksReached") { value(2) }
            jsonPath("$.totalBlocks") { value(4) }
            jsonPath("$.percent") { value(50) }
        }
    }

    @Test
    fun `upsert is monotonic and keeps a single row per user and lesson`() {
        put(block2).andExpect { status { isNoContent() } }
        put(block1).andExpect { status { isNoContent() } }

        val count = jdbcTemplate.queryForObject(
            "SELECT count(*) FROM lesson_position WHERE user_id = ? AND lesson_id = ?",
            Int::class.java,
            userId,
            UUID.fromString(lessonId)
        )
        assertEquals(1, count)

        mockMvc.get("/api/v1/lessons/$lessonId/position") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.resumeBlockId") { value(block2) }
        }
    }

    @Test
    fun `GET with no position returns not-started payload`() {
        mockMvc.get("/api/v1/lessons/$lessonId/position") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.resumeBlockId") { value(null) }
            jsonPath("$.blocksReached") { value(0) }
            jsonPath("$.percent") { value(0) }
        }
    }

    @Test
    fun `PUT with a foreign block returns 400`() {
        put(UUID.randomUUID().toString()).andExpect { status { isBadRequest() } }
    }

    @Test
    fun `PUT with unknown lesson returns 404`() {
        mockMvc.put("/api/v1/lessons/${UUID.randomUUID()}/position") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"blockId":"$block1"}"""
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect { status { isNotFound() } }
    }

    @Test
    fun `GET at last block when not completed caps at 99 percent`() {
        put(block3).andExpect { status { isNoContent() } }

        mockMvc.get("/api/v1/lessons/$lessonId/position") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.blocksReached") { value(4) }
            jsonPath("$.percent") { value(99) }
        }
    }

    @Test
    fun `GET reports 100 percent after the lesson is completed`() {
        put(block3).andExpect { status { isNoContent() } }
        mockMvc.post("/api/v1/lessons/$lessonId/complete") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect { status { isNoContent() } }

        mockMvc.get("/api/v1/lessons/$lessonId/position") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.percent") { value(100) }
        }
    }
}
