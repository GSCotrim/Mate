package com.gscotrim.mate.lesson.controller

import com.gscotrim.mate.lesson.business.LessonService
import com.gscotrim.mate.lesson.business.MediaUrlResolver
import com.gscotrim.mate.lesson.model.BlockType
import com.gscotrim.mate.lesson.model.Exercise
import com.gscotrim.mate.lesson.model.ExerciseOption
import com.gscotrim.mate.lesson.model.ExerciseType
import com.gscotrim.mate.lesson.model.FullLesson
import com.gscotrim.mate.lesson.model.InteractiveSpecSamples
import com.gscotrim.mate.lesson.model.LessonBlock
import com.gscotrim.mate.lesson.model.dto.MediaRef
import com.gscotrim.mate.shared.config.SecurityConfig
import com.gscotrim.mate.shared.exceptions.LessonNotFoundException
import com.gscotrim.mate.shared.security.JwtService
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import java.net.URI
import java.util.UUID

@WebMvcTest(LessonController::class)
@Import(SecurityConfig::class)
class LessonControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var lessonService: LessonService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @MockitoBean
    private lateinit var mediaUrlResolver: MediaUrlResolver

    @BeforeEach
    fun resetMediaResolver() {
        whenever(mediaUrlResolver.resolve(any())).thenReturn(emptyList())
    }

    private val lessonId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    private val contentBlockId = UUID.fromString("11111111-1111-1111-1111-111111111111")
    private val mcBlockId = UUID.fromString("22222222-2222-2222-2222-222222222222")
    private val writtenBlockId = UUID.fromString("33333333-3333-3333-3333-333333333333")
    private val mcExerciseId = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee")
    private val writtenExerciseId = UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff")
    private val option1Id = UUID.fromString("44444444-4444-4444-4444-444444444444")
    private val option2Id = UUID.fromString("55555555-5555-5555-5555-555555555555")

    private val CORRECT_ANSWER_TEXT = "THE_CORRECT_ANSWER_VALUE"
    private val EXPLANATION_TEXT = "THE_EXPLANATION_VALUE"
    private val FEEDBACK_TEXT = "THE_FEEDBACK_VALUE"

    private fun buildFullLesson(): FullLesson {
        val mcOption1 = ExerciseOption(
            id = option1Id,
            orderIndex = 1,
            text = "Option A text",
            isCorrect = true,
            feedback = FEEDBACK_TEXT
        )
        val mcOption2 = ExerciseOption(
            id = option2Id,
            orderIndex = 2,
            text = "Option B text",
            isCorrect = false,
            feedback = null
        )
        val mcExercise = Exercise(
            id = mcExerciseId,
            type = ExerciseType.MULTIPLE_CHOICE,
            prompt = "What is 2+2?",
            options = listOf(mcOption1, mcOption2),
            correctAnswer = CORRECT_ANSWER_TEXT,
            explanation = EXPLANATION_TEXT
        )
        val writtenExercise = Exercise(
            id = writtenExerciseId,
            type = ExerciseType.WRITTEN,
            prompt = "Explain addition.",
            options = emptyList(),
            correctAnswer = CORRECT_ANSWER_TEXT,
            explanation = EXPLANATION_TEXT
        )
        return FullLesson(
            id = lessonId,
            title = "Test Lesson",
            description = "A lesson for testing",
            summary = listOf("Key point one", "Key point two"),
            tags = listOf("algebra", "intro"),
            blocks = listOf(
                LessonBlock(
                    id = contentBlockId,
                    orderIndex = 1,
                    type = BlockType.CONTENT,
                    contentMarkdown = "# Introduction\nSome content here.",
                    exercise = null
                ),
                LessonBlock(
                    id = mcBlockId,
                    orderIndex = 2,
                    type = BlockType.EXERCISE,
                    contentMarkdown = null,
                    exercise = mcExercise
                ),
                LessonBlock(
                    id = writtenBlockId,
                    orderIndex = 3,
                    type = BlockType.EXERCISE,
                    contentMarkdown = null,
                    exercise = writtenExercise
                )
            )
        )
    }

    @Test
    fun `GET lesson returns 200 with blocks in order and correct type discriminators when authenticated`() {
        whenever(lessonService.getLesson(lessonId)).thenReturn(buildFullLesson())

        mockMvc.get("/api/v1/lessons/$lessonId") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.id") { value(lessonId.toString()) }
            jsonPath("$.title") { value("Test Lesson") }
            jsonPath("$.description") { value("A lesson for testing") }
            jsonPath("$.summary.length()") { value(2) }
            jsonPath("$.summary[0]") { value("Key point one") }
            jsonPath("$.summary[1]") { value("Key point two") }
            jsonPath("$.tags.length()") { value(2) }
            jsonPath("$.tags[0]") { value("algebra") }
            jsonPath("$.tags[1]") { value("intro") }
            jsonPath("$.blocks.length()") { value(3) }
            jsonPath("$.blocks[0].type") { value("CONTENT") }
            jsonPath("$.blocks[0].id") { value(contentBlockId.toString()) }
            jsonPath("$.blocks[0].contentMarkdown") { value("# Introduction\nSome content here.") }
            jsonPath("$.blocks[1].type") { value("EXERCISE") }
            jsonPath("$.blocks[1].id") { value(mcBlockId.toString()) }
            jsonPath("$.blocks[2].type") { value("EXERCISE") }
            jsonPath("$.blocks[2].id") { value(writtenBlockId.toString()) }
        }
    }

    @Test
    fun `GET lesson returns MC exercise with options containing id and text when authenticated`() {
        whenever(lessonService.getLesson(lessonId)).thenReturn(buildFullLesson())

        mockMvc.get("/api/v1/lessons/$lessonId") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.blocks[1].exercise.id") { value(mcExerciseId.toString()) }
            jsonPath("$.blocks[1].exercise.type") { value("MULTIPLE_CHOICE") }
            jsonPath("$.blocks[1].exercise.prompt") { value("What is 2+2?") }
            jsonPath("$.blocks[1].exercise.options.length()") { value(2) }
            jsonPath("$.blocks[1].exercise.options[0].id") { value(option1Id.toString()) }
            jsonPath("$.blocks[1].exercise.options[0].text") { value("Option A text") }
            jsonPath("$.blocks[1].exercise.options[1].id") { value(option2Id.toString()) }
            jsonPath("$.blocks[1].exercise.options[1].text") { value("Option B text") }
        }
    }

    @Test
    fun `GET lesson returns WRITTEN exercise with no options field when authenticated`() {
        whenever(lessonService.getLesson(lessonId)).thenReturn(buildFullLesson())

        mockMvc.get("/api/v1/lessons/$lessonId") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.blocks[2].exercise.id") { value(writtenExerciseId.toString()) }
            jsonPath("$.blocks[2].exercise.type") { value("WRITTEN") }
            jsonPath("$.blocks[2].exercise.prompt") { value("Explain addition.") }
            jsonPath("$.blocks[2].exercise.options") { doesNotExist() }
        }
    }

    @Test
    fun `GET lesson SECURITY - response body contains no answer fields or answer strings`() {
        whenever(lessonService.getLesson(lessonId)).thenReturn(buildFullLesson())

        val result = mockMvc.get("/api/v1/lessons/$lessonId") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.blocks[1].exercise.isCorrect") { doesNotExist() }
            jsonPath("$.blocks[1].exercise.correctAnswer") { doesNotExist() }
            jsonPath("$.blocks[1].exercise.explanation") { doesNotExist() }
            jsonPath("$.blocks[1].exercise.feedback") { doesNotExist() }
            jsonPath("$.blocks[1].exercise.options[0].isCorrect") { doesNotExist() }
            jsonPath("$.blocks[1].exercise.options[0].feedback") { doesNotExist() }
            jsonPath("$.blocks[2].exercise.isCorrect") { doesNotExist() }
            jsonPath("$.blocks[2].exercise.correctAnswer") { doesNotExist() }
            jsonPath("$.blocks[2].exercise.explanation") { doesNotExist() }
        }.andReturn()

        val body = result.response.contentAsString
        assertFalse(body.contains("isCorrect"), "Response must not contain 'isCorrect'")
        assertFalse(body.contains("correctAnswer"), "Response must not contain 'correctAnswer'")
        assertFalse(body.contains("explanation"), "Response must not contain 'explanation'")
        assertFalse(body.contains("feedback"), "Response must not contain 'feedback'")
        assertFalse(body.contains(CORRECT_ANSWER_TEXT), "Response must not contain the correct answer value")
        assertFalse(body.contains(EXPLANATION_TEXT), "Response must not contain the explanation value")
        assertFalse(body.contains(FEEDBACK_TEXT), "Response must not contain the feedback value")
    }

    @Test
    fun `GET lesson returns 404 when lesson not found`() {
        whenever(lessonService.getLesson(lessonId)).thenThrow(LessonNotFoundException(lessonId))

        mockMvc.get("/api/v1/lessons/$lessonId") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isNotFound() }
            jsonPath("$.message") { value("Lesson not found: $lessonId") }
        }
    }

    @Test
    fun `GET lesson returns 401 when not authenticated`() {
        mockMvc.get("/api/v1/lessons/$lessonId").andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `GET lesson returns media manifest with only the resolver-exposed fields`() {
        whenever(lessonService.getLesson(lessonId)).thenReturn(buildFullLesson())
        whenever(mediaUrlResolver.resolve(any())).thenReturn(
            listOf(
                MediaRef(
                    key = "media/abc.svg",
                    url = URI.create("http://fake-bucket/media/abc.svg"),
                    contentType = "image/svg+xml",
                    altText = "A diagram",
                    width = 320,
                    height = 240
                )
            )
        )

        val result = mockMvc.get("/api/v1/lessons/$lessonId") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isOk() }
            jsonPath("$.media.length()") { value(1) }
            jsonPath("$.media[0].key") { value("media/abc.svg") }
            jsonPath("$.media[0].url") { value("http://fake-bucket/media/abc.svg") }
            jsonPath("$.media[0].contentType") { value("image/svg+xml") }
            jsonPath("$.media[0].altText") { value("A diagram") }
            jsonPath("$.media[0].width") { value(320) }
            jsonPath("$.media[0].height") { value(240) }
        }.andReturn()

        val body = result.response.contentAsString
        assertFalse(body.contains("isCorrect"), "Media manifest must not leak answer data")
        assertFalse(body.contains("correctAnswer"), "Media manifest must not leak answer data")
        assertFalse(body.contains(CORRECT_ANSWER_TEXT), "Media manifest must not leak answer data")
    }

    @Test
    fun `GET lesson with an interactive block returns exactly the wire contract fixture`() {
        val fixture = javaClass.getResource(INTERACTIVE_FIXTURE)!!.readText()
        val lesson = FullLesson(
            id = lessonId,
            title = "Função afim",
            description = "Explorando a reta",
            summary = emptyList(),
            tags = emptyList(),
            blocks = listOf(
                LessonBlock(
                    id = UUID.fromString("0b0e7c58-6f0e-4b53-9f43-2f6f4f4f7a11"),
                    orderIndex = 0,
                    type = BlockType.INTERACTIVE,
                    contentMarkdown = null,
                    exercise = null,
                    interactive = InteractiveSpecSamples.slopeExplorer()
                )
            )
        )
        whenever(lessonService.getLesson(lessonId)).thenReturn(lesson)

        mockMvc.get("/api/v1/lessons/$lessonId") {
            with(authentication(UsernamePasswordAuthenticationToken(UUID.randomUUID(), null, emptyList())))
        }.andExpect {
            status { isOk() }
            content { json(fixture, JsonCompareMode.STRICT) }
        }
    }

    private companion object {
        const val INTERACTIVE_FIXTURE = "/fixtures/lesson-with-interactive-block.json"
    }
}
