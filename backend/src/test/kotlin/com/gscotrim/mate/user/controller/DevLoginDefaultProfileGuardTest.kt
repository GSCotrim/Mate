package com.gscotrim.mate.user.controller

import com.gscotrim.mate.TestcontainersConfiguration
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.TestPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("test")
@TestPropertySource(properties = ["app.auth.dev-login-enabled=true"])
class DevLoginDefaultProfileGuardTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Test
    fun `dev login is not reachable without the dev profile even when the flag is enabled`() {
        val status = mockMvc.post("/api/v1/dev/login").andReturn().response.status

        assertTrue(status == 401 || status == 404, "Expected 401 or 404 but was $status")
    }
}
