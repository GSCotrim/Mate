package com.gscotrim.mate.progress.business

import com.gscotrim.mate.lesson.repository.LessonRepository
import com.gscotrim.mate.progress.model.dto.TrackProgressResponse
import com.gscotrim.mate.progress.repository.ProgressRepository
import com.gscotrim.mate.shared.exceptions.LessonNotFoundException
import com.gscotrim.mate.shared.exceptions.TrackNotFoundException
import com.gscotrim.mate.track.repository.TrackRepository
import org.springframework.stereotype.Service
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@Service
class ProgressService(
    private val progressRepository: ProgressRepository,
    private val lessonRepository: LessonRepository,
    private val trackRepository: TrackRepository,
    private val clock: Clock
) {

    companion object {
        private val ZONE = ZoneId.of("America/Sao_Paulo")
    }

    fun complete(userId: UUID, lessonId: UUID) {
        if (!lessonRepository.existsById(lessonId)) throw LessonNotFoundException(lessonId)
        progressRepository.recordCompletion(userId, lessonId)
    }

    fun getTrackProgress(userId: UUID, trackId: UUID): TrackProgressResponse {
        if (!trackRepository.existsById(trackId)) throw TrackNotFoundException(trackId)
        val completed = progressRepository.countCompletedInTrack(userId, trackId)
        val total = lessonRepository.countByTrackId(trackId)
        return TrackProgressResponse(completed, total)
    }

    fun getStreak(userId: UUID) = StreakCalculator.compute(
        progressRepository.completionInstants(userId),
        LocalDate.now(clock.withZone(ZONE)),
        ZONE
    )
}
