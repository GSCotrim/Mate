package com.gscotrim.mate.track.infrastructure

import com.gscotrim.mate.track.model.Track
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.Optional
import java.util.UUID

class TrackRepositoryImplTest {

    private val trackJpaRepository = mock<TrackJpaRepository>()
    private val repository = TrackRepositoryImpl(trackJpaRepository)

    @Test
    fun `findBySubjectOrdered delegates to findAllBySubjectIdOrderByOrderIndexAsc and maps entities to domain`() {
        val subjectId = UUID.randomUUID()
        val id1 = UUID.randomUUID()
        val id2 = UUID.randomUUID()
        val jpa1 = TrackJpa(id = id1, subjectId = subjectId, title = "Intro", description = "Basics", orderIndex = 1)
        val jpa2 = TrackJpa(id = id2, subjectId = subjectId, title = "Advanced", description = null, orderIndex = 2)
        whenever(trackJpaRepository.findAllBySubjectIdOrderByOrderIndexAsc(subjectId)).thenReturn(listOf(jpa1, jpa2))

        val result = repository.findBySubjectOrdered(subjectId)

        verify(trackJpaRepository).findAllBySubjectIdOrderByOrderIndexAsc(subjectId)
        assertEquals(2, result.size)
        assertEquals(Track(id = id1, subjectId = subjectId, title = "Intro", description = "Basics", orderIndex = 1), result[0])
        assertEquals(Track(id = id2, subjectId = subjectId, title = "Advanced", description = null, orderIndex = 2), result[1])
    }

    @Test
    fun `findBySubjectOrdered returns empty list when no tracks exist for subject`() {
        val subjectId = UUID.randomUUID()
        whenever(trackJpaRepository.findAllBySubjectIdOrderByOrderIndexAsc(subjectId)).thenReturn(emptyList())

        val result = repository.findBySubjectOrdered(subjectId)

        assertEquals(emptyList<Track>(), result)
    }

    @Test
    fun `findById returns Track when JpaRepository finds entity`() {
        val subjectId = UUID.randomUUID()
        val trackId = UUID.randomUUID()
        val jpa = TrackJpa(id = trackId, subjectId = subjectId, title = "Algebra", description = "Equations", orderIndex = 1)
        whenever(trackJpaRepository.findById(trackId)).thenReturn(Optional.of(jpa))

        val result = repository.findById(trackId)

        verify(trackJpaRepository).findById(trackId)
        assertEquals(Track(id = trackId, subjectId = subjectId, title = "Algebra", description = "Equations", orderIndex = 1), result)
    }

    @Test
    fun `findById returns null when JpaRepository finds nothing`() {
        val trackId = UUID.randomUUID()
        whenever(trackJpaRepository.findById(trackId)).thenReturn(Optional.empty())

        val result = repository.findById(trackId)

        assertNull(result)
    }

    @Test
    fun `findBySubjectOrdered preserves order returned by JpaRepository`() {
        val subjectId = UUID.randomUUID()
        val id1 = UUID.randomUUID()
        val id2 = UUID.randomUUID()
        val id3 = UUID.randomUUID()
        val jpa1 = TrackJpa(id = id1, subjectId = subjectId, title = "A", description = null, orderIndex = 10)
        val jpa2 = TrackJpa(id = id2, subjectId = subjectId, title = "B", description = "desc", orderIndex = 20)
        val jpa3 = TrackJpa(id = id3, subjectId = subjectId, title = "C", description = null, orderIndex = 30)
        whenever(trackJpaRepository.findAllBySubjectIdOrderByOrderIndexAsc(subjectId)).thenReturn(listOf(jpa1, jpa2, jpa3))

        val result = repository.findBySubjectOrdered(subjectId)

        assertEquals(listOf(id1, id2, id3), result.map { it.id })
    }

    @Test
    fun `existsById returns true when JpaRepository finds entity`() {
        val trackId = UUID.randomUUID()
        whenever(trackJpaRepository.existsById(trackId)).thenReturn(true)

        val result = repository.existsById(trackId)

        verify(trackJpaRepository).existsById(trackId)
        assertEquals(true, result)
    }

    @Test
    fun `existsById returns false when JpaRepository finds nothing`() {
        val trackId = UUID.randomUUID()
        whenever(trackJpaRepository.existsById(trackId)).thenReturn(false)

        val result = repository.existsById(trackId)

        assertEquals(false, result)
    }

    @Test
    fun `findAllOrdered delegates to findAllByOrderBySubjectIdAscOrderIndexAsc and maps entities to domain`() {
        val subjectId1 = UUID.randomUUID()
        val subjectId2 = UUID.randomUUID()
        val id1 = UUID.randomUUID()
        val id2 = UUID.randomUUID()
        val jpa1 = TrackJpa(id = id1, subjectId = subjectId1, title = "Algebra", description = "Equations", orderIndex = 1)
        val jpa2 = TrackJpa(id = id2, subjectId = subjectId2, title = "Mechanics", description = null, orderIndex = 1)
        whenever(trackJpaRepository.findAllByOrderBySubjectIdAscOrderIndexAsc()).thenReturn(listOf(jpa1, jpa2))

        val result = repository.findAllOrdered()

        verify(trackJpaRepository).findAllByOrderBySubjectIdAscOrderIndexAsc()
        assertEquals(2, result.size)
        assertEquals(Track(id = id1, subjectId = subjectId1, title = "Algebra", description = "Equations", orderIndex = 1), result[0])
        assertEquals(Track(id = id2, subjectId = subjectId2, title = "Mechanics", description = null, orderIndex = 1), result[1])
    }

    @Test
    fun `findAllOrdered returns empty list when no tracks exist`() {
        whenever(trackJpaRepository.findAllByOrderBySubjectIdAscOrderIndexAsc()).thenReturn(emptyList())

        val result = repository.findAllOrdered()

        assertEquals(emptyList<Track>(), result)
    }
}
