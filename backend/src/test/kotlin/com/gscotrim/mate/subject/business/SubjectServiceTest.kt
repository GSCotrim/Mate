package com.gscotrim.mate.subject.business

import com.gscotrim.mate.subject.model.Subject
import com.gscotrim.mate.subject.repository.SubjectRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.util.UUID

class SubjectServiceTest {

    private val subjectRepository = mock<SubjectRepository>()
    private val service = SubjectService(subjectRepository)

    @Test
    fun `listSubjects delegates to repository and returns the mapped list`() {
        val subjects = listOf(
            Subject(UUID.randomUUID(), "Maths", "Numbers and stuff", 1),
            Subject(UUID.randomUUID(), "Science", null, 2),
        )
        whenever(subjectRepository.findAllOrdered()).thenReturn(subjects)

        val result = service.listSubjects()

        assertEquals(subjects, result)
    }

    @Test
    fun `listSubjects returns empty list when repository returns nothing`() {
        whenever(subjectRepository.findAllOrdered()).thenReturn(emptyList())

        val result = service.listSubjects()

        assertEquals(emptyList<Subject>(), result)
    }
}
