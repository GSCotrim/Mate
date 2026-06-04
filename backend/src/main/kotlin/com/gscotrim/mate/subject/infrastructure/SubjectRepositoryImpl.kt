package com.gscotrim.mate.subject.infrastructure

import com.gscotrim.mate.subject.model.Subject
import com.gscotrim.mate.subject.repository.SubjectRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class SubjectRepositoryImpl(
    private val subjectJpaRepository: SubjectJpaRepository
) : SubjectRepository {

    override fun findAllOrdered(): List<Subject> =
        subjectJpaRepository.findAllByOrderByOrderIndexAsc().map { it.toSubject() }

    override fun existsById(id: UUID): Boolean = subjectJpaRepository.existsById(id)
}
