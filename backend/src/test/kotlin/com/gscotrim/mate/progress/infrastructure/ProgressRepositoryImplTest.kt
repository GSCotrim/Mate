package com.gscotrim.mate.progress.infrastructure

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.dao.DataIntegrityViolationException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

class ProgressRepositoryImplTest {

    private val jpaRepository = mock<LessonProgressJpaRepository>()
    private val clock = Clock.fixed(Instant.parse("2026-06-04T12:00:00Z"), ZoneOffset.UTC)
    private val repository = ProgressRepositoryImpl(jpaRepository, clock)

    @Test
    fun `recordCompletion saves when record absent`() {
        val userId = UUID.randomUUID()
        val lessonId = UUID.randomUUID()
        whenever(jpaRepository.existsByUserIdAndLessonId(userId, lessonId)).thenReturn(false)
        whenever(jpaRepository.saveAndFlush(any())).thenAnswer { it.arguments[0] as LessonProgressJpa }

        repository.recordCompletion(userId, lessonId)

        verify(jpaRepository).saveAndFlush(any())
    }

    @Test
    fun `recordCompletion no-ops when record already present`() {
        val userId = UUID.randomUUID()
        val lessonId = UUID.randomUUID()
        whenever(jpaRepository.existsByUserIdAndLessonId(userId, lessonId)).thenReturn(true)

        repository.recordCompletion(userId, lessonId)

        verify(jpaRepository, never()).saveAndFlush(any())
    }

    @Test
    fun `recordCompletion swallows DataIntegrityViolationException on concurrent race`() {
        val userId = UUID.randomUUID()
        val lessonId = UUID.randomUUID()
        whenever(jpaRepository.existsByUserIdAndLessonId(userId, lessonId)).thenReturn(false, true)
        whenever(jpaRepository.saveAndFlush(any<LessonProgressJpa>())).thenThrow(DataIntegrityViolationException("unique constraint"))

        assertDoesNotThrow { repository.recordCompletion(userId, lessonId) }
    }

    @Test
    fun `countCompletedInTrack delegates to jpa`() {
        val userId = UUID.randomUUID()
        val trackId = UUID.randomUUID()
        whenever(jpaRepository.countCompletedInTrack(userId, trackId)).thenReturn(3)

        val result = repository.countCompletedInTrack(userId, trackId)

        verify(jpaRepository).countCompletedInTrack(userId, trackId)
        assert(result == 3)
    }

    @Test
    fun `completionInstants delegates to findAllByUserId and maps to instants`() {
        val userId = UUID.randomUUID()
        val instant1 = Instant.parse("2026-06-01T10:00:00Z")
        val instant2 = Instant.parse("2026-06-02T11:00:00Z")
        val jpa1 = LessonProgressJpa(UUID.randomUUID(), userId, UUID.randomUUID(), instant1)
        val jpa2 = LessonProgressJpa(UUID.randomUUID(), userId, UUID.randomUUID(), instant2)
        whenever(jpaRepository.findAllByUserId(userId)).thenReturn(listOf(jpa1, jpa2))

        val result = repository.completionInstants(userId)

        verify(jpaRepository).findAllByUserId(userId)
        assert(result == listOf(instant1, instant2))
    }

    @Test
    fun `completedLessonsByTrackIds returns empty map and skips query for empty input`() {
        val userId = UUID.randomUUID()

        val result = repository.completedLessonsByTrackIds(userId, emptyList())

        assertEquals(emptyMap<UUID, Int>(), result)
        verify(jpaRepository, never()).countCompletedByTrackIds(any(), any())
    }

    @Test
    fun `completedLessonsByTrackIds maps projections to counts keyed by trackId`() {
        val userId = UUID.randomUUID()
        val trackId1 = UUID.randomUUID()
        val trackId2 = UUID.randomUUID()
        whenever(jpaRepository.countCompletedByTrackIds(userId, listOf(trackId1, trackId2))).thenReturn(
            listOf(lessonProgressTrackCount(trackId1, 2), lessonProgressTrackCount(trackId2, 5))
        )

        val result = repository.completedLessonsByTrackIds(userId, listOf(trackId1, trackId2))

        verify(jpaRepository).countCompletedByTrackIds(userId, listOf(trackId1, trackId2))
        assertEquals(mapOf(trackId1 to 2, trackId2 to 5), result)
    }

    private fun lessonProgressTrackCount(trackId: UUID, count: Long): LessonProgressTrackCount =
        object : LessonProgressTrackCount {
            override val trackId: UUID = trackId
            override val count: Long = count
        }
}
