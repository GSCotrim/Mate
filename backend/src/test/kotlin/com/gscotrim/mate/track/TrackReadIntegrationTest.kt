package com.gscotrim.mate.track

import com.gscotrim.mate.TestcontainersConfiguration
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
class TrackReadIntegrationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Test
    @Sql(statements = [
        "DELETE FROM tracks",
        "DELETE FROM subjects",
        "INSERT INTO subjects (id, name, description, order_index) VALUES ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'Maths', NULL, 1)",
        "INSERT INTO tracks (id, subject_id, title, description, order_index) VALUES ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'cccccccc-cccc-cccc-cccc-cccccccccccc', 'Algebra', 'Equations', 2)",
        "INSERT INTO tracks (id, subject_id, title, description, order_index) VALUES ('eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee', 'cccccccc-cccc-cccc-cccc-cccccccccccc', 'Numbers', NULL, 1)",
    ])
    @Sql(statements = ["DELETE FROM tracks", "DELETE FROM subjects"], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    fun `GET tracks returns tracks ordered by order_index ascending`() {
        mockMvc.get("/api/v1/subjects/cccccccc-cccc-cccc-cccc-cccccccccccc/tracks") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(2) }
            jsonPath("$[0].title") { value("Numbers") }
            jsonPath("$[0].description") { value(null as String?) }
            jsonPath("$[1].title") { value("Algebra") }
            jsonPath("$[1].description") { value("Equations") }
        }
    }

    @Test
    fun `GET tracks returns 404 when subject does not exist`() {
        val unknownSubjectId = UUID.randomUUID()

        mockMvc.get("/api/v1/subjects/$unknownSubjectId/tracks") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isNotFound() }
            jsonPath("$.message") { value("Subject not found: $unknownSubjectId") }
        }
    }
}
