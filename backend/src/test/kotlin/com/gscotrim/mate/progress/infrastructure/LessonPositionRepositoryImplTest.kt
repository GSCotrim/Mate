package com.gscotrim.mate.progress.infrastructure

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.mockito.kotlin.check
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

class LessonPositionRepositoryImplTest {

    private val lessonPositionJpaRepository = mock<LessonPositionJpaRepository>()
    private val clock = Clock.fixed(Instant.parse("2026-09-02T12:00:00Z"), ZoneId.of("UTC"))
    private val repository = LessonPositionRepositoryImpl(lessonPositionJpaRepository, clock)

    @Test
    fun `find returns null when jpa returns null`() {
        val userId = UUID.randomUUID()
        val lessonId = UUID.randomUUID()
        whenever(lessonPositionJpaRepository.findByUserIdAndLessonId(userId, lessonId)).thenReturn(null)

        val result = repository.find(userId, lessonId)

        assertNull(result)
    }

    @Test
    fun `find maps entity to domain via toDomain`() {
        val userId = UUID.randomUUID()
        val lessonId = UUID.randomUUID()
        val blockId = UUID.randomUUID()
        val updatedAt = Instant.parse("2026-08-01T09:30:00Z")
        whenever(lessonPositionJpaRepository.findByUserIdAndLessonId(userId, lessonId))
            .thenReturn(LessonPositionJpa(userId, lessonId, blockId, updatedAt))

        val result = repository.find(userId, lessonId)

        assertNotNull(result)
        assertEquals(blockId, result?.blockId)
        assertEquals(updatedAt, result?.updatedAt)
    }

    @Test
    fun `upsert saves entity with clock-stamped updatedAt`() {
        val userId = UUID.randomUUID()
        val lessonId = UUID.randomUUID()
        val blockId = UUID.randomUUID()

        repository.upsert(userId, lessonId, blockId)

        verify(lessonPositionJpaRepository).save(
            check {
                assertEquals(userId, it.userId)
                assertEquals(lessonId, it.lessonId)
                assertEquals(blockId, it.blockId)
                assertEquals(Instant.now(clock), it.updatedAt)
            }
        )
    }
}
