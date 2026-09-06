package com.gscotrim.mate.progress.business

import com.gscotrim.mate.lesson.model.FullLesson
import com.gscotrim.mate.lesson.repository.LessonRepository
import com.gscotrim.mate.progress.model.dto.LessonPositionResponse
import com.gscotrim.mate.progress.repository.LessonPositionRepository
import com.gscotrim.mate.progress.repository.ProgressRepository
import com.gscotrim.mate.shared.exceptions.BlockNotInLessonException
import com.gscotrim.mate.shared.exceptions.LessonNotFoundException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class LessonPositionService(
    private val lessonRepository: LessonRepository,
    private val lessonPositionRepository: LessonPositionRepository,
    private val progressRepository: ProgressRepository
) {

    @Transactional
    fun recordReached(userId: UUID, lessonId: UUID, blockId: UUID) {
        val orderedBlockIds = orderedBlockIds(lessonId)
        if (blockId !in orderedBlockIds) throw BlockNotInLessonException(blockId, lessonId)
        val incomingIndex = orderedBlockIds.indexOf(blockId)

        val storedIndex = lessonPositionRepository.find(userId, lessonId)
            ?.blockId
            ?.takeIf { it in orderedBlockIds }
            ?.let { orderedBlockIds.indexOf(it) }

        if (storedIndex == null || incomingIndex > storedIndex) {
            lessonPositionRepository.upsert(userId, lessonId, blockId)
        }
    }

    @Transactional(readOnly = true)
    fun getPosition(userId: UUID, lessonId: UUID): LessonPositionResponse {
        val orderedBlockIds = orderedBlockIds(lessonId)
        val stored = lessonPositionRepository.find(userId, lessonId)
        val completed = progressRepository.isCompleted(userId, lessonId)
        return LessonPositionProjector.project(stored?.blockId, orderedBlockIds, completed)
    }

    private fun orderedBlockIds(lessonId: UUID): List<UUID> =
        lesson(lessonId).blocks.sortedBy { it.orderIndex }.map { it.id }

    private fun lesson(lessonId: UUID): FullLesson =
        lessonRepository.findFullLesson(lessonId) ?: throw LessonNotFoundException(lessonId)
}
