package com.gscotrim.mate.lesson.repository

import com.gscotrim.mate.lesson.model.FullLesson
import com.gscotrim.mate.lesson.model.Lesson
import java.util.UUID

interface LessonRepository {
    fun findSummariesByTrackOrdered(trackId: UUID): List<Lesson>

    fun findSummaryById(lessonId: UUID): Lesson?

    fun findFullLesson(lessonId: UUID): FullLesson?

    fun existsById(id: UUID): Boolean

    fun countByTrackId(trackId: UUID): Int

    fun totalLessonsByTrackIds(trackIds: Collection<UUID>): Map<UUID, Int>

    fun findOrderedBlockIdsByTrack(trackId: UUID): Map<UUID, List<UUID>>
}
