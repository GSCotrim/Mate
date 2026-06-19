package com.gscotrim.mate.track.infrastructure

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface TrackJpaRepository : JpaRepository<TrackJpa, UUID> {
    fun findAllBySubjectIdOrderByOrderIndexAsc(subjectId: UUID): List<TrackJpa>

    fun findAllByOrderBySubjectIdAscOrderIndexAsc(): List<TrackJpa>
}
