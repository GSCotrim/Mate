package com.gscotrim.mate.progress.controller

import com.gscotrim.mate.progress.business.LessonPositionService
import com.gscotrim.mate.progress.model.dto.LessonPositionResponse
import com.gscotrim.mate.shared.config.SecurityConfig
import com.gscotrim.mate.shared.exceptions.BlockNotInLessonException
import com.gscotrim.mate.shared.exceptions.LessonNotFoundException
import com.gscotrim.mate.shared.security.JwtService
import org.junit.jupiter.api.Test
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.put
import java.util.UUID

@WebMvcTest(LessonPositionController::class)
@Import(SecurityConfig::class)
class LessonPositionControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var lessonPositionService: LessonPositionService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @Test
    fun `PUT position returns 204 and delegates to service`() {
        val userId = UUID.randomUUID()
        val lessonId = UUID.randomUUID()
        val blockId = UUID.randomUUID()

        mockMvc.put("/api/v1/lessons/$lessonId/position") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"blockId":"$blockId"}"""
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isNoContent() }
        }
        verify(lessonPositionService).recordReached(userId, lessonId, blockId)
    }

    @Test
    fun `PUT position returns 400 when block is foreign`() {
        val userId = UUID.randomUUID()
        val lessonId = UUID.randomUUID()
        val blockId = UUID.randomUUID()
        whenever(lessonPositionService.recordReached(userId, lessonId, blockId))
            .thenThrow(BlockNotInLessonException(blockId, lessonId))

        mockMvc.put("/api/v1/lessons/$lessonId/position") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"blockId":"$blockId"}"""
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isBadRequest() }
        }
    }

    @Test
    fun `PUT position returns 404 when lesson missing`() {
        val userId = UUID.randomUUID()
        val lessonId = UUID.randomUUID()
        val blockId = UUID.randomUUID()
        whenever(lessonPositionService.recordReached(userId, lessonId, blockId))
            .thenThrow(LessonNotFoundException(lessonId))

        mockMvc.put("/api/v1/lessons/$lessonId/position") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"blockId":"$blockId"}"""
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isNotFound() }
        }
    }

    @Test
    fun `PUT position returns 401 when not authenticated`() {
        val lessonId = UUID.randomUUID()
        mockMvc.put("/api/v1/lessons/$lessonId/position") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"blockId":"${UUID.randomUUID()}"}"""
        }.andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `GET position returns 200 with DTO`() {
        val userId = UUID.randomUUID()
        val lessonId = UUID.randomUUID()
        val resumeBlockId = UUID.randomUUID()
        whenever(lessonPositionService.getPosition(userId, lessonId))
            .thenReturn(LessonPositionResponse(resumeBlockId, 2, 4, 50))

        mockMvc.get("/api/v1/lessons/$lessonId/position") {
            with(authentication(UsernamePasswordAuthenticationToken(userId, null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.resumeBlockId") { value(resumeBlockId.toString()) }
            jsonPath("$.blocksReached") { value(2) }
            jsonPath("$.totalBlocks") { value(4) }
            jsonPath("$.percent") { value(50) }
        }
    }

    @Test
    fun `GET position returns 401 when not authenticated`() {
        val lessonId = UUID.randomUUID()
        mockMvc.get("/api/v1/lessons/$lessonId/position").andExpect {
            status { isUnauthorized() }
        }
    }
}
