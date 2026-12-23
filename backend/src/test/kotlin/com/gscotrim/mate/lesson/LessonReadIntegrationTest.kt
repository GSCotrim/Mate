package com.gscotrim.mate.lesson

import com.gscotrim.mate.TestcontainersConfiguration
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.jdbc.Sql
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import java.util.UUID

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("test")
class LessonReadIntegrationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    private val lessonId = "c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3"

    @Test
    @Sql("/fixtures/content.sql")
    @Sql(statements = [
        "DELETE FROM exercise_options",
        "DELETE FROM lesson_blocks",
        "DELETE FROM exercises",
        "DELETE FROM lessons",
        "DELETE FROM tracks",
        "DELETE FROM subjects"
    ], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    fun `GET lesson returns blocks in correct order with correct discriminators and no answer fields`() {
        val result = mockMvc.get("/api/v1/lessons/$lessonId") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.id") { value(lessonId) }
            jsonPath("$.title") { value("Introduction to Algebra") }
            jsonPath("$.blocks.length()") { value(3) }
            jsonPath("$.blocks[0].type") { value("CONTENT") }
            jsonPath("$.blocks[0].id") { value("f6f6f6f6-f6f6-f6f6-f6f6-f6f6f6f6f6f6") }
            jsonPath("$.blocks[0].contentMarkdown") { value("# Welcome to Algebra") }
            jsonPath("$.blocks[1].type") { value("EXERCISE") }
            jsonPath("$.blocks[1].exercise.type") { value("MULTIPLE_CHOICE") }
            jsonPath("$.blocks[1].exercise.options.length()") { value(2) }
            jsonPath("$.blocks[1].exercise.options[0].id") { value("39393939-3939-3939-3939-393939393939") }
            jsonPath("$.blocks[1].exercise.options[0].text") { value("8") }
            jsonPath("$.blocks[1].exercise.options[1].id") { value("40404040-4040-4040-4040-404040404040") }
            jsonPath("$.blocks[1].exercise.options[1].text") { value("6") }
            jsonPath("$.blocks[2].type") { value("EXERCISE") }
            jsonPath("$.blocks[2].exercise.type") { value("WRITTEN") }
            jsonPath("$.blocks[2].exercise.options") { doesNotExist() }
            jsonPath("$.blocks[1].exercise.isCorrect") { doesNotExist() }
            jsonPath("$.blocks[1].exercise.correctAnswer") { doesNotExist() }
            jsonPath("$.blocks[1].exercise.explanation") { doesNotExist() }
            jsonPath("$.blocks[1].exercise.options[0].isCorrect") { doesNotExist() }
            jsonPath("$.blocks[1].exercise.options[0].feedback") { doesNotExist() }
            jsonPath("$.blocks[2].exercise.correctAnswer") { doesNotExist() }
            jsonPath("$.blocks[2].exercise.explanation") { doesNotExist() }
        }.andReturn()

        val body = result.response.contentAsString
        assertFalse(body.contains("isCorrect"), "Response must not contain 'isCorrect'")
        assertFalse(body.contains("correctAnswer"), "Response must not contain 'correctAnswer'")
        assertFalse(body.contains("explanation"), "Response must not contain 'explanation'")
        assertFalse(body.contains("feedback"), "Response must not contain 'feedback'")
        assertFalse(body.contains("Correct! 3 + 5 equals 8."), "Response must not contain feedback text")
        assertFalse(body.contains("A variable is a symbol"), "Response must not contain correct answer text")
        assertFalse(body.contains("Simple arithmetic addition"), "Response must not contain explanation text")
    }

    @Test
    fun `GET lesson returns 404 when lesson does not exist`() {
        val unknownId = UUID.randomUUID()

        mockMvc.get("/api/v1/lessons/$unknownId") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isNotFound() }
            jsonPath("$.message") { value("Lesson not found: $unknownId") }
        }
    }

    @Test
    @Sql("/fixtures/content.sql")
    @Sql(statements = [INSERT_INTERACTIVE_BLOCK])
    @Sql(statements = [
        "DELETE FROM exercise_options",
        "DELETE FROM lesson_blocks",
        "DELETE FROM exercises",
        "DELETE FROM lessons",
        "DELETE FROM tracks",
        "DELETE FROM subjects"
    ], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    fun `GET lesson returns an interactive block decoded from a stored row`() {
        mockMvc.get("/api/v1/lessons/$lessonId") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.blocks.length()") { value(4) }
            jsonPath("$.blocks[3].type") { value("INTERACTIVE") }
            jsonPath("$.blocks[3].id") { value(INTERACTIVE_BLOCK_ID) }
            jsonPath("$.blocks[3].interactive.kind") { value("FUNCTION_EXPLORER") }
            jsonPath("$.blocks[3].interactive.prompt") { value(null) }
            jsonPath("$.blocks[3].interactive.parameters.family") { value("LINEAR") }
            jsonPath("$.blocks[3].interactive.parameters.coefficients.a.value") { value(1.0) }
            jsonPath("$.blocks[3].interactive.parameters.coefficients.a.range.step") { value(0.5) }
            jsonPath("$.blocks[3].interactive.parameters.coefficients.b.range") { value(null) }
            jsonPath("$.blocks[3].interactive.parameters.viewport.x.min") { value(-6.0) }
            jsonPath("$.blocks[3].interactive.parameters.viewport.y.max") { value(6.0) }
        }
    }

    private companion object {
        const val INTERACTIVE_BLOCK_ID = "51515151-5151-5151-5151-515151515151"
        const val INTERACTIVE_SPEC_JSON =
            """{"kind":"FUNCTION_EXPLORER","prompt":null,"parameters":{"family":"LINEAR",""" +
                """"coefficients":{"a":{"value":1.0,"range":{"min":-3.0,"max":3.0,"step":0.5}},""" +
                """"b":{"value":0.0,"range":null}},""" +
                """"viewport":{"x":{"min":-6.0,"max":6.0},"y":{"min":-6.0,"max":6.0}}}}"""
        const val INSERT_INTERACTIVE_BLOCK =
            "INSERT INTO lesson_blocks (id, lesson_id, block_key, order_index, type, interactive_spec) VALUES " +
                "('$INTERACTIVE_BLOCK_ID', 'c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3', 'b4', 4, 'INTERACTIVE', " +
                "'$INTERACTIVE_SPEC_JSON')"
    }
}
