package com.gscotrim.mate.progress.business

import com.gscotrim.mate.lesson.model.Lesson
import com.gscotrim.mate.lesson.repository.LessonRepository
import com.gscotrim.mate.progress.model.StoredLessonPosition
import com.gscotrim.mate.progress.repository.LessonPositionRepository
import com.gscotrim.mate.progress.repository.ProgressRepository
import com.gscotrim.mate.shared.exceptions.LessonNotFoundException
import com.gscotrim.mate.shared.exceptions.TrackNotFoundException
import com.gscotrim.mate.track.repository.TrackRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

class ProgressServiceTest {

    private val progressRepository = mock<ProgressRepository>()
    private val lessonRepository = mock<LessonRepository>()
    private val trackRepository = mock<TrackRepository>()
    private val lessonPositionRepository = mock<LessonPositionRepository>()
    private val clock = Clock.fixed(Instant.parse("2026-06-04T15:00:00Z"), ZoneId.of("America/Sao_Paulo"))
    private val service = ProgressService(progressRepository, lessonRepository, trackRepository, lessonPositionRepository, clock)

    @Test
    fun `complete records when lesson exists`() {
        val userId = UUID.randomUUID()
        val lessonId = UUID.randomUUID()
        whenever(lessonRepository.existsById(lessonId)).thenReturn(true)

        service.complete(userId, lessonId)

        verify(progressRepository).recordCompletion(userId, lessonId)
    }

    @Test
    fun `complete throws LessonNotFoundException when lesson does not exist`() {
        val userId = UUID.randomUUID()
        val lessonId = UUID.randomUUID()
        whenever(lessonRepository.existsById(lessonId)).thenReturn(false)

        assertThrows<LessonNotFoundException> { service.complete(userId, lessonId) }

        verify(progressRepository, never()).recordCompletion(userId, lessonId)
    }

    @Test
    fun `getTrackProgress returns completed and total lessons`() {
        val userId = UUID.randomUUID()
        val trackId = UUID.randomUUID()
        whenever(trackRepository.existsById(trackId)).thenReturn(true)
        whenever(progressRepository.countCompletedInTrack(userId, trackId)).thenReturn(3)
        whenever(lessonRepository.countByTrackId(trackId)).thenReturn(5)

        val result = service.getTrackProgress(userId, trackId)

        assertEquals(3, result.completedLessons)
        assertEquals(5, result.totalLessons)
    }

    @Test
    fun `getTrackProgress returns per-lesson percents in spine order`() {
        val userId = UUID.randomUUID()
        val trackId = UUID.randomUUID()
        val lessonOne = lessonInTrack(trackId, orderIndex = 0)
        val lessonTwo = lessonInTrack(trackId, orderIndex = 1)
        val lessonThree = lessonInTrack(trackId, orderIndex = 2)
        val lessonFour = lessonInTrack(trackId, orderIndex = 3)
        val lessonFive = lessonInTrack(trackId, orderIndex = 4)
        val orderedLessons = listOf(lessonOne, lessonTwo, lessonThree, lessonFour, lessonFive)
        val lessonTwoBlocks = List(3) { UUID.randomUUID() }
        val lessonThreeBlocks = List(2) { UUID.randomUUID() }
        val blockIdsByLesson = mapOf(
            lessonOne.id to List(4) { UUID.randomUUID() },
            lessonTwo.id to lessonTwoBlocks,
            lessonThree.id to lessonThreeBlocks,
            lessonFour.id to List(2) { UUID.randomUUID() }
        )
        val positionsByLesson = mapOf(
            lessonTwo.id to StoredLessonPosition(lessonTwoBlocks[1], Instant.parse("2026-06-01T12:00:00Z")),
            lessonThree.id to StoredLessonPosition(lessonThreeBlocks[1], Instant.parse("2026-06-02T12:00:00Z"))
        )
        whenever(trackRepository.existsById(trackId)).thenReturn(true)
        whenever(progressRepository.countCompletedInTrack(userId, trackId)).thenReturn(1)
        whenever(lessonRepository.countByTrackId(trackId)).thenReturn(5)
        whenever(lessonRepository.findSummariesByTrackOrdered(trackId)).thenReturn(orderedLessons)
        whenever(lessonRepository.findOrderedBlockIdsByTrack(trackId)).thenReturn(blockIdsByLesson)
        whenever(lessonPositionRepository.findAllInLessons(userId, orderedLessons.map { it.id })).thenReturn(positionsByLesson)
        whenever(progressRepository.completedLessonIds(userId, trackId)).thenReturn(setOf(lessonOne.id))

        val result = service.getTrackProgress(userId, trackId)

        assertEquals(5, result.lessons.size)
        assertEquals(orderedLessons.map { it.id }, result.lessons.map { it.lessonId })
        assertEquals(listOf(100, 67, 99, 0, 0), result.lessons.map { it.percent })
        assertEquals(listOf(true, false, false, false, false), result.lessons.map { it.completed })
    }

    @Test
    fun `getTrackProgress reports one hundred percent for a completed lesson without blocks`() {
        val userId = UUID.randomUUID()
        val trackId = UUID.randomUUID()
        val blocklessLesson = lessonInTrack(trackId, orderIndex = 0)
        whenever(trackRepository.existsById(trackId)).thenReturn(true)
        whenever(progressRepository.countCompletedInTrack(userId, trackId)).thenReturn(1)
        whenever(lessonRepository.countByTrackId(trackId)).thenReturn(1)
        whenever(lessonRepository.findSummariesByTrackOrdered(trackId)).thenReturn(listOf(blocklessLesson))
        whenever(lessonRepository.findOrderedBlockIdsByTrack(trackId)).thenReturn(emptyMap())
        whenever(lessonPositionRepository.findAllInLessons(userId, listOf(blocklessLesson.id))).thenReturn(emptyMap())
        whenever(progressRepository.completedLessonIds(userId, trackId)).thenReturn(setOf(blocklessLesson.id))

        val result = service.getTrackProgress(userId, trackId)

        assertEquals(1, result.lessons.size)
        assertEquals(100, result.lessons.single().percent)
        assertEquals(true, result.lessons.single().completed)
    }

    private fun lessonInTrack(trackId: UUID, orderIndex: Int) = Lesson(
        id = UUID.randomUUID(),
        trackId = trackId,
        title = "Lesson $orderIndex",
        description = null,
        orderIndex = orderIndex
    )

    @Test
    fun `getTrackProgress throws TrackNotFoundException when track does not exist`() {
        val userId = UUID.randomUUID()
        val trackId = UUID.randomUUID()
        whenever(trackRepository.existsById(trackId)).thenReturn(false)

        assertThrows<TrackNotFoundException> { service.getTrackProgress(userId, trackId) }
    }

    @Test
    fun `getStreak returns streak computed from completion instants`() {
        val userId = UUID.randomUUID()
        val today = Instant.parse("2026-06-04T18:00:00Z")
        whenever(progressRepository.completionInstants(userId)).thenReturn(listOf(today))

        val result = service.getStreak(userId)

        assertEquals(1, result.currentStreak)
        assertEquals(1, result.longestStreak)
    }
}
