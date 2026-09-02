package com.gscotrim.mate.progress.business

import com.gscotrim.mate.progress.model.dto.LessonPositionResponse
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.UUID

class LessonPositionProjectorTest {

    private val blocks = List(10) { UUID.randomUUID() }

    @Test
    fun `not started and not completed is zero percent with null resume`() {
        val result = LessonPositionProjector.project(null, blocks, completed = false)
        assertEquals(LessonPositionResponse(null, 0, 10, 0), result)
    }

    @Test
    fun `not started but completed is 100 percent`() {
        val result = LessonPositionProjector.project(null, blocks, completed = true)
        assertEquals(100, result.percent)
        assertEquals(10, result.totalBlocks)
    }

    @Test
    fun `mid lesson reports one-based blocksReached and rounded percent`() {
        val result = LessonPositionProjector.project(blocks[5], blocks, completed = false)
        assertEquals(blocks[5], result.resumeBlockId)
        assertEquals(6, result.blocksReached)
        assertEquals(60, result.percent)
    }

    @Test
    fun `last block not completed caps at 99 percent`() {
        val result = LessonPositionProjector.project(blocks[9], blocks, completed = false)
        assertEquals(10, result.blocksReached)
        assertEquals(99, result.percent)
    }

    @Test
    fun `last block completed is 100 percent`() {
        val result = LessonPositionProjector.project(blocks[9], blocks, completed = true)
        assertEquals(100, result.percent)
    }

    @Test
    fun `single block lesson not completed caps at 99`() {
        val single = listOf(UUID.randomUUID())
        val result = LessonPositionProjector.project(single[0], single, completed = false)
        assertEquals(1, result.blocksReached)
        assertEquals(1, result.totalBlocks)
        assertEquals(99, result.percent)
    }

    @Test
    fun `stored block absent from lesson resets to not started`() {
        val orphan = UUID.randomUUID()
        val result = LessonPositionProjector.project(orphan, blocks, completed = false)
        assertEquals(LessonPositionResponse(null, 0, 10, 0), result)
    }

    @Test
    fun `percent rounds half up`() {
        val three = List(3) { UUID.randomUUID() }
        val result = LessonPositionProjector.project(three[1], three, completed = false)
        assertEquals(67, result.percent)
    }

    @Test
    fun `percent at an exact half tie rounds up`() {
        val eight = List(8) { UUID.randomUUID() }
        val result = LessonPositionProjector.project(eight[0], eight, completed = false)
        assertEquals(1, result.blocksReached)
        assertEquals(13, result.percent)
    }
}
