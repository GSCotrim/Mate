package com.gscotrim.mate.track.infrastructure

import com.gscotrim.mate.track.model.Track
import com.gscotrim.mate.track.repository.TrackRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class TrackRepositoryImpl(
    private val trackJpaRepository: TrackJpaRepository
) : TrackRepository {

    override fun findBySubjectOrdered(subjectId: UUID): List<Track> =
        trackJpaRepository.findAllBySubjectIdOrderByOrderIndexAsc(subjectId).map { it.toTrack() }

    override fun findById(id: UUID): Track? =
        trackJpaRepository.findById(id).orElse(null)?.toTrack()

    override fun existsById(id: UUID): Boolean =
        trackJpaRepository.existsById(id)

    override fun findAllOrdered(): List<Track> =
        trackJpaRepository.findAllByOrderBySubjectIdAscOrderIndexAsc().map { it.toTrack() }
}
