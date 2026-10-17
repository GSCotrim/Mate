package com.gscotrim.mate.home.business

import com.gscotrim.mate.lesson.model.Lesson
import com.gscotrim.mate.lesson.repository.LessonRepository
import com.gscotrim.mate.progress.repository.LessonPositionRepository
import com.gscotrim.mate.progress.repository.ProgressRepository
import com.gscotrim.mate.subject.model.Subject
import com.gscotrim.mate.subject.repository.SubjectRepository
import com.gscotrim.mate.track.model.Track
import com.gscotrim.mate.track.repository.TrackRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.UUID

class HomeOverviewServiceTest {

    private val subjectRepository: SubjectRepository = mock()
    private val trackRepository: TrackRepository = mock()
    private val lessonRepository: LessonRepository = mock()
    private val progressRepository: ProgressRepository = mock()
    private val lessonPositionRepository: LessonPositionRepository = mock()

    private val service = HomeOverviewService(
        subjectRepository,
        trackRepository,
        lessonRepository,
        progressRepository,
        lessonPositionRepository
    )

    private val userId = UUID.randomUUID()

    private fun subject(name: String, orderIndex: Int): Subject =
        Subject(UUID.randomUUID(), name, null, orderIndex)

    private fun track(subjectId: UUID, orderIndex: Int, title: String = "Track $orderIndex"): Track =
        Track(UUID.randomUUID(), subjectId, title, null, orderIndex)

    private fun lesson(trackId: UUID, orderIndex: Int, title: String = "Lesson $orderIndex"): Lesson =
        Lesson(UUID.randomUUID(), trackId, title, null, orderIndex)

    @Test
    fun `empty subjects list returns empty response with null resumeTarget`() {
        whenever(subjectRepository.findAllOrdered()).thenReturn(emptyList())
        whenever(trackRepository.findAllOrdered()).thenReturn(emptyList())
        whenever(lessonRepository.totalLessonsByTrackIds(emptyList())).thenReturn(emptyMap())
        whenever(progressRepository.completedLessonsByTrackIds(userId, emptyList())).thenReturn(emptyMap())

        val response = service.getOverview(userId)

        assertEquals(emptyList<Any>(), response.subjects)
        assertNull(response.resumeTarget)
    }

    @Test
    fun `subject with no tracks has zero trackCount and zero progress`() {
        val subject = subject("Physics", 1)
        whenever(subjectRepository.findAllOrdered()).thenReturn(listOf(subject))
        whenever(trackRepository.findAllOrdered()).thenReturn(emptyList())
        whenever(lessonRepository.totalLessonsByTrackIds(emptyList())).thenReturn(emptyMap())
        whenever(progressRepository.completedLessonsByTrackIds(userId, emptyList())).thenReturn(emptyMap())

        val response = service.getOverview(userId)

        assertEquals(1, response.subjects.size)
        val subjectResponse = response.subjects[0]
        assertEquals(subject.id, subjectResponse.id)
        assertEquals("Physics", subjectResponse.name)
        assertEquals(0, subjectResponse.trackCount)
        assertEquals(0, subjectResponse.completedLessons)
        assertEquals(0, subjectResponse.totalLessons)
        assertNull(response.resumeTarget)
    }

    @Test
    fun `subject first track not started returns zero completed and no resumeTarget`() {
        val subject = subject("Maths", 1)
        val track = track(subject.id, 1)
        whenever(subjectRepository.findAllOrdered()).thenReturn(listOf(subject))
        whenever(trackRepository.findAllOrdered()).thenReturn(listOf(track))
        whenever(lessonRepository.totalLessonsByTrackIds(listOf(track.id))).thenReturn(mapOf(track.id to 5))
        whenever(progressRepository.completedLessonsByTrackIds(userId, listOf(track.id))).thenReturn(emptyMap())

        val response = service.getOverview(userId)

        val subjectResponse = response.subjects[0]
        assertEquals(0, subjectResponse.completedLessons)
        assertEquals(5, subjectResponse.totalLessons)
        assertNull(response.resumeTarget)
    }

    @Test
    fun `subject first track in progress returns correct progress and resumeTarget`() {
        val subject = subject("History", 1)
        val track = track(subject.id, 1, "World History")
        val lessonAtIndex2 = lesson(track.id, 2, "The Renaissance")
        val lessons = listOf(lesson(track.id, 0), lesson(track.id, 1), lessonAtIndex2, lesson(track.id, 3))
        whenever(subjectRepository.findAllOrdered()).thenReturn(listOf(subject))
        whenever(trackRepository.findAllOrdered()).thenReturn(listOf(track))
        whenever(lessonRepository.totalLessonsByTrackIds(listOf(track.id))).thenReturn(mapOf(track.id to 4))
        whenever(progressRepository.completedLessonsByTrackIds(userId, listOf(track.id))).thenReturn(mapOf(track.id to 2))
        whenever(lessonRepository.findSummariesByTrackOrdered(track.id)).thenReturn(lessons)

        val response = service.getOverview(userId)

        val subjectResponse = response.subjects[0]
        assertEquals(2, subjectResponse.completedLessons)
        assertEquals(4, subjectResponse.totalLessons)

        val resumeTarget = response.resumeTarget!!
        assertEquals(subject.name, resumeTarget.subjectName)
        assertEquals("World History", resumeTarget.trackTitle)
        assertEquals(lessonAtIndex2.id, resumeTarget.lessonId)
        assertEquals("The Renaissance", resumeTarget.lessonTitle)
        assertEquals(2, resumeTarget.completedLessons)
        assertEquals(4, resumeTarget.totalLessons)
    }

    @Test
    fun `subject first track fully completed does not produce resumeTarget`() {
        val subject = subject("Biology", 1)
        val track = track(subject.id, 1)
        whenever(subjectRepository.findAllOrdered()).thenReturn(listOf(subject))
        whenever(trackRepository.findAllOrdered()).thenReturn(listOf(track))
        whenever(lessonRepository.totalLessonsByTrackIds(listOf(track.id))).thenReturn(mapOf(track.id to 3))
        whenever(progressRepository.completedLessonsByTrackIds(userId, listOf(track.id))).thenReturn(mapOf(track.id to 3))

        val response = service.getOverview(userId)

        assertNull(response.resumeTarget)
        verify(lessonRepository, never()).findSummariesByTrackOrdered(any())
    }

    @Test
    fun `resumeTarget picks first in-progress subject by order`() {
        val subject1 = subject("Art", 1)
        val subject2 = subject("Chemistry", 2)
        val track1 = track(subject1.id, 1, "Modern Art")
        val track2 = track(subject2.id, 1, "Organic Chemistry")
        val lessons1 = listOf(lesson(track1.id, 0), lesson(track1.id, 1, "Impressionism"))
        val lessons2 = listOf(lesson(track2.id, 0), lesson(track2.id, 1))
        whenever(subjectRepository.findAllOrdered()).thenReturn(listOf(subject1, subject2))
        whenever(trackRepository.findAllOrdered()).thenReturn(listOf(track1, track2))
        whenever(lessonRepository.totalLessonsByTrackIds(listOf(track1.id, track2.id)))
            .thenReturn(mapOf(track1.id to 2, track2.id to 2))
        whenever(progressRepository.completedLessonsByTrackIds(userId, listOf(track1.id, track2.id)))
            .thenReturn(mapOf(track1.id to 1, track2.id to 1))
        whenever(lessonRepository.findSummariesByTrackOrdered(track1.id)).thenReturn(lessons1)
        whenever(lessonRepository.findSummariesByTrackOrdered(track2.id)).thenReturn(lessons2)

        val response = service.getOverview(userId)

        val resumeTarget = response.resumeTarget!!
        assertEquals(subject1.name, resumeTarget.subjectName)
        assertEquals("Modern Art", resumeTarget.trackTitle)
        assertEquals(lessons1[1].id, resumeTarget.lessonId)
        verify(lessonRepository, never()).findSummariesByTrackOrdered(track2.id)
    }

    @Test
    fun `resumeTarget reflects the most-recent lesson position when it is not completed`() {
        val subject = subject("History", 1)
        val track = track(subject.id, 1, "World History")
        val coldWar = lesson(track.id, 3, "The Cold War")
        whenever(subjectRepository.findAllOrdered()).thenReturn(listOf(subject))
        whenever(trackRepository.findAllOrdered()).thenReturn(listOf(track))
        whenever(lessonRepository.totalLessonsByTrackIds(listOf(track.id))).thenReturn(mapOf(track.id to 4))
        whenever(progressRepository.completedLessonsByTrackIds(userId, listOf(track.id))).thenReturn(mapOf(track.id to 2))
        whenever(lessonPositionRepository.findMostRecentLessonId(userId)).thenReturn(coldWar.id)
        whenever(progressRepository.isCompleted(userId, coldWar.id)).thenReturn(false)
        whenever(lessonRepository.findSummaryById(coldWar.id)).thenReturn(coldWar)
        whenever(trackRepository.findById(track.id)).thenReturn(track)
        whenever(lessonRepository.countByTrackId(track.id)).thenReturn(4)
        whenever(progressRepository.countCompletedInTrack(userId, track.id)).thenReturn(2)

        val response = service.getOverview(userId)

        val resume = response.resumeTarget!!
        assertEquals(coldWar.id, resume.lessonId)
        assertEquals("The Cold War", resume.lessonTitle)
        assertEquals("World History", resume.trackTitle)
        assertEquals(subject.name, resume.subjectName)
        assertEquals(2, resume.completedLessons)
        assertEquals(4, resume.totalLessons)
    }

    @Test
    fun `resumeTarget falls back to completion-based when the latest position lesson is completed`() {
        val subject = subject("History", 1)
        val track = track(subject.id, 1, "World History")
        val renaissance = lesson(track.id, 2, "The Renaissance")
        val lessons = listOf(lesson(track.id, 0), lesson(track.id, 1), renaissance, lesson(track.id, 3))
        whenever(subjectRepository.findAllOrdered()).thenReturn(listOf(subject))
        whenever(trackRepository.findAllOrdered()).thenReturn(listOf(track))
        whenever(lessonRepository.totalLessonsByTrackIds(listOf(track.id))).thenReturn(mapOf(track.id to 4))
        whenever(progressRepository.completedLessonsByTrackIds(userId, listOf(track.id))).thenReturn(mapOf(track.id to 2))
        whenever(lessonRepository.findSummariesByTrackOrdered(track.id)).thenReturn(lessons)
        whenever(lessonPositionRepository.findMostRecentLessonId(userId)).thenReturn(lessons[0].id)
        whenever(progressRepository.isCompleted(userId, lessons[0].id)).thenReturn(true)
        whenever(lessonRepository.findSummaryById(lessons[0].id)).thenReturn(lessons[0])
        whenever(trackRepository.findById(track.id)).thenReturn(track)
        whenever(lessonRepository.countByTrackId(track.id)).thenReturn(4)
        whenever(progressRepository.countCompletedInTrack(userId, track.id)).thenReturn(2)

        val response = service.getOverview(userId)

        val resume = response.resumeTarget!!
        assertEquals(renaissance.id, resume.lessonId)
        assertEquals("The Renaissance", resume.lessonTitle)
    }

    @Test
    fun `resumeTarget is null when no subject is in progress`() {
        val subject1 = subject("Geography", 1)
        val subject2 = subject("Music", 2)
        val track1 = track(subject1.id, 1)
        val track2 = track(subject2.id, 1)
        whenever(subjectRepository.findAllOrdered()).thenReturn(listOf(subject1, subject2))
        whenever(trackRepository.findAllOrdered()).thenReturn(listOf(track1, track2))
        whenever(lessonRepository.totalLessonsByTrackIds(listOf(track1.id, track2.id)))
            .thenReturn(mapOf(track1.id to 3, track2.id to 2))
        whenever(progressRepository.completedLessonsByTrackIds(userId, listOf(track1.id, track2.id)))
            .thenReturn(mapOf(track1.id to 3, track2.id to 0))

        val response = service.getOverview(userId)

        assertNull(response.resumeTarget)
        verify(lessonRepository, never()).findSummariesByTrackOrdered(any())
    }
}
