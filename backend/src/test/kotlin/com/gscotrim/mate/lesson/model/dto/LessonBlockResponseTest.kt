package com.gscotrim.mate.lesson.model.dto

import com.gscotrim.mate.lesson.model.BlockType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LessonBlockResponseTest {

    @Test
    fun `CONTENT_TYPE matches BlockType CONTENT name`() {
        assertEquals(BlockType.CONTENT.name, LessonBlockResponse.CONTENT_TYPE)
    }

    @Test
    fun `EXERCISE_TYPE matches BlockType EXERCISE name`() {
        assertEquals(BlockType.EXERCISE.name, LessonBlockResponse.EXERCISE_TYPE)
    }

    @Test
    fun `INTERACTIVE_TYPE matches BlockType INTERACTIVE name`() {
        assertEquals(BlockType.INTERACTIVE.name, LessonBlockResponse.INTERACTIVE_TYPE)
    }
}
