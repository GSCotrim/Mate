package com.gscotrim.mate.progress.business

import com.gscotrim.mate.lesson.model.BlockType
import com.gscotrim.mate.lesson.model.FullLesson
import com.gscotrim.mate.lesson.model.LessonBlock
import com.gscotrim.mate.lesson.repository.LessonRepository
import com.gscotrim.mate.progress.model.StoredLessonPosition
import com.gscotrim.mate.progress.repository.LessonPositionRepository
import com.gscotrim.mate.progress.repository.ProgressRepository
import com.gscotrim.mate.shared.exceptions.BlockNotInLessonException
import com.gscotrim.mate.shared.exceptions.LessonNotFoundException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Instant
import java.util.UUID

class LessonPositionServiceTest {

    private val lessonRepository = mock<LessonRepository>()
    private val lessonPositionRepository = mock<LessonPositionRepository>()
    private val progressRepository = mock<ProgressRepository>()
    private val service = LessonPositionService(lessonRepository, lessonPositionRepository, progressRepository)

    private val userId = UUID.randomUUID()
    private val lessonId = UUID.randomUUID()
    private val blockIds = List(4) { UUID.randomUUID() }

    private fun block(id: UUID, order: Int) =
        LessonBlock(id = id, orderIndex = order, type = BlockType.CONTENT, contentMarkdown = "x", exercise = null)

    private fun fullLesson() = FullLesson(
        id = lessonId,
        title = "t",
        description = null,
        blocks = blockIds.mapIndexed { i, id -> block(id, i) }
    )

    @Test
    fun `recordReached throws LessonNotFoundException when lesson missing`() {
        whenever(lessonRepository.findFullLesson(lessonId)).thenReturn(null)

        assertThrows<LessonNotFoundException> { service.recordReached(userId, lessonId, blockIds[0]) }

        verify(lessonPositionRepository, never()).upsert(any(), any(), any())
    }

    @Test
    fun `recordReached throws BlockNotInLessonException when block foreign`() {
        whenever(lessonRepository.findFullLesson(lessonId)).thenReturn(fullLesson())

        assertThrows<BlockNotInLessonException> { service.recordReached(userId, lessonId, UUID.randomUUID()) }

        verify(lessonPositionRepository, never()).upsert(any(), any(), any())
    }

    @Test
    fun `recordReached inserts on first report`() {
        whenever(lessonRepository.findFullLesson(lessonId)).thenReturn(fullLesson())
        whenever(lessonPositionRepository.find(userId, lessonId)).thenReturn(null)

        service.recordReached(userId, lessonId, blockIds[2])

        verify(lessonPositionRepository).upsert(userId, lessonId, blockIds[2])
    }

    @Test
    fun `recordReached advances when new block is further`() {
        whenever(lessonRepository.findFullLesson(lessonId)).thenReturn(fullLesson())
        whenever(lessonPositionRepository.find(userId, lessonId))
            .thenReturn(StoredLessonPosition(blockIds[1], Instant.EPOCH))

        service.recordReached(userId, lessonId, blockIds[3])

        verify(lessonPositionRepository).upsert(userId, lessonId, blockIds[3])
    }

    @Test
    fun `recordReached is a no-op when new block is not further`() {
        whenever(lessonRepository.findFullLesson(lessonId)).thenReturn(fullLesson())
        whenever(lessonPositionRepository.find(userId, lessonId))
            .thenReturn(StoredLessonPosition(blockIds[2], Instant.EPOCH))

        service.recordReached(userId, lessonId, blockIds[1])

        verify(lessonPositionRepository, never()).upsert(any(), any(), any())
    }

    @Test
    fun `recordReached advances when stored block was deleted from lesson`() {
        whenever(lessonRepository.findFullLesson(lessonId)).thenReturn(fullLesson())
        whenever(lessonPositionRepository.find(userId, lessonId))
            .thenReturn(StoredLessonPosition(UUID.randomUUID(), Instant.EPOCH))

        service.recordReached(userId, lessonId, blockIds[1])

        verify(lessonPositionRepository).upsert(userId, lessonId, blockIds[1])
    }

    @Test
    fun `getPosition throws LessonNotFoundException when lesson missing`() {
        whenever(lessonRepository.findFullLesson(lessonId)).thenReturn(null)

        assertThrows<LessonNotFoundException> { service.getPosition(userId, lessonId) }
    }

    @Test
    fun `getPosition projects stored pointer with completion applied`() {
        whenever(lessonRepository.findFullLesson(lessonId)).thenReturn(fullLesson())
        whenever(lessonPositionRepository.find(userId, lessonId))
            .thenReturn(StoredLessonPosition(blockIds[1], Instant.EPOCH))
        whenever(progressRepository.isCompleted(userId, lessonId)).thenReturn(false)

        val result = service.getPosition(userId, lessonId)

        assertEquals(blockIds[1], result.resumeBlockId)
        assertEquals(2, result.blocksReached)
        assertEquals(4, result.totalBlocks)
        assertEquals(50, result.percent)
    }

    @Test
    fun `getPosition returns not-started when no pointer`() {
        whenever(lessonRepository.findFullLesson(lessonId)).thenReturn(fullLesson())
        whenever(lessonPositionRepository.find(userId, lessonId)).thenReturn(null)
        whenever(progressRepository.isCompleted(userId, lessonId)).thenReturn(false)

        val result = service.getPosition(userId, lessonId)

        assertEquals(null, result.resumeBlockId)
        assertEquals(0, result.blocksReached)
        assertEquals(0, result.percent)
    }

    @Test
    fun `getPosition reports 100 percent when completed at last block`() {
        whenever(lessonRepository.findFullLesson(lessonId)).thenReturn(fullLesson())
        whenever(lessonPositionRepository.find(userId, lessonId))
            .thenReturn(StoredLessonPosition(blockIds[3], Instant.EPOCH))
        whenever(progressRepository.isCompleted(userId, lessonId)).thenReturn(true)

        val result = service.getPosition(userId, lessonId)

        assertEquals(100, result.percent)
    }
}
