package com.gscotrim.mate.subject.controller

import com.gscotrim.mate.shared.config.SecurityConfig
import com.gscotrim.mate.shared.security.JwtService
import com.gscotrim.mate.subject.business.SubjectService
import com.gscotrim.mate.subject.model.Subject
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

@WebMvcTest(SubjectController::class)
@Import(SecurityConfig::class)
class SubjectControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var subjectService: SubjectService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @Test
    fun `GET subjects returns 200 with JSON array in order when authenticated`() {
        val id1 = UUID.randomUUID()
        val id2 = UUID.randomUUID()
        whenever(subjectService.listSubjects()).thenReturn(
            listOf(
                Subject(id = id1, name = "Maths", description = "Numbers", orderIndex = 1),
                Subject(id = id2, name = "Science", description = null, orderIndex = 2),
            )
        )

        mockMvc.get(SubjectController.SUBJECTS_PATH) {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(2) }
            jsonPath("$[0].id") { value(id1.toString()) }
            jsonPath("$[0].name") { value("Maths") }
            jsonPath("$[0].description") { value("Numbers") }
            jsonPath("$[1].id") { value(id2.toString()) }
            jsonPath("$[1].name") { value("Science") }
            jsonPath("$[1].description") { value(null as String?) }
        }
    }

    @Test
    fun `GET subjects returns 200 with empty array when no subjects exist`() {
        whenever(subjectService.listSubjects()).thenReturn(emptyList())

        mockMvc.get(SubjectController.SUBJECTS_PATH) {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(0) }
        }
    }

    @Test
    fun `GET subjects returns 401 when not authenticated`() {
        mockMvc.get(SubjectController.SUBJECTS_PATH).andExpect {
            status { isUnauthorized() }
        }
    }
}
