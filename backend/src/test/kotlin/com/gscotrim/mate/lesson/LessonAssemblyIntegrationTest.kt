package com.gscotrim.mate.lesson

import com.gscotrim.mate.TestcontainersConfiguration
import com.gscotrim.mate.lesson.model.BlockType
import com.gscotrim.mate.lesson.model.ExerciseType
import com.gscotrim.mate.lesson.repository.LessonRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.jdbc.Sql
import java.util.UUID

@Tag("integration")
@SpringBootTest
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("test")
class LessonAssemblyIntegrationTest {

    @Autowired
    private lateinit var lessonRepository: LessonRepository

    @Test
    @Sql(statements = [
        "DELETE FROM exercise_options",
        "DELETE FROM lesson_blocks",
        "DELETE FROM exercises",
        "DELETE FROM lessons",
        "DELETE FROM tracks",
        "DELETE FROM subjects",
        "INSERT INTO subjects (id, name, description, order_index) VALUES ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Maths', NULL, 1)",
        "INSERT INTO tracks (id, subject_id, title, description, order_index) VALUES ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Algebra', NULL, 1)",
        "INSERT INTO lessons (id, track_id, title, description, order_index) VALUES ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Equations', 'Learn equations', 1)",
        "INSERT INTO exercises (id, type, prompt, difficulty, topic_id, source_exam, source_year, source_ref, explanation, correct_answer) VALUES ('eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee', 'MULTIPLE_CHOICE', 'What is 2+2?', 'EASY', NULL, NULL, NULL, NULL, 'Simple addition', NULL)",
        "INSERT INTO exercises (id, type, prompt, difficulty, topic_id, source_exam, source_year, source_ref, explanation, correct_answer) VALUES ('ffffffff-ffff-ffff-ffff-ffffffffffff', 'WRITTEN', 'Explain addition.', 'MEDIUM', NULL, NULL, NULL, NULL, NULL, 'Adding two numbers together.')",
        "INSERT INTO lesson_blocks (id, lesson_id, block_key, order_index, type, content_markdown, exercise_id) VALUES ('11111111-1111-1111-1111-111111111111', 'cccccccc-cccc-cccc-cccc-cccccccccccc', 'b1', 1, 'CONTENT', '# Introduction', NULL)",
        "INSERT INTO lesson_blocks (id, lesson_id, block_key, order_index, type, content_markdown, exercise_id) VALUES ('22222222-2222-2222-2222-222222222222', 'cccccccc-cccc-cccc-cccc-cccccccccccc', 'b2', 2, 'EXERCISE', NULL, 'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee')",
        "INSERT INTO lesson_blocks (id, lesson_id, block_key, order_index, type, content_markdown, exercise_id) VALUES ('33333333-3333-3333-3333-333333333333', 'cccccccc-cccc-cccc-cccc-cccccccccccc', 'b3', 3, 'EXERCISE', NULL, 'ffffffff-ffff-ffff-ffff-ffffffffffff')",
        "INSERT INTO exercise_options (id, exercise_id, order_index, text, is_correct, feedback) VALUES ('44444444-4444-4444-4444-444444444444', 'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee', 1, '4', TRUE, 'Correct!')",
        "INSERT INTO exercise_options (id, exercise_id, order_index, text, is_correct, feedback) VALUES ('55555555-5555-5555-5555-555555555555', 'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee', 2, '5', FALSE, NULL)",
    ])
    @Sql(statements = [
        "DELETE FROM exercise_options",
        "DELETE FROM lesson_blocks",
        "DELETE FROM exercises",
        "DELETE FROM lessons",
        "DELETE FROM tracks",
        "DELETE FROM subjects"
    ], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    fun `findFullLesson assembles lesson with correct block order, option order, and exercise types`() {
        val lessonId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc")

        val result = lessonRepository.findFullLesson(lessonId)

        assertNotNull(result)
        assertEquals(lessonId, result!!.id)
        assertEquals("Equations", result.title)
        assertEquals("Learn equations", result.description)
        assertEquals(3, result.blocks.size)

        val block1 = result.blocks[0]
        assertEquals(UUID.fromString("11111111-1111-1111-1111-111111111111"), block1.id)
        assertEquals(1, block1.orderIndex)
        assertEquals(BlockType.CONTENT, block1.type)
        assertEquals("# Introduction", block1.contentMarkdown)
        assertNull(block1.exercise)

        val block2 = result.blocks[1]
        assertEquals(UUID.fromString("22222222-2222-2222-2222-222222222222"), block2.id)
        assertEquals(2, block2.orderIndex)
        assertEquals(BlockType.EXERCISE, block2.type)
        assertNull(block2.contentMarkdown)
        val mcExercise = block2.exercise!!
        assertEquals(UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee"), mcExercise.id)
        assertEquals(ExerciseType.MULTIPLE_CHOICE, mcExercise.type)
        assertEquals("What is 2+2?", mcExercise.prompt)
        assertEquals(2, mcExercise.options.size)
        assertEquals(UUID.fromString("44444444-4444-4444-4444-444444444444"), mcExercise.options[0].id)
        assertEquals(1, mcExercise.options[0].orderIndex)
        assertEquals("4", mcExercise.options[0].text)
        assertTrue(mcExercise.options[0].isCorrect)
        assertEquals("Correct!", mcExercise.options[0].feedback)
        assertEquals(UUID.fromString("55555555-5555-5555-5555-555555555555"), mcExercise.options[1].id)
        assertEquals(2, mcExercise.options[1].orderIndex)
        assertEquals("5", mcExercise.options[1].text)
        assertTrue(!mcExercise.options[1].isCorrect)
        assertNull(mcExercise.options[1].feedback)
        assertEquals("Simple addition", mcExercise.explanation)
        assertNull(mcExercise.correctAnswer)

        val block3 = result.blocks[2]
        assertEquals(UUID.fromString("33333333-3333-3333-3333-333333333333"), block3.id)
        assertEquals(3, block3.orderIndex)
        assertEquals(BlockType.EXERCISE, block3.type)
        val writtenExercise = block3.exercise!!
        assertEquals(UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff"), writtenExercise.id)
        assertEquals(ExerciseType.WRITTEN, writtenExercise.type)
        assertEquals("Explain addition.", writtenExercise.prompt)
        assertEquals(emptyList<Any>(), writtenExercise.options)
        assertEquals("Adding two numbers together.", writtenExercise.correctAnswer)
        assertNull(writtenExercise.explanation)
    }

    @Test
    fun `findFullLesson returns null when lesson does not exist`() {
        val unknownId = UUID.fromString("00000000-0000-0000-0000-000000000000")

        val result = lessonRepository.findFullLesson(unknownId)

        assertNull(result)
    }
}
