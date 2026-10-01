package com.gscotrim.mate.content

import com.gscotrim.mate.content.infrastructure.ContentSyncRepositoryImpl
import com.gscotrim.mate.lesson.infrastructure.ExerciseJpa
import com.gscotrim.mate.lesson.infrastructure.ExerciseJpaRepository
import com.gscotrim.mate.lesson.infrastructure.ExerciseOptionJpa
import com.gscotrim.mate.lesson.infrastructure.ExerciseOptionJpaRepository
import com.gscotrim.mate.lesson.infrastructure.LessonBlockJpa
import com.gscotrim.mate.lesson.infrastructure.LessonBlockJpaRepository
import com.gscotrim.mate.lesson.infrastructure.LessonJpa
import com.gscotrim.mate.lesson.infrastructure.LessonJpaRepository
import com.gscotrim.mate.subject.infrastructure.SubjectJpa
import com.gscotrim.mate.subject.infrastructure.SubjectJpaRepository
import com.gscotrim.mate.topic.infrastructure.TopicJpa
import com.gscotrim.mate.topic.infrastructure.TopicJpaRepository
import com.gscotrim.mate.track.infrastructure.TrackJpa
import com.gscotrim.mate.track.infrastructure.TrackJpaRepository
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.UUID

class ContentSyncRepositoryImplTest {

    private val subjectJpaRepository: SubjectJpaRepository = mock()
    private val topicJpaRepository: TopicJpaRepository = mock()
    private val trackJpaRepository: TrackJpaRepository = mock()
    private val lessonJpaRepository: LessonJpaRepository = mock()
    private val lessonBlockJpaRepository: LessonBlockJpaRepository = mock()
    private val exerciseJpaRepository: ExerciseJpaRepository = mock()
    private val exerciseOptionJpaRepository: ExerciseOptionJpaRepository = mock()

    private val impl = ContentSyncRepositoryImpl(
        subjectJpaRepository,
        topicJpaRepository,
        trackJpaRepository,
        lessonJpaRepository,
        lessonBlockJpaRepository,
        exerciseJpaRepository,
        exerciseOptionJpaRepository
    )

    private val subjectId = UUID.randomUUID()
    private val trackId = UUID.randomUUID()
    private val lessonId = UUID.randomUUID()
    private val exerciseId = UUID.randomUUID()
    private val blockId = UUID.randomUUID()
    private val optionId = UUID.randomUUID()
    private val newExerciseId = UUID.randomUUID()
    private val newBlockId = UUID.randomUUID()

    private fun buildTree(lessonId: UUID, exerciseId: UUID, blockId: UUID, optionId: UUID): ContentTree {
        val subject = SubjectJpa(id = subjectId, name = "Math", description = null, orderIndex = 0)
        val topic = TopicJpa(id = UUID.randomUUID(), subjectId = subjectId, parentId = null, name = "Algebra", orderIndex = 0, officialRef = null)
        val track = TrackJpa(id = trackId, subjectId = subjectId, title = "Track A", description = null, orderIndex = 0)
        val lesson = LessonJpa(id = lessonId, trackId = trackId, title = "Lesson 1", description = null, orderIndex = 0)
        val exercise = ExerciseJpa(
            id = exerciseId, type = "MULTIPLE_CHOICE", prompt = "Q?", difficulty = "EASY",
            topicId = null, sourceExam = null, sourceYear = null, sourceRef = null, explanation = null, correctAnswer = null
        )
        val option = ExerciseOptionJpa(id = optionId, exerciseId = exerciseId, orderIndex = 0, text = "A", isCorrect = true, feedback = null)
        val block = LessonBlockJpa(id = blockId, lessonId = lessonId, orderIndex = 0, type = "EXERCISE", contentMarkdown = null, exerciseId = exerciseId)
        return ContentTree(
            subject = subject,
            topics = listOf(topic),
            tracks = listOf(track),
            lessons = listOf(lesson),
            blocks = listOf(block),
            exercises = listOf(exercise),
            options = listOf(option)
        )
    }

