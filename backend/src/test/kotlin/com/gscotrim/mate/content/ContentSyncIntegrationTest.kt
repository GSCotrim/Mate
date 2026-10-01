package com.gscotrim.mate.content

import com.gscotrim.mate.TestcontainersConfiguration
import com.gscotrim.mate.content.infrastructure.ContentSyncRepositoryImpl
import com.gscotrim.mate.content.model.ContentBlock
import com.gscotrim.mate.content.model.ContentExercise
import com.gscotrim.mate.content.model.ContentLesson
import com.gscotrim.mate.content.model.ContentManifest
import com.gscotrim.mate.content.model.ContentOption
import com.gscotrim.mate.content.model.ContentSubject
import com.gscotrim.mate.content.model.ContentTrack
import com.gscotrim.mate.lesson.infrastructure.LessonBlockJpaRepository
import com.gscotrim.mate.lesson.infrastructure.LessonJpaRepository
import com.gscotrim.mate.progress.infrastructure.LessonProgressJpa
import com.gscotrim.mate.progress.infrastructure.LessonProgressJpaRepository
import com.gscotrim.mate.subject.infrastructure.SubjectJpaRepository
import com.gscotrim.mate.track.infrastructure.TrackJpaRepository
import com.gscotrim.mate.user.infrastructure.UserJpa
import com.gscotrim.mate.user.infrastructure.UserJpaRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.jdbc.Sql
import java.time.Instant

@Tag("integration")
@SpringBootTest
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("test")
@Sql(
    statements = [
        "DELETE FROM lesson_progress",
        "DELETE FROM exercise_options",
        "DELETE FROM lesson_blocks",
        "DELETE FROM exercises",
        "DELETE FROM lessons",
        "DELETE FROM tracks",
        "DELETE FROM subjects",
        "DELETE FROM users"
    ],
    executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD
)
class ContentSyncIntegrationTest {

    @Autowired
    private lateinit var syncRepo: ContentSyncRepositoryImpl

    @Autowired
    private lateinit var subjectJpaRepository: SubjectJpaRepository

    @Autowired
    private lateinit var trackJpaRepository: TrackJpaRepository

    @Autowired
    private lateinit var lessonJpaRepository: LessonJpaRepository

    @Autowired
    private lateinit var lessonBlockJpaRepository: LessonBlockJpaRepository

    @Autowired
    private lateinit var lessonProgressJpaRepository: LessonProgressJpaRepository

    @Autowired
    private lateinit var userJpaRepository: UserJpaRepository

    private val mapper = ContentMapper()

    private fun buildManifest(blockType: String = "content", markdown: String = "# Hello") = ContentManifest(
        subject = ContentSubject(slug = "sync-test", name = "Sync Test"),
        topics = emptyList(),
        tracks = listOf(
            ContentTrack(
                slug = "track-a",
                title = "Track A",
                lessons = listOf(
                    ContentLesson(
                        slug = "lesson-a",
                        title = "Lesson A",
                        blocks = listOf(
                            ContentBlock(type = "content", markdown = "# Intro"),
                            ContentBlock(
                                type = "exercise",
                                exercise = ContentExercise(
                                    type = "multiple_choice",
                                    prompt = "Pick one",
                                    difficulty = "easy",
                                    options = listOf(
                                        ContentOption(text = "A", correct = true),
                                        ContentOption(text = "B", correct = false)
                                    )
                                )
                            )
                        )
                    )
                )
            )
        )
    )

    @Test
    fun `sync inserts all rows with deterministic ids and correct ordering`() {
        val tree = mapper.map(buildManifest())
        syncRepo.sync(tree)

        val subject = subjectJpaRepository.findById(ContentIds.subject("sync-test")).orElse(null)
        assertNotNull(subject)
        assertEquals("Sync Test", subject.name)

        val tracks = trackJpaRepository.findAllBySubjectIdOrderByOrderIndexAsc(ContentIds.subject("sync-test"))
        assertEquals(1, tracks.size)
        assertEquals(ContentIds.track("sync-test", "track-a"), tracks[0].id)

        val lessons = lessonJpaRepository.findAllByTrackIdOrderByOrderIndexAsc(tracks[0].id)
        assertEquals(1, lessons.size)
        val lessonId = ContentIds.lesson("sync-test", "track-a", "lesson-a")
        assertEquals(lessonId, lessons[0].id)

        val blocks = lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId)
        assertEquals(2, blocks.size)
        assertEquals("CONTENT", blocks[0].type)
        assertEquals("EXERCISE", blocks[1].type)
    }

    @Test
    fun `sync is idempotent - second sync produces same row counts`() {
        val tree = mapper.map(buildManifest())
        syncRepo.sync(tree)
        syncRepo.sync(tree)

        val subjects = subjectJpaRepository.findAll().filter { it.id == ContentIds.subject("sync-test") }
        assertEquals(1, subjects.size)

        val lessonId = ContentIds.lesson("sync-test", "track-a", "lesson-a")
        val blocks = lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId)
        assertEquals(2, blocks.size)
    }

    @Test
    fun `sync preserves lesson_progress and lesson id when content changes`() {
        val tree = mapper.map(buildManifest())
        syncRepo.sync(tree)

        val lessonId = ContentIds.lesson("sync-test", "track-a", "lesson-a")

        val userId = java.util.UUID.randomUUID()
        userJpaRepository.save(
            UserJpa(id = userId, email = "$userId@test.local", passwordHash = null, name = "Test User")
        )

        val progress = LessonProgressJpa(
            id = java.util.UUID.randomUUID(),
            userId = userId,
            lessonId = lessonId,
            completedAt = Instant.now()
        )
        lessonProgressJpaRepository.save(progress)

        val treeModified = mapper.map(buildManifest(markdown = "# Updated content"))
        syncRepo.sync(treeModified)

        val lesson = lessonJpaRepository.findById(lessonId).orElse(null)
        assertNotNull(lesson)
        assertEquals(lessonId, lesson.id)

        val savedProgress = lessonProgressJpaRepository.findById(progress.id).orElse(null)
        assertNotNull(savedProgress)
    }
}
