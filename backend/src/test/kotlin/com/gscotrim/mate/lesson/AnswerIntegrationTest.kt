package com.gscotrim.mate.lesson

import com.gscotrim.mate.TestcontainersConfiguration
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.jdbc.Sql
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import java.util.UUID

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("test")
class AnswerIntegrationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    private fun auth() = authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList()))

    @Test
    @Sql(statements = [
        "DELETE FROM exercise_options",
        "DELETE FROM lesson_blocks",
        "DELETE FROM exercises",
        "INSERT INTO exercises (id, type, prompt, difficulty, topic_id, source_exam, source_year, source_ref, explanation, correct_answer) VALUES ('eeeeeeee-eeee-eeee-eeee-eeeeeeeeee01', 'MULTIPLE_CHOICE', 'Which is correct?', 'EASY', NULL, NULL, NULL, NULL, 'EXPLANATION_TEXT', NULL)",
        "INSERT INTO exercise_options (id, exercise_id, order_index, text, is_correct, feedback) VALUES ('44444444-4444-4444-4444-444444444401', 'eeeeeeee-eeee-eeee-eeee-eeeeeeeeee01', 1, 'The right answer', TRUE, 'Correct feedback here')",
        "INSERT INTO exercise_options (id, exercise_id, order_index, text, is_correct, feedback) VALUES ('44444444-4444-4444-4444-444444444402', 'eeeeeeee-eeee-eeee-eeee-eeeeeeeeee01', 2, 'The wrong answer', FALSE, 'Wrong feedback here')"
    ])
    @Sql(statements = [
        "DELETE FROM exercise_options",
        "DELETE FROM exercises"
    ], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    fun `MC correct option returns correct=true with feedback and explanation, stored answer never exposed`() {
        val result = mockMvc.post("/api/v1/exercises/eeeeeeee-eeee-eeee-eeee-eeeeeeeeee01/answer") {
            with(auth())
            contentType = MediaType.APPLICATION_JSON
            content = """{"optionId": "44444444-4444-4444-4444-444444444401", "answer": null}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.correct") { value(true) }
            jsonPath("$.feedback") { value("Correct feedback here") }
            jsonPath("$.explanation") { value("EXPLANATION_TEXT") }
        }.andReturn()

        val body = result.response.contentAsString
        assertFalse(body.contains("isCorrect"), "Response must not contain isCorrect")
        assertFalse(body.contains("correctAnswer"), "Response must not contain correctAnswer")
    }

    @Test
    @Sql(statements = [
        "DELETE FROM exercise_options",
        "DELETE FROM lesson_blocks",
        "DELETE FROM exercises",
        "INSERT INTO exercises (id, type, prompt, difficulty, topic_id, source_exam, source_year, source_ref, explanation, correct_answer) VALUES ('eeeeeeee-eeee-eeee-eeee-eeeeeeeeee01', 'MULTIPLE_CHOICE', 'Which is correct?', 'EASY', NULL, NULL, NULL, NULL, 'EXPLANATION_TEXT', NULL)",
        "INSERT INTO exercise_options (id, exercise_id, order_index, text, is_correct, feedback) VALUES ('44444444-4444-4444-4444-444444444401', 'eeeeeeee-eeee-eeee-eeee-eeeeeeeeee01', 1, 'The right answer', TRUE, 'Correct feedback here')",
        "INSERT INTO exercise_options (id, exercise_id, order_index, text, is_correct, feedback) VALUES ('44444444-4444-4444-4444-444444444402', 'eeeeeeee-eeee-eeee-eeee-eeeeeeeeee01', 2, 'The wrong answer', FALSE, 'Wrong feedback here')"
    ])
    @Sql(statements = [
        "DELETE FROM exercise_options",
        "DELETE FROM exercises"
    ], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    fun `MC wrong option returns correct=false with feedback and explanation never appears`() {
        val result = mockMvc.post("/api/v1/exercises/eeeeeeee-eeee-eeee-eeee-eeeeeeeeee01/answer") {
            with(auth())
            contentType = MediaType.APPLICATION_JSON
            content = """{"optionId": "44444444-4444-4444-4444-444444444402", "answer": null}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.correct") { value(false) }
            jsonPath("$.feedback") { value("Wrong feedback here") }
            jsonPath("$.explanation") { doesNotExist() }
        }.andReturn()

        val body = result.response.contentAsString
        assertFalse(body.contains("EXPLANATION_TEXT"), "explanation must not appear for wrong answer")
        assertFalse(body.contains("isCorrect"), "Response must not contain isCorrect")
        assertFalse(body.contains("correctAnswer"), "Response must not contain correctAnswer")
    }

    @Test
    @Sql(statements = [
        "DELETE FROM exercise_options",
        "DELETE FROM lesson_blocks",
        "DELETE FROM exercises",
        "INSERT INTO exercises (id, type, prompt, difficulty, topic_id, source_exam, source_year, source_ref, explanation, correct_answer) VALUES ('eeeeeeee-eeee-eeee-eeee-eeeeeeeeee02', 'WRITTEN', 'Describe gravity.', 'MEDIUM', NULL, NULL, NULL, NULL, 'EXPLANATION_TEXT', 'gravity is a force')"
    ])
    @Sql(statements = [
        "DELETE FROM exercise_options",
        "DELETE FROM exercises"
    ], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    fun `WRITTEN correct answer returns correct=true with explanation, stored answer never exposed`() {
        val result = mockMvc.post("/api/v1/exercises/eeeeeeee-eeee-eeee-eeee-eeeeeeeeee02/answer") {
            with(auth())
            contentType = MediaType.APPLICATION_JSON
            content = """{"optionId": null, "answer": "GRAVITY IS A FORCE"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.correct") { value(true) }
            jsonPath("$.feedback") { doesNotExist() }
            jsonPath("$.explanation") { value("EXPLANATION_TEXT") }
        }.andReturn()

        val body = result.response.contentAsString
        assertFalse(body.contains("gravity is a force"), "stored correct_answer must never appear in response")
        assertFalse(body.contains("isCorrect"), "Response must not contain isCorrect")
        assertFalse(body.contains("correctAnswer"), "Response must not contain correctAnswer")
    }

    @Test
    @Sql(statements = [
        "DELETE FROM exercise_options",
        "DELETE FROM lesson_blocks",
        "DELETE FROM exercises",
        "INSERT INTO exercises (id, type, prompt, difficulty, topic_id, source_exam, source_year, source_ref, explanation, correct_answer) VALUES ('eeeeeeee-eeee-eeee-eeee-eeeeeeeeee02', 'WRITTEN', 'Describe gravity.', 'MEDIUM', NULL, NULL, NULL, NULL, 'EXPLANATION_TEXT', 'gravity is a force')"
    ])
    @Sql(statements = [
        "DELETE FROM exercise_options",
        "DELETE FROM exercises"
    ], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    fun `WRITTEN wrong answer returns correct=false and explanation never appears`() {
        val result = mockMvc.post("/api/v1/exercises/eeeeeeee-eeee-eeee-eeee-eeeeeeeeee02/answer") {
            with(auth())
            contentType = MediaType.APPLICATION_JSON
            content = """{"optionId": null, "answer": "this is definitely wrong"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.correct") { value(false) }
            jsonPath("$.feedback") { doesNotExist() }
            jsonPath("$.explanation") { doesNotExist() }
        }.andReturn()

        val body = result.response.contentAsString
        assertFalse(body.contains("gravity is a force"), "stored correct_answer must never appear in response")
        assertFalse(body.contains("EXPLANATION_TEXT"), "explanation must not appear for wrong answer")
        assertFalse(body.contains("isCorrect"), "Response must not contain isCorrect")
        assertFalse(body.contains("correctAnswer"), "Response must not contain correctAnswer")
    }
}
