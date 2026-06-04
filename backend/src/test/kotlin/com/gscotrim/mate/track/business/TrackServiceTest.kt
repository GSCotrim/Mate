package com.gscotrim.mate.track.business

import com.gscotrim.mate.lesson.model.Lesson
import com.gscotrim.mate.lesson.repository.LessonRepository
import com.gscotrim.mate.shared.exceptions.SubjectNotFoundException
import com.gscotrim.mate.shared.exceptions.TrackNotFoundException
import com.gscotrim.mate.subject.repository.SubjectRepository
import com.gscotrim.mate.track.model.Track
import com.gscotrim.mate.track.repository.TrackRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.util.UUID

class TrackServiceTest {

    private val subjectRepository = mock<SubjectRepository>()
    private val trackRepository = mock<TrackRepository>()
    private val lessonRepository = mock<LessonRepository>()
    private val service = TrackService(subjectRepository, trackRepository, lessonRepository)

    @Test
    fun `listTracks returns ordered tracks when subject exists`() {
        val subjectId = UUID.randomUUID()
        val tracks = listOf(
            Track(UUID.randomUUID(), subjectId, "Intro", "Basics", 1),
            Track(UUID.randomUUID(), subjectId, "Advanced", null, 2),
        )
        whenever(subjectRepository.existsById(subjectId)).thenReturn(true)
        whenever(trackRepository.findBySubjectOrdered(subjectId)).thenReturn(tracks)

        val result = service.listTracks(subjectId)

        assertEquals(tracks, result)
    }

    @Test
    fun `listTracks throws SubjectNotFoundException when subject does not exist`() {
        val subjectId = UUID.randomUUID()
        whenever(subjectRepository.existsById(subjectId)).thenReturn(false)

        val ex = assertThrows<SubjectNotFoundException> {
            service.listTracks(subjectId)
        }

        assertEquals("Subject not found: $subjectId", ex.message)
    }

    @Test
    fun `listTracks returns empty list when subject has no tracks`() {
        val subjectId = UUID.randomUUID()
        whenever(subjectRepository.existsById(subjectId)).thenReturn(true)
        whenever(trackRepository.findBySubjectOrdered(subjectId)).thenReturn(emptyList())

        val result = service.listTracks(subjectId)

        assertEquals(emptyList<Track>(), result)
    }

    @Test
    fun `getTrack returns track and ordered lessons when track exists`() {
        val subjectId = UUID.randomUUID()
        val trackId = UUID.randomUUID()
        val track = Track(id = trackId, subjectId = subjectId, title = "Algebra", description = "Equations", orderIndex = 1)
        val lessons = listOf(
            Lesson(UUID.randomUUID(), trackId, "Intro", "Basics", 1),
            Lesson(UUID.randomUUID(), trackId, "Advanced", null, 2),
        )
        whenever(trackRepository.findById(trackId)).thenReturn(track)
        whenever(lessonRepository.findSummariesByTrackOrdered(trackId)).thenReturn(lessons)

        val (resultTrack, resultLessons) = service.getTrack(trackId)

        assertEquals(track, resultTrack)
        assertEquals(lessons, resultLessons)
    }

    @Test
    fun `getTrack throws TrackNotFoundException when track does not exist`() {
        val trackId = UUID.randomUUID()
        whenever(trackRepository.findById(trackId)).thenReturn(null)

        val ex = assertThrows<TrackNotFoundException> {
            service.getTrack(trackId)
        }

        assertEquals("Track not found: $trackId", ex.message)
    }

    @Test
    fun `getTrack returns empty lessons list when track exists but has no lessons`() {
        val subjectId = UUID.randomUUID()
        val trackId = UUID.randomUUID()
        val track = Track(id = trackId, subjectId = subjectId, title = "Algebra", description = null, orderIndex = 1)
        whenever(trackRepository.findById(trackId)).thenReturn(track)
        whenever(lessonRepository.findSummariesByTrackOrdered(trackId)).thenReturn(emptyList())

        val (resultTrack, resultLessons) = service.getTrack(trackId)

        assertEquals(track, resultTrack)
        assertEquals(emptyList<Lesson>(), resultLessons)
    }
}
