package com.gscotrim.mate.progress.controller

import com.gscotrim.mate.progress.business.ProgressService
import com.gscotrim.mate.progress.model.dto.TrackProgressResponse
import com.gscotrim.mate.shared.config.SecurityConfig
import com.gscotrim.mate.shared.security.JwtService
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.TestPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import java.util.UUID

@WebMvcTest(ProgressController::class)
@Import(SecurityConfig::class)
@TestPropertySource(properties = ["app.features.streaks-enabled=false"])
class ProgressControllerStreakDisabledTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var progressService: ProgressService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @Test
    fun `streak returns 404 when streaks feature is disabled`() {
        val userId = UUID.randomUUID()

        mockMvc.get("/api/v1/me/streak") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isNotFound() }
        }
        verify(progressService, never()).getStreak(any())
    }

    @Test
    fun `track progress still works when streaks feature is disabled`() {
        val userId = UUID.randomUUID()
        val trackId = UUID.randomUUID()
        whenever(progressService.getTrackProgress(userId, trackId)).thenReturn(TrackProgressResponse(1, 3, emptyList()))

        mockMvc.get("/api/v1/tracks/$trackId/progress") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isOk() }
        }
    }
}
