package com.gscotrim.mate.subject.repository

import com.gscotrim.mate.subject.model.Subject
import java.util.UUID

interface SubjectRepository {
    fun findAllOrdered(): List<Subject>

    fun existsById(id: UUID): Boolean
}
