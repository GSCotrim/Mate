package com.gscotrim.mate.track.controller

import com.gscotrim.mate.lesson.model.dto.LessonSummaryResponse
import com.gscotrim.mate.track.business.TrackService
import com.gscotrim.mate.track.model.dto.TrackResponse
import com.gscotrim.mate.track.model.dto.TrackSummaryResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
class TrackController(
    private val service: TrackService
) {
    companion object {
        const val TRACKS_BY_SUBJECT_PATH = "/api/v1/subjects/{subjectId}/tracks"
        const val TRACK_PATH = "/api/v1/tracks/{trackId}"
    }

    @GetMapping(TRACKS_BY_SUBJECT_PATH)
    fun listBySubject(@PathVariable subjectId: UUID): List<TrackSummaryResponse> =
        service.listTracks(subjectId).map { TrackSummaryResponse(it.id, it.title, it.description) }

    @GetMapping(TRACK_PATH)
    fun getTrack(@PathVariable trackId: UUID): TrackResponse {
        val (track, lessons) = service.getTrack(trackId)
        return TrackResponse(
            id = track.id,
            title = track.title,
            description = track.description,
            lessons = lessons.map {
                LessonSummaryResponse(
                    id = it.id,
                    title = it.title,
                    description = it.description,
                    exerciseCount = it.exerciseCount,
                    estimatedMinutes = it.estimatedMinutes
                )
            }
        )
    }
}