    @Test
    fun `sync upserts subject topics tracks and lessons without deleting them`() {
        val existingBlock = LessonBlockJpa(
            id = UUID.randomUUID(), lessonId = lessonId, orderIndex = 0,
            type = "EXERCISE", contentMarkdown = null, exerciseId = exerciseId
        )
        whenever(subjectJpaRepository.save(any())).thenAnswer { it.arguments[0] }
        whenever(topicJpaRepository.saveAll<TopicJpa>(any())).thenAnswer { it.arguments[0] }
        whenever(trackJpaRepository.saveAll<TrackJpa>(any())).thenAnswer { it.arguments[0] }
        whenever(lessonJpaRepository.saveAll<LessonJpa>(any())).thenAnswer { it.arguments[0] }
        whenever(exerciseJpaRepository.saveAll<ExerciseJpa>(any())).thenAnswer { it.arguments[0] }
        whenever(exerciseOptionJpaRepository.saveAll<ExerciseOptionJpa>(any())).thenAnswer { it.arguments[0] }
        whenever(lessonBlockJpaRepository.saveAll<LessonBlockJpa>(any())).thenAnswer { it.arguments[0] }
        whenever(lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId)).thenReturn(listOf(existingBlock))
        whenever(trackJpaRepository.findAllBySubjectIdOrderByOrderIndexAsc(subjectId)).thenReturn(emptyList())

        val tree = buildTree(lessonId, newExerciseId, newBlockId, optionId)
        impl.sync(tree)

        verify(subjectJpaRepository).save(tree.subject)
        verify(topicJpaRepository).saveAll(tree.topics)
        verify(trackJpaRepository).saveAll(tree.tracks)
        verify(lessonJpaRepository).saveAll(tree.lessons)

        verify(subjectJpaRepository, never()).deleteAll()
        verify(subjectJpaRepository, never()).deleteAllById(any())
        verify(lessonJpaRepository, never()).deleteAll()
        verify(lessonJpaRepository, never()).deleteAllById(any())
        verify(trackJpaRepository, never()).deleteAll()
        verify(trackJpaRepository, never()).deleteAllById(any())
    }

    @Test
    fun `sync replaces per-lesson content in FK-safe order`() {
        val oldExerciseId = UUID.randomUUID()
        val existingBlock = LessonBlockJpa(
            id = UUID.randomUUID(), lessonId = lessonId, orderIndex = 0,
            type = "EXERCISE", contentMarkdown = null, exerciseId = oldExerciseId
        )
        whenever(subjectJpaRepository.save(any())).thenAnswer { it.arguments[0] }
        whenever(topicJpaRepository.saveAll<TopicJpa>(any())).thenAnswer { it.arguments[0] }
        whenever(trackJpaRepository.saveAll<TrackJpa>(any())).thenAnswer { it.arguments[0] }
        whenever(lessonJpaRepository.saveAll<LessonJpa>(any())).thenAnswer { it.arguments[0] }
        whenever(exerciseJpaRepository.saveAll<ExerciseJpa>(any())).thenAnswer { it.arguments[0] }
        whenever(exerciseOptionJpaRepository.saveAll<ExerciseOptionJpa>(any())).thenAnswer { it.arguments[0] }
        whenever(lessonBlockJpaRepository.saveAll<LessonBlockJpa>(any())).thenAnswer { it.arguments[0] }
        whenever(lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId)).thenReturn(listOf(existingBlock))
        whenever(trackJpaRepository.findAllBySubjectIdOrderByOrderIndexAsc(subjectId)).thenReturn(emptyList())

        val tree = buildTree(lessonId, newExerciseId, newBlockId, optionId)
        impl.sync(tree)

        val ordered = inOrder(exerciseOptionJpaRepository, lessonBlockJpaRepository, exerciseJpaRepository, exerciseJpaRepository, exerciseOptionJpaRepository, lessonBlockJpaRepository)
        ordered.verify(exerciseOptionJpaRepository).deleteByExerciseIdIn(listOf(oldExerciseId))
        ordered.verify(lessonBlockJpaRepository).deleteByLessonId(lessonId)
        ordered.verify(exerciseJpaRepository).deleteAllById(listOf(oldExerciseId))
        ordered.verify(exerciseJpaRepository).saveAll(tree.exercises)
        ordered.verify(exerciseOptionJpaRepository).saveAll(tree.options)
        ordered.verify(lessonBlockJpaRepository).saveAll(tree.blocks)
    }
}
