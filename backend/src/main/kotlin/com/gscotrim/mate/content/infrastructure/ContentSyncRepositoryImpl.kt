package com.gscotrim.mate.content.infrastructure

import com.gscotrim.mate.content.ContentTree
import com.gscotrim.mate.content.repository.ContentSyncRepository
import com.gscotrim.mate.lesson.infrastructure.ExerciseJpa
import com.gscotrim.mate.lesson.infrastructure.ExerciseJpaRepository
import com.gscotrim.mate.lesson.infrastructure.ExerciseOptionJpa
import com.gscotrim.mate.lesson.infrastructure.ExerciseOptionJpaRepository
import com.gscotrim.mate.lesson.infrastructure.LessonBlockJpa
import com.gscotrim.mate.lesson.infrastructure.LessonBlockJpaRepository
import com.gscotrim.mate.lesson.infrastructure.LessonJpaRepository
import com.gscotrim.mate.subject.infrastructure.SubjectJpaRepository
import com.gscotrim.mate.topic.infrastructure.TopicJpaRepository
import com.gscotrim.mate.track.infrastructure.TrackJpaRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Repository
@Transactional
class ContentSyncRepositoryImpl(
    private val subjectJpaRepository: SubjectJpaRepository,
    private val topicJpaRepository: TopicJpaRepository,
    private val trackJpaRepository: TrackJpaRepository,
    private val lessonJpaRepository: LessonJpaRepository,
    private val lessonBlockJpaRepository: LessonBlockJpaRepository,
    private val exerciseJpaRepository: ExerciseJpaRepository,
    private val exerciseOptionJpaRepository: ExerciseOptionJpaRepository
) : ContentSyncRepository {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun sync(tree: ContentTree) {
        subjectJpaRepository.save(tree.subject)
        topicJpaRepository.saveAll(tree.topics)
        trackJpaRepository.saveAll(tree.tracks)
        lessonJpaRepository.saveAll(tree.lessons)

        val lessonIds = tree.lessons.map { it.id }.toSet()

        val blocksByLessonId = tree.blocks
            .sortedBy { it.orderIndex }
            .groupBy { it.lessonId }

        val exerciseById = tree.exercises.associateBy { it.id }

        val optionsByExerciseId = tree.options
            .sortedBy { it.orderIndex }
            .groupBy { it.exerciseId }

        for (lesson in tree.lessons) {
            replaceContent(lesson.id, blocksByLessonId, exerciseById, optionsByExerciseId)
        }

        warnOrphans(tree.subject.id, lessonIds, tree.tracks.map { it.id }.toSet())
    }

    private fun replaceContent(
        lessonId: UUID,
        blocksByLessonId: Map<UUID, List<LessonBlockJpa>>,
        exerciseById: Map<UUID, ExerciseJpa>,
        optionsByExerciseId: Map<UUID, List<ExerciseOptionJpa>>
    ) {
        val existingBlocks = lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId)
        val oldExerciseIds = existingBlocks.mapNotNull { it.exerciseId }

        if (oldExerciseIds.isNotEmpty()) {
            exerciseOptionJpaRepository.deleteByExerciseIdIn(oldExerciseIds)
        }
        lessonBlockJpaRepository.deleteByLessonId(lessonId)
        if (oldExerciseIds.isNotEmpty()) {
            exerciseJpaRepository.deleteAllById(oldExerciseIds)
        }

        val lessonBlocks = blocksByLessonId[lessonId] ?: emptyList()
        val lessonExerciseIds = lessonBlocks.mapNotNull { it.exerciseId }.toSet()
        val lessonExercises = lessonExerciseIds.mapNotNull { exerciseById[it] }
        val lessonOptions = lessonExerciseIds.flatMap { optionsByExerciseId[it] ?: emptyList() }

        exerciseJpaRepository.saveAll(lessonExercises)
        exerciseOptionJpaRepository.saveAll(lessonOptions)
        lessonBlockJpaRepository.saveAll(lessonBlocks)
    }

    private fun warnOrphans(subjectId: UUID, treeLessonIds: Set<UUID>, treeTrackIds: Set<UUID>) {
        val dbTracks = trackJpaRepository.findAllBySubjectIdOrderByOrderIndexAsc(subjectId)
        for (dbTrack in dbTracks) {
            if (dbTrack.id !in treeTrackIds) {
                log.warn("Track {} (id={}) exists in DB but is absent from the content file — not deleted (manual cleanup required)", dbTrack.title, dbTrack.id)
            }
            val dbLessons = lessonJpaRepository.findAllByTrackIdOrderByOrderIndexAsc(dbTrack.id)
            for (dbLesson in dbLessons) {
                if (dbLesson.id !in treeLessonIds) {
                    log.warn("Lesson {} (id={}) exists in DB but is absent from the content file — not deleted (manual cleanup required)", dbLesson.title, dbLesson.id)
                }
            }
        }
    }
}
