package com.gscotrim.mate.subject.infrastructure

import com.gscotrim.mate.subject.model.Subject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.UUID

class SubjectRepositoryImplTest {

    private val subjectJpaRepository = mock<SubjectJpaRepository>()
    private val repository = SubjectRepositoryImpl(subjectJpaRepository)

    @Test
    fun `findAllOrdered delegates to findAllByOrderByOrderIndexAsc and maps entities to domain`() {
        val id1 = UUID.randomUUID()
        val id2 = UUID.randomUUID()
        val jpa1 = SubjectJpa(id = id1, name = "Maths", description = "All about numbers", orderIndex = 1)
        val jpa2 = SubjectJpa(id = id2, name = "Science", description = null, orderIndex = 2)
        whenever(subjectJpaRepository.findAllByOrderByOrderIndexAsc()).thenReturn(listOf(jpa1, jpa2))

        val result = repository.findAllOrdered()

        verify(subjectJpaRepository).findAllByOrderByOrderIndexAsc()
        assertEquals(2, result.size)
        assertEquals(Subject(id = id1, name = "Maths", description = "All about numbers", orderIndex = 1), result[0])
        assertEquals(Subject(id = id2, name = "Science", description = null, orderIndex = 2), result[1])
    }

    @Test
    fun `findAllOrdered returns empty list when no subjects exist`() {
        whenever(subjectJpaRepository.findAllByOrderByOrderIndexAsc()).thenReturn(emptyList())

        val result = repository.findAllOrdered()

        assertEquals(emptyList<Subject>(), result)
    }

    @Test
    fun `findAllOrdered preserves order returned by JpaRepository`() {
        val id1 = UUID.randomUUID()
        val id2 = UUID.randomUUID()
        val id3 = UUID.randomUUID()
        val jpa1 = SubjectJpa(id = id1, name = "A", description = null, orderIndex = 10)
        val jpa2 = SubjectJpa(id = id2, name = "B", description = "desc", orderIndex = 20)
        val jpa3 = SubjectJpa(id = id3, name = "C", description = null, orderIndex = 30)
        whenever(subjectJpaRepository.findAllByOrderByOrderIndexAsc()).thenReturn(listOf(jpa1, jpa2, jpa3))

        val result = repository.findAllOrdered()

        assertEquals(listOf(id1, id2, id3), result.map { it.id })
    }

    @Test
    fun `existsById delegates to JpaRepository and returns true when subject exists`() {
        val id = UUID.randomUUID()
        whenever(subjectJpaRepository.existsById(id)).thenReturn(true)

        val result = repository.existsById(id)

        verify(subjectJpaRepository).existsById(id)
        assertTrue(result)
    }

    @Test
    fun `existsById delegates to JpaRepository and returns false when subject does not exist`() {
        val id = UUID.randomUUID()
        whenever(subjectJpaRepository.existsById(id)).thenReturn(false)

        val result = repository.existsById(id)

        verify(subjectJpaRepository).existsById(id)
        assertFalse(result)
    }
}
