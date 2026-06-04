package com.gscotrim.mate.progress.business

import com.gscotrim.mate.lesson.repository.LessonRepository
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
    private val clock = Clock.fixed(Instant.parse("2026-06-04T15:00:00Z"), ZoneId.of("America/Sao_Paulo"))
    private val service = ProgressService(progressRepository, lessonRepository, trackRepository, clock)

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
