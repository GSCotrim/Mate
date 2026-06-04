package com.gscotrim.mate.subject.infrastructure

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SubjectJpaRepository : JpaRepository<SubjectJpa, UUID> {
    fun findAllByOrderByOrderIndexAsc(): List<SubjectJpa>
}
