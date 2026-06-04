package com.gscotrim.mate.lesson.controller

import com.gscotrim.mate.lesson.business.AnswerService
import com.gscotrim.mate.lesson.model.dto.AnswerRequest
import com.gscotrim.mate.lesson.model.dto.AnswerResultResponse
import com.gscotrim.mate.shared.config.SecurityConfig
import com.gscotrim.mate.shared.exceptions.ExerciseNotFoundException
import com.gscotrim.mate.shared.exceptions.InvalidAnswerException
import com.gscotrim.mate.shared.security.JwtService
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import java.util.UUID

@WebMvcTest(ExerciseController::class)
@Import(SecurityConfig::class)
class ExerciseControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var answerService: AnswerService

    @MockitoBean
    private lateinit var jwtService: JwtService

    private val exerciseId = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee")
    private val optionId = UUID.fromString("44444444-4444-4444-4444-444444444444")

    private val THE_CORRECT_ANSWER_VALUE = "THE_CORRECT_ANSWER_VALUE"
    private val THE_IS_CORRECT_KEY = "isCorrect"
    private val THE_CORRECT_ANSWER_KEY = "correctAnswer"

    private fun auth() = authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList()))

    @Test
    fun `POST answer returns 200 with result when authenticated`() {
        whenever(answerService.check(eq(exerciseId), any()))
            .thenReturn(AnswerResultResponse(correct = true, feedback = "Well done!", explanation = "Here is why."))

        mockMvc.post("/api/v1/exercises/$exerciseId/answer") {
            with(auth())
            contentType = MediaType.APPLICATION_JSON
            content = """{"optionId": "$optionId", "answer": null}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.correct") { value(true) }
            jsonPath("$.feedback") { value("Well done!") }
            jsonPath("$.explanation") { value("Here is why.") }
        }
    }

    @Test
    fun `POST answer returns 200 with null explanation on wrong answer`() {
        whenever(answerService.check(eq(exerciseId), any()))
            .thenReturn(AnswerResultResponse(correct = false, feedback = "Try again.", explanation = null))

        mockMvc.post("/api/v1/exercises/$exerciseId/answer") {
            with(auth())
            contentType = MediaType.APPLICATION_JSON
            content = """{"optionId": "$optionId", "answer": null}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.correct") { value(false) }
            jsonPath("$.feedback") { value("Try again.") }
            jsonPath("$.explanation") { doesNotExist() }
        }
    }

    @Test
    fun `POST answer returns 404 when exercise not found`() {
        whenever(answerService.check(eq(exerciseId), any()))
            .thenThrow(ExerciseNotFoundException(exerciseId))

        mockMvc.post("/api/v1/exercises/$exerciseId/answer") {
            with(auth())
            contentType = MediaType.APPLICATION_JSON
            content = """{"optionId": "$optionId", "answer": null}"""
        }.andExpect {
            status { isNotFound() }
            jsonPath("$.message") { value("Exercise not found: $exerciseId") }
        }
    }

    @Test
    fun `POST answer returns 400 when answer is invalid`() {
        whenever(answerService.check(eq(exerciseId), any()))
            .thenThrow(InvalidAnswerException("optionId required"))

        mockMvc.post("/api/v1/exercises/$exerciseId/answer") {
            with(auth())
            contentType = MediaType.APPLICATION_JSON
            content = """{"optionId": null, "answer": null}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value("optionId required") }
        }
    }

    @Test
    fun `POST answer returns 401 when not authenticated`() {
        mockMvc.post("/api/v1/exercises/$exerciseId/answer") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"optionId": "$optionId", "answer": null}"""
        }.andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `POST answer SECURITY - response contains only correct, feedback, explanation - no answer fields`() {
        whenever(answerService.check(eq(exerciseId), any()))
            .thenReturn(AnswerResultResponse(correct = true, feedback = "FEEDBACK_VALUE", explanation = "EXPLANATION_VALUE"))

        val result = mockMvc.post("/api/v1/exercises/$exerciseId/answer") {
            with(auth())
            contentType = MediaType.APPLICATION_JSON
            content = """{"optionId": "$optionId", "answer": null}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.correct") { exists() }
            jsonPath("$.feedback") { exists() }
            jsonPath("$.explanation") { exists() }
            jsonPath("$.$THE_IS_CORRECT_KEY") { doesNotExist() }
            jsonPath("$.$THE_CORRECT_ANSWER_KEY") { doesNotExist() }
        }.andReturn()

        val body = result.response.contentAsString
        assertFalse(body.contains(THE_IS_CORRECT_KEY), "Response must not contain '$THE_IS_CORRECT_KEY'")
        assertFalse(body.contains(THE_CORRECT_ANSWER_KEY), "Response must not contain '$THE_CORRECT_ANSWER_KEY'")
        assertFalse(body.contains(THE_CORRECT_ANSWER_VALUE), "Response must not contain the correct answer value")
    }
}
