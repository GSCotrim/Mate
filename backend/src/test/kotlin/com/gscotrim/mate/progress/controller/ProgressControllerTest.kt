package com.gscotrim.mate.progress.controller

import com.gscotrim.mate.progress.business.ProgressService
import com.gscotrim.mate.progress.model.dto.LessonProgressEntry
import com.gscotrim.mate.progress.model.dto.StreakResponse
import com.gscotrim.mate.progress.model.dto.TrackProgressResponse
import com.gscotrim.mate.shared.config.SecurityConfig
import com.gscotrim.mate.shared.exceptions.LessonNotFoundException
import com.gscotrim.mate.shared.exceptions.TrackNotFoundException
import com.gscotrim.mate.shared.security.JwtService
import org.junit.jupiter.api.Test
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.time.LocalDate
import java.util.UUID

@WebMvcTest(ProgressController::class)
@Import(SecurityConfig::class)
class ProgressControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var progressService: ProgressService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @Test
    fun `POST complete returns 204 for authenticated user when lesson exists`() {
        val userId = UUID.randomUUID()
        val lessonId = UUID.randomUUID()

        mockMvc.post("/api/v1/lessons/$lessonId/complete") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isNoContent() }
        }
        verify(progressService).complete(userId, lessonId)
    }

    @Test
    fun `POST complete returns 404 when service throws LessonNotFoundException`() {
        val userId = UUID.randomUUID()
        val lessonId = UUID.randomUUID()
        whenever(progressService.complete(userId, lessonId)).thenThrow(LessonNotFoundException(lessonId))

        mockMvc.post("/api/v1/lessons/$lessonId/complete") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isNotFound() }
            jsonPath("$.message") { value("Lesson not found: $lessonId") }
        }
    }

    @Test
    fun `POST complete returns 401 when not authenticated`() {
        val lessonId = UUID.randomUUID()

        mockMvc.post("/api/v1/lessons/$lessonId/complete").andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `GET track progress returns 200 with progress DTO`() {
        val userId = UUID.randomUUID()
        val trackId = UUID.randomUUID()
        val lessonId = UUID.randomUUID()
        val lessonEntries = listOf(LessonProgressEntry(lessonId = lessonId, percent = 67, completed = false))
        whenever(progressService.getTrackProgress(userId, trackId)).thenReturn(TrackProgressResponse(3, 5, lessonEntries))

        mockMvc.get("/api/v1/tracks/$trackId/progress") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.completedLessons") { value(3) }
            jsonPath("$.totalLessons") { value(5) }
            jsonPath("$.lessons[0].lessonId") { value(lessonId.toString()) }
            jsonPath("$.lessons[0].percent") { value(67) }
            jsonPath("$.lessons[0].completed") { value(false) }
        }
    }

    @Test
    fun `GET track progress returns 404 when service throws TrackNotFoundException`() {
        val userId = UUID.randomUUID()
        val trackId = UUID.randomUUID()
        whenever(progressService.getTrackProgress(userId, trackId)).thenThrow(TrackNotFoundException(trackId))

        mockMvc.get("/api/v1/tracks/$trackId/progress") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isNotFound() }
            jsonPath("$.message") { value("Track not found: $trackId") }
        }
    }

    @Test
    fun `GET track progress returns 401 when not authenticated`() {
        val trackId = UUID.randomUUID()

        mockMvc.get("/api/v1/tracks/$trackId/progress").andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `GET streak returns 200 with streak DTO`() {
        val userId = UUID.randomUUID()
        whenever(progressService.getStreak(userId)).thenReturn(
            StreakResponse(5, 10, LocalDate.of(2026, 6, 4))
        )

        mockMvc.get("/api/v1/me/streak") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.currentStreak") { value(5) }
            jsonPath("$.longestStreak") { value(10) }
            jsonPath("$.lastActivityDate") { value("2026-06-04") }
        }
    }

    @Test
    fun `GET streak returns 401 when not authenticated`() {
        mockMvc.get("/api/v1/me/streak").andExpect {
            status { isUnauthorized() }
        }
    }
}
