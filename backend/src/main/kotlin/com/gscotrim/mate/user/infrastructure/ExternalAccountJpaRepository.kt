package com.gscotrim.mate.user.infrastructure

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface ExternalAccountJpaRepository : JpaRepository<ExternalAccountJpa, ExternalAccountJpaId> {

    fun findByProviderAndSubjectId(provider: String, subjectId: String): ExternalAccountJpa?

}