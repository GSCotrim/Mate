package com.gscotrim.mate.content.infrastructure

import com.gscotrim.mate.content.ContentTree
import com.gscotrim.mate.content.repository.ContentSyncRepository
import com.gscotrim.mate.lesson.infrastructure.ExerciseJpa
import com.gscotrim.mate.lesson.infrastructure.ExerciseOptionJpa
import com.gscotrim.mate.lesson.infrastructure.LessonBlockJpa
import com.gscotrim.mate.lesson.infrastructure.LessonBlockJpaRepository
import com.gscotrim.mate.lesson.infrastructure.LessonBlockKeyRow
import com.gscotrim.mate.lesson.infrastructure.LessonJpaRepository
import com.gscotrim.mate.subject.infrastructure.SubjectJpaRepository
import com.gscotrim.mate.topic.infrastructure.TopicJpaRepository
import com.gscotrim.mate.track.infrastructure.TrackJpaRepository
import org.slf4j.LoggerFactory
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Repository
@Transactional(propagation = Propagation.MANDATORY)
class ContentSyncRepositoryImpl(
    private val subjectJpaRepository: SubjectJpaRepository,
    private val topicJpaRepository: TopicJpaRepository,
    private val trackJpaRepository: TrackJpaRepository,
    private val lessonJpaRepository: LessonJpaRepository,
    private val lessonBlockJpaRepository: LessonBlockJpaRepository,
    private val namedParameterJdbcTemplate: NamedParameterJdbcTemplate
) : ContentSyncRepository {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun sync(tree: ContentTree) {
        val lessonIds = tree.lessons.map { it.id }
        val existingKeyRows = lessonBlockJpaRepository.findKeyRowsByLessonIdIn(lessonIds)
        val existingExerciseIds = lessonBlockJpaRepository.findExerciseIdsByLessonIdIn(lessonIds).toSet()

        subjectJpaRepository.save(tree.subject)
        topicJpaRepository.saveAll(tree.topics)
        trackJpaRepository.saveAll(tree.tracks)
        lessonJpaRepository.saveAll(tree.lessons)
        lessonJpaRepository.flush()

        upsertExercises(tree.exercises)
        upsertOptions(tree.options)
        upsertBlocks(tree.blocks)

        reconcile(tree, existingKeyRows, existingExerciseIds)
        warnOrphans(tree.subject.id, lessonIds.toSet(), tree.tracks.map { it.id }.toSet())
    }

    private fun upsertExercises(exercises: List<ExerciseJpa>) {
        if (exercises.isEmpty()) return
        val sql = """
            INSERT INTO exercises (id, type, prompt, difficulty, topic_id, source_exam, source_year, source_ref, explanation, correct_answer)
            VALUES (:id, :type, :prompt, :difficulty, :topicId, :sourceExam, :sourceYear, :sourceRef, :explanation, :correctAnswer)
            ON CONFLICT (id) DO UPDATE SET
                type = EXCLUDED.type, prompt = EXCLUDED.prompt, difficulty = EXCLUDED.difficulty,
                topic_id = EXCLUDED.topic_id, source_exam = EXCLUDED.source_exam, source_year = EXCLUDED.source_year,
                source_ref = EXCLUDED.source_ref, explanation = EXCLUDED.explanation, correct_answer = EXCLUDED.correct_answer
        """.trimIndent()
        namedParameterJdbcTemplate.batchUpdate(sql, exercises.map {
            MapSqlParameterSource()
                .addValue("id", it.id).addValue("type", it.type).addValue("prompt", it.prompt)
                .addValue("difficulty", it.difficulty).addValue("topicId", it.topicId)
                .addValue("sourceExam", it.sourceExam).addValue("sourceYear", it.sourceYear)
                .addValue("sourceRef", it.sourceRef).addValue("explanation", it.explanation)
                .addValue("correctAnswer", it.correctAnswer)
        }.toTypedArray())
    }

    private fun upsertOptions(options: List<ExerciseOptionJpa>) {
        if (options.isEmpty()) return
        val sql = """
            INSERT INTO exercise_options (id, exercise_id, order_index, text, is_correct, feedback)
            VALUES (:id, :exerciseId, :orderIndex, :text, :isCorrect, :feedback)
            ON CONFLICT (id) DO UPDATE SET
                exercise_id = EXCLUDED.exercise_id, order_index = EXCLUDED.order_index,
                text = EXCLUDED.text, is_correct = EXCLUDED.is_correct, feedback = EXCLUDED.feedback
        """.trimIndent()
        namedParameterJdbcTemplate.batchUpdate(sql, options.map {
            MapSqlParameterSource()
                .addValue("id", it.id).addValue("exerciseId", it.exerciseId).addValue("orderIndex", it.orderIndex)
                .addValue("text", it.text).addValue("isCorrect", it.isCorrect).addValue("feedback", it.feedback)
        }.toTypedArray())
    }

    private fun upsertBlocks(blocks: List<LessonBlockJpa>) {
        if (blocks.isEmpty()) return
        val sql = """
            INSERT INTO lesson_blocks
                (id, lesson_id, block_key, order_index, type, content_markdown, exercise_id, interactive_spec)
            VALUES (:id, :lessonId, :blockKey, :orderIndex, :type, :contentMarkdown, :exerciseId, :interactiveSpec)
            ON CONFLICT (lesson_id, block_key) DO UPDATE SET
                order_index = EXCLUDED.order_index, type = EXCLUDED.type,
                content_markdown = EXCLUDED.content_markdown, exercise_id = EXCLUDED.exercise_id,
                interactive_spec = EXCLUDED.interactive_spec
        """.trimIndent()
        namedParameterJdbcTemplate.batchUpdate(sql, blocks.map {
            MapSqlParameterSource()
                .addValue("id", it.id).addValue("lessonId", it.lessonId).addValue("blockKey", it.blockKey)
                .addValue("orderIndex", it.orderIndex).addValue("type", it.type)
                .addValue("contentMarkdown", it.contentMarkdown).addValue("exerciseId", it.exerciseId)
                .addValue("interactiveSpec", it.interactiveSpec)
        }.toTypedArray())
    }

    private fun reconcile(
        tree: ContentTree,
        existingKeyRows: List<LessonBlockKeyRow>,
        existingExerciseIds: Set<UUID>
    ) {
        val incomingBlockKeys = tree.blocks.map { it.lessonId to it.blockKey }.toSet()
        val staleBlockIds = existingKeyRows.filter { (it.lessonId to it.blockKey) !in incomingBlockKeys }.map { it.id }
        deleteByIds("DELETE FROM lesson_blocks WHERE id IN (:ids)", staleBlockIds)

        val incomingExerciseIds = tree.exercises.map { it.id }.toSet()
        val incomingOptionIds = tree.options.map { it.id }.toSet()
        val staleExerciseIds = (existingExerciseIds - incomingExerciseIds).toList()

        deleteByIds("DELETE FROM exercise_options WHERE exercise_id IN (:ids)", staleExerciseIds)
        deleteSurvivingStaleOptions(incomingExerciseIds, incomingOptionIds)
        deleteByIds("DELETE FROM exercises WHERE id IN (:ids)", staleExerciseIds)
    }

    private fun deleteByIds(sql: String, ids: List<UUID>) {
        if (ids.isEmpty()) return
        namedParameterJdbcTemplate.update(sql, MapSqlParameterSource("ids", ids))
    }

    private fun deleteSurvivingStaleOptions(incomingExerciseIds: Set<UUID>, incomingOptionIds: Set<UUID>) {
        if (incomingExerciseIds.isEmpty()) return
        val params = MapSqlParameterSource().addValue("exerciseIds", incomingExerciseIds)
        val sql = if (incomingOptionIds.isEmpty()) {
            "DELETE FROM exercise_options WHERE exercise_id IN (:exerciseIds)"
        } else {
            params.addValue("optionIds", incomingOptionIds)
            "DELETE FROM exercise_options WHERE exercise_id IN (:exerciseIds) AND id NOT IN (:optionIds)"
        }
        namedParameterJdbcTemplate.update(sql, params)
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
