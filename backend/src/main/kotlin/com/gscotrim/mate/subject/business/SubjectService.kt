package com.gscotrim.mate.subject.business

import com.gscotrim.mate.subject.model.Subject
import com.gscotrim.mate.subject.repository.SubjectRepository
import org.springframework.stereotype.Service

@Service
class SubjectService(
    private val subjectRepository: SubjectRepository
) {
    fun listSubjects(): List<Subject> = subjectRepository.findAllOrdered()
}
