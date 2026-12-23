package com.gscotrim.mate.lesson.model.dto

import com.gscotrim.mate.lesson.model.BlockType
import com.gscotrim.mate.lesson.model.Exercise
import com.gscotrim.mate.lesson.model.ExerciseType
import com.gscotrim.mate.lesson.model.InteractiveSpecSamples
import com.gscotrim.mate.lesson.model.LessonBlock
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class LessonResponseExtensionsTest {

    @Test
    fun `content block carries its id`() {
        val id = UUID.randomUUID()
        val block = LessonBlock(id, 0, BlockType.CONTENT, "Hello", null)

        val response = block.toResponse()

        assertTrue(response is ContentBlockResponse)
        assertEquals(id, (response as ContentBlockResponse).id)
    }

    @Test
    fun `exercise block carries its id`() {
        val id = UUID.randomUUID()
        val exercise = Exercise(UUID.randomUUID(), ExerciseType.WRITTEN, "Prompt", emptyList(), null, null)
        val block = LessonBlock(id, 1, BlockType.EXERCISE, null, exercise)

        val response = block.toResponse()

        assertTrue(response is ExerciseBlockResponse)
        assertEquals(id, (response as ExerciseBlockResponse).id)
    }

    @Test
    fun `placeholder block carries its id`() {
        val id = UUID.randomUUID()
        val block = LessonBlock(id, 2, BlockType.EXERCISE_PLACEHOLDER, null, null)

        val response = block.toResponse()

        assertTrue(response is ExercisePlaceholderBlockResponse)
        assertEquals(id, (response as ExercisePlaceholderBlockResponse).id)
    }

    @Test
    fun `interactive block carries its id and its spec`() {
        val id = UUID.randomUUID()
        val spec = InteractiveSpecSamples.slopeExplorer()
        val block = LessonBlock(id, 3, BlockType.INTERACTIVE, null, null, spec)

        val response = block.toResponse()

        assertEquals(InteractiveBlockResponse(id, spec), response)
        assertEquals("INTERACTIVE", response.type)
    }
}
