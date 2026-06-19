package com.gscotrim.mate.home.controller

import com.gscotrim.mate.home.business.HomeOverviewService
import com.gscotrim.mate.home.model.dto.HomeOverviewResponse
import com.gscotrim.mate.home.model.dto.ResumeTargetResponse
import com.gscotrim.mate.home.model.dto.SubjectOverviewResponse
import com.gscotrim.mate.shared.config.SecurityConfig
import com.gscotrim.mate.shared.security.JwtService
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

@WebMvcTest(HomeOverviewController::class)
@Import(SecurityConfig::class)
class HomeOverviewControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var homeOverviewService: HomeOverviewService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @Test
    fun `GET home overview returns 200 with correct body shape`() {
        val userId = UUID.randomUUID()
        val subjectId = UUID.randomUUID()
        val lessonId = UUID.randomUUID()

        val response = HomeOverviewResponse(
            subjects = listOf(
                SubjectOverviewResponse(
                    id = subjectId,
                    name = "Mathematics",
                    description = "The science of numbers",
                    trackCount = 3,
                    completedLessons = 2,
                    totalLessons = 10
                )
            ),
            resumeTarget = ResumeTargetResponse(
                subjectName = "Mathematics",
                trackTitle = "Algebra",
                lessonId = lessonId,
                lessonTitle = "Quadratic Equations",
                completedLessons = 2,
                totalLessons = 10
            )
        )
        whenever(homeOverviewService.getOverview(userId)).thenReturn(response)

        mockMvc.get("/api/v1/home/overview") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.subjects.length()") { value(1) }
            jsonPath("$.subjects[0].id") { value(subjectId.toString()) }
            jsonPath("$.subjects[0].name") { value("Mathematics") }
            jsonPath("$.subjects[0].description") { value("The science of numbers") }
            jsonPath("$.subjects[0].trackCount") { value(3) }
            jsonPath("$.subjects[0].completedLessons") { value(2) }
            jsonPath("$.subjects[0].totalLessons") { value(10) }
            jsonPath("$.resumeTarget.subjectName") { value("Mathematics") }
            jsonPath("$.resumeTarget.trackTitle") { value("Algebra") }
            jsonPath("$.resumeTarget.lessonId") { value(lessonId.toString()) }
            jsonPath("$.resumeTarget.lessonTitle") { value("Quadratic Equations") }
            jsonPath("$.resumeTarget.completedLessons") { value(2) }
            jsonPath("$.resumeTarget.totalLessons") { value(10) }
        }
    }

    @Test
    fun `GET home overview returns 200 with null resumeTarget when nothing in progress`() {
        val userId = UUID.randomUUID()

        val response = HomeOverviewResponse(subjects = emptyList(), resumeTarget = null)
        whenever(homeOverviewService.getOverview(userId)).thenReturn(response)

        mockMvc.get("/api/v1/home/overview") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.subjects.length()") { value(0) }
            jsonPath("$.resumeTarget") { value(null as String?) }
        }
    }

    @Test
    fun `GET home overview returns 401 when not authenticated`() {
        mockMvc.get("/api/v1/home/overview").andExpect {
            status { isUnauthorized() }
        }
    }
}
