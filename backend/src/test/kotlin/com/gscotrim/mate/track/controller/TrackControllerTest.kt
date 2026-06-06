package com.gscotrim.mate.track.controller

import com.gscotrim.mate.lesson.model.Lesson
import com.gscotrim.mate.shared.config.SecurityConfig
import com.gscotrim.mate.shared.exceptions.SubjectNotFoundException
import com.gscotrim.mate.shared.exceptions.TrackNotFoundException
import com.gscotrim.mate.shared.security.JwtService
import com.gscotrim.mate.track.business.TrackService
import com.gscotrim.mate.track.model.Track
import org.junit.jupiter.api.Test
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import java.util.UUID

@WebMvcTest(TrackController::class)
@Import(SecurityConfig::class)
class TrackControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var trackService: TrackService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @Test
    fun `GET tracks by subject returns 200 with ordered list when authenticated`() {
        val subjectId = UUID.randomUUID()
        val id1 = UUID.randomUUID()
        val id2 = UUID.randomUUID()
        whenever(trackService.listTracks(subjectId)).thenReturn(
            listOf(
                Track(id = id1, subjectId = subjectId, title = "Intro", description = "Basics", orderIndex = 1),
                Track(id = id2, subjectId = subjectId, title = "Advanced", description = null, orderIndex = 2),
            )
        )

        mockMvc.get("/api/v1/subjects/$subjectId/tracks") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(2) }
            jsonPath("$[0].id") { value(id1.toString()) }
            jsonPath("$[0].title") { value("Intro") }
            jsonPath("$[0].description") { value("Basics") }
            jsonPath("$[1].id") { value(id2.toString()) }
            jsonPath("$[1].title") { value("Advanced") }
            jsonPath("$[1].description") { value(null as String?) }
        }
    }

    @Test
    fun `GET tracks by subject returns 200 with empty array when subject has no tracks`() {
        val subjectId = UUID.randomUUID()
        whenever(trackService.listTracks(subjectId)).thenReturn(emptyList())

        mockMvc.get("/api/v1/subjects/$subjectId/tracks") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(0) }
        }
    }

    @Test
    fun `GET tracks by subject returns 404 with ErrorResponse when subject not found`() {
        val subjectId = UUID.randomUUID()
        whenever(trackService.listTracks(subjectId)).thenThrow(SubjectNotFoundException(subjectId))

        mockMvc.get("/api/v1/subjects/$subjectId/tracks") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isNotFound() }
            jsonPath("$.message") { value("Subject not found: $subjectId") }
        }
    }

    @Test
    fun `GET tracks by subject returns 401 when not authenticated`() {
        val subjectId = UUID.randomUUID()

        mockMvc.get("/api/v1/subjects/$subjectId/tracks").andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `GET track by id returns 200 with track and ordered lesson summaries when authenticated`() {
        val subjectId = UUID.randomUUID()
        val trackId = UUID.randomUUID()
        val lessonId1 = UUID.randomUUID()
        val lessonId2 = UUID.randomUUID()
        val track = Track(id = trackId, subjectId = subjectId, title = "Algebra", description = "Equations", orderIndex = 1)
        val lessons = listOf(
            Lesson(id = lessonId1, trackId = trackId, title = "Intro", description = "Basics", orderIndex = 1, exerciseCount = 5, estimatedMinutes = 8),
            Lesson(id = lessonId2, trackId = trackId, title = "Advanced", description = null, orderIndex = 2, exerciseCount = 0, estimatedMinutes = 4),
        )
        whenever(trackService.getTrack(trackId)).thenReturn(Pair(track, lessons))

        mockMvc.get("/api/v1/tracks/$trackId") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.id") { value(trackId.toString()) }
            jsonPath("$.title") { value("Algebra") }
            jsonPath("$.description") { value("Equations") }
            jsonPath("$.lessons.length()") { value(2) }
            jsonPath("$.lessons[0].id") { value(lessonId1.toString()) }
            jsonPath("$.lessons[0].title") { value("Intro") }
            jsonPath("$.lessons[0].description") { value("Basics") }
            jsonPath("$.lessons[0].exerciseCount") { value(5) }
            jsonPath("$.lessons[0].estimatedMinutes") { value(8) }
            jsonPath("$.lessons[1].id") { value(lessonId2.toString()) }
            jsonPath("$.lessons[1].title") { value("Advanced") }
            jsonPath("$.lessons[1].description") { value(null) }
            jsonPath("$.lessons[1].exerciseCount") { value(0) }
            jsonPath("$.lessons[1].estimatedMinutes") { value(4) }
        }
    }

    @Test
    fun `GET track by id returns 404 with ErrorResponse when track not found`() {
        val trackId = UUID.randomUUID()
        whenever(trackService.getTrack(trackId)).thenThrow(TrackNotFoundException(trackId))

        mockMvc.get("/api/v1/tracks/$trackId") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isNotFound() }
            jsonPath("$.message") { value("Track not found: $trackId") }
        }
    }

    @Test
    fun `GET track by id returns 401 when not authenticated`() {
        val trackId = UUID.randomUUID()

        mockMvc.get("/api/v1/tracks/$trackId").andExpect {
            status { isUnauthorized() }
        }
    }
}
