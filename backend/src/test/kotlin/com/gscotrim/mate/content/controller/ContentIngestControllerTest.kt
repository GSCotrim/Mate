package com.gscotrim.mate.content.controller

import com.gscotrim.mate.content.business.ContentIngestService
import com.gscotrim.mate.content.business.IngestOutcome
import com.gscotrim.mate.content.business.IngestResult
import com.gscotrim.mate.shared.security.JwtService
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.eq
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@WebMvcTest(ContentIngestController::class)
@Import(ContentIngestControllerTest.PermitAllSecurity::class)
class ContentIngestControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var contentIngestService: ContentIngestService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @Test
    fun `rejects a version that does not match the content-vN pattern`() {
        mockMvc.perform(
            post(ContentIngestController.INGEST_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"version":"../../evil"}""")
        ).andExpect(status().isBadRequest)
    }

    @Test
    fun `maps a synced outcome to 200 with status synced`() {
        whenever(contentIngestService.ingest(eq("content-v3"), anyOrNull()))
            .thenReturn(IngestResult(IngestOutcome.SYNCED, "content-v3"))

        mockMvc.perform(
            post(ContentIngestController.INGEST_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"version":"content-v3","releaseRef":"r"}""")
        ).andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("synced"))
            .andExpect(jsonPath("$.version").value("content-v3"))
    }

    @Test
    fun `maps an unchanged outcome to 200 with status unchanged`() {
        whenever(contentIngestService.ingest(eq("content-v3"), anyOrNull()))
            .thenReturn(IngestResult(IngestOutcome.UNCHANGED, "content-v3"))

        mockMvc.perform(
            post(ContentIngestController.INGEST_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"version":"content-v3"}""")
        ).andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("unchanged"))
    }

    @Test
    fun `maps ContentValidationException to 422`() {
        whenever(contentIngestService.ingest(any(), anyOrNull()))
            .thenThrow(com.gscotrim.mate.content.ContentValidationException("bad"))

        mockMvc.perform(
            post(ContentIngestController.INGEST_PATH).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"version":"content-v3"}""")
        ).andExpect(status().isUnprocessableEntity)
    }

    @Test
    fun `maps ReleaseNotFoundException to 404`() {
        whenever(contentIngestService.ingest(any(), anyOrNull()))
            .thenThrow(com.gscotrim.mate.shared.exceptions.ReleaseNotFoundException("gone"))

        mockMvc.perform(
            post(ContentIngestController.INGEST_PATH).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"version":"content-v3"}""")
        ).andExpect(status().isNotFound)
    }

    @Test
    fun `maps ReleaseDownloadException to 502`() {
        whenever(contentIngestService.ingest(any(), anyOrNull()))
            .thenThrow(com.gscotrim.mate.shared.exceptions.ReleaseDownloadException("boom"))

        mockMvc.perform(
            post(ContentIngestController.INGEST_PATH).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"version":"content-v3"}""")
        ).andExpect(status().isBadGateway)
    }

    @org.springframework.boot.test.context.TestConfiguration
    class PermitAllSecurity {
        @org.springframework.context.annotation.Bean
        fun chain(http: org.springframework.security.config.annotation.web.builders.HttpSecurity): org.springframework.security.web.SecurityFilterChain =
            http.csrf { it.disable() }
                .authorizeHttpRequests { it.anyRequest().permitAll() }
                .build()
    }
}
