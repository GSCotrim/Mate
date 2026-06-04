package com.gscotrim.mate.track.business

import com.gscotrim.mate.lesson.model.Lesson
import com.gscotrim.mate.lesson.repository.LessonRepository
import com.gscotrim.mate.shared.exceptions.SubjectNotFoundException
import com.gscotrim.mate.shared.exceptions.TrackNotFoundException
import com.gscotrim.mate.subject.repository.SubjectRepository
import com.gscotrim.mate.track.model.Track
import com.gscotrim.mate.track.repository.TrackRepository
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class TrackService(
    private val subjectRepository: SubjectRepository,
    private val trackRepository: TrackRepository,
    private val lessonRepository: LessonRepository
) {
    fun listTracks(subjectId: UUID): List<Track> {
        if (!subjectRepository.existsById(subjectId)) throw SubjectNotFoundException(subjectId)
        return trackRepository.findBySubjectOrdered(subjectId)
    }

    fun getTrack(trackId: UUID): Pair<Track, List<Lesson>> {
        val track = trackRepository.findById(trackId) ?: throw TrackNotFoundException(trackId)
        val lessons = lessonRepository.findSummariesByTrackOrdered(trackId)
        return Pair(track, lessons)
    }
}
