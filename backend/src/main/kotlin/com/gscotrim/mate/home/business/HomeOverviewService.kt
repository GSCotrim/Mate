package com.gscotrim.mate.home.business

import com.gscotrim.mate.home.model.dto.HomeOverviewResponse
import com.gscotrim.mate.home.model.dto.ResumeTargetResponse
import com.gscotrim.mate.home.model.dto.SubjectOverviewResponse
import com.gscotrim.mate.lesson.repository.LessonRepository
import com.gscotrim.mate.progress.repository.LessonPositionRepository
import com.gscotrim.mate.progress.repository.ProgressRepository
import com.gscotrim.mate.subject.model.Subject
import com.gscotrim.mate.subject.repository.SubjectRepository
import com.gscotrim.mate.track.model.Track
import com.gscotrim.mate.track.repository.TrackRepository
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class HomeOverviewService(
    private val subjectRepository: SubjectRepository,
    private val trackRepository: TrackRepository,
    private val lessonRepository: LessonRepository,
    private val progressRepository: ProgressRepository,
    private val lessonPositionRepository: LessonPositionRepository
) {

    fun getOverview(userId: UUID): HomeOverviewResponse {
        val subjects = subjectRepository.findAllOrdered()
        val allTracks = trackRepository.findAllOrdered()
        val tracksBySubjectId = allTracks.groupBy { it.subjectId }

        val firstTrackBySubjectId = subjects.associate { subject ->
            subject.id to tracksBySubjectId[subject.id]?.minByOrNull { it.orderIndex }
        }

        val firstTrackIds = firstTrackBySubjectId.values.filterNotNull().map { it.id }
        val totalLessonsMap = lessonRepository.totalLessonsByTrackIds(firstTrackIds)
        val completedLessonsMap = progressRepository.completedLessonsByTrackIds(userId, firstTrackIds)

        val subjectResponses = subjects.map { subject ->
            val subjectTracks = tracksBySubjectId[subject.id] ?: emptyList()
            val firstTrack = firstTrackBySubjectId[subject.id]
            val total = firstTrack?.let { totalLessonsMap[it.id] } ?: 0
            val completed = firstTrack?.let { completedLessonsMap[it.id] } ?: 0
            SubjectOverviewResponse(
                id = subject.id,
                name = subject.name,
                description = subject.description,
                trackCount = subjectTracks.size,
                completedLessons = completed,
                totalLessons = total
            )
        }

        val resumeTarget = findResumeTarget(
            subjects = subjects,
            firstTrackBySubjectId = firstTrackBySubjectId,
            totalLessonsMap = totalLessonsMap,
            completedLessonsMap = completedLessonsMap,
            userId = userId
        )

        return HomeOverviewResponse(subjects = subjectResponses, resumeTarget = resumeTarget)
    }

    private fun findResumeTarget(
        subjects: List<Subject>,
        firstTrackBySubjectId: Map<UUID, Track?>,
        totalLessonsMap: Map<UUID, Int>,
        completedLessonsMap: Map<UUID, Int>,
        userId: UUID
    ): ResumeTargetResponse? {
        resolveLatestPosition(userId, subjects)?.let { return it }
        for (subject in subjects) {
            val firstTrack = firstTrackBySubjectId[subject.id] ?: continue
            val total = totalLessonsMap[firstTrack.id] ?: 0
            val completed = completedLessonsMap[firstTrack.id] ?: 0
            if (completed <= 0 || completed >= total) continue
            val lessons = lessonRepository.findSummariesByTrackOrdered(firstTrack.id)
            if (completed >= lessons.size) continue
            val resumeLesson = lessons[completed]
            return ResumeTargetResponse(
                subjectName = subject.name,
                trackTitle = firstTrack.title,
                lessonId = resumeLesson.id,
                lessonTitle = resumeLesson.title,
                completedLessons = completed,
                totalLessons = total
            )
        }
        return null
    }

    private fun resolveLatestPosition(userId: UUID, subjects: List<Subject>): ResumeTargetResponse? {
        val lessonId = lessonPositionRepository.findMostRecentLessonId(userId) ?: return null
        if (progressRepository.isCompleted(userId, lessonId)) return null
        val lesson = lessonRepository.findSummaryById(lessonId) ?: return null
        val track = trackRepository.findById(lesson.trackId) ?: return null
        val subject = subjects.firstOrNull { it.id == track.subjectId } ?: return null
        return ResumeTargetResponse(
            subjectName = subject.name,
            trackTitle = track.title,
            lessonId = lesson.id,
            lessonTitle = lesson.title,
            completedLessons = progressRepository.countCompletedInTrack(userId, track.id),
            totalLessons = lessonRepository.countByTrackId(track.id)
        )
    }
}
