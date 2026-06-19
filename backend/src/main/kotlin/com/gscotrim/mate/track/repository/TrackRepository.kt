package com.gscotrim.mate.track.repository

import com.gscotrim.mate.track.model.Track
import java.util.UUID

interface TrackRepository {
    fun findBySubjectOrdered(subjectId: UUID): List<Track>

    fun findById(id: UUID): Track?

    fun existsById(id: UUID): Boolean

    fun findAllOrdered(): List<Track>
}
