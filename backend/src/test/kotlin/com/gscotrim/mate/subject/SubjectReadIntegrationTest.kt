package com.gscotrim.mate.subject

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
class SubjectReadIntegrationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Test
    @Sql(statements = [
        "DELETE FROM subjects",
        "INSERT INTO subjects (id, name, description, order_index) VALUES ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Science', 'Natural world', 2)",
        "INSERT INTO subjects (id, name, description, order_index) VALUES ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Maths', NULL, 1)",
    ])
    @Sql(statements = ["DELETE FROM subjects"], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    fun `GET subjects returns subjects ordered by order_index ascending`() {
        mockMvc.get("/api/v1/subjects") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(2) }
            jsonPath("$[0].name") { value("Maths") }
            jsonPath("$[0].description") { value(null as String?) }
            jsonPath("$[1].name") { value("Science") }
            jsonPath("$[1].description") { value("Natural world") }
        }
    }
}
