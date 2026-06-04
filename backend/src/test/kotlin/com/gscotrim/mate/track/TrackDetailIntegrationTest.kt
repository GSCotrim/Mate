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
class TrackDetailIntegrationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Test
    @Sql(statements = [
        "DELETE FROM lessons",
        "DELETE FROM tracks",
        "DELETE FROM subjects",
        "INSERT INTO subjects (id, name, description, order_index) VALUES ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Maths', NULL, 1)",
        "INSERT INTO tracks (id, subject_id, title, description, order_index) VALUES ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Algebra', 'Equations', 1)",
        "INSERT INTO lessons (id, track_id, title, description, order_index) VALUES ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Advanced', NULL, 2)",
        "INSERT INTO lessons (id, track_id, title, description, order_index) VALUES ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Intro', 'Basics', 1)",
    ])
    @Sql(statements = ["DELETE FROM lessons", "DELETE FROM tracks", "DELETE FROM subjects"], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    fun `GET track returns track with lessons ordered by order_index ascending`() {
        mockMvc.get("/api/v1/tracks/bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.id") { value("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb") }
            jsonPath("$.title") { value("Algebra") }
            jsonPath("$.description") { value("Equations") }
            jsonPath("$.lessons.length()") { value(2) }
            jsonPath("$.lessons[0].id") { value("dddddddd-dddd-dddd-dddd-dddddddddddd") }
            jsonPath("$.lessons[0].title") { value("Intro") }
            jsonPath("$.lessons[1].id") { value("cccccccc-cccc-cccc-cccc-cccccccccccc") }
            jsonPath("$.lessons[1].title") { value("Advanced") }
        }
    }

    @Test
    fun `GET track returns 404 when track does not exist`() {
        val unknownTrackId = UUID.randomUUID()

        mockMvc.get("/api/v1/tracks/$unknownTrackId") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isNotFound() }
            jsonPath("$.message") { value("Track not found: $unknownTrackId") }
        }
    }
}
