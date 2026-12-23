package com.gscotrim.mate.content

import com.gscotrim.mate.TestcontainersConfiguration
import com.gscotrim.mate.content.infrastructure.ContentSyncRepositoryImpl
import com.gscotrim.mate.content.model.ContentBlock
import com.gscotrim.mate.content.model.ContentExercise
import com.gscotrim.mate.content.model.ContentExercisePlaceholder
import com.gscotrim.mate.content.model.ContentLesson
import com.gscotrim.mate.content.model.ContentManifest
import com.gscotrim.mate.content.model.ContentOption
import com.gscotrim.mate.content.model.ContentSubject
import com.gscotrim.mate.content.model.ContentTrack
import com.gscotrim.mate.lesson.infrastructure.ExerciseJpaRepository
import com.gscotrim.mate.lesson.infrastructure.ExerciseOptionJpaRepository
import com.gscotrim.mate.lesson.infrastructure.InteractiveSpecJson
import com.gscotrim.mate.lesson.infrastructure.LessonBlockJpaRepository
import com.gscotrim.mate.lesson.infrastructure.LessonJpaRepository
import com.gscotrim.mate.lesson.model.BlockType
import com.gscotrim.mate.lesson.model.InteractiveSpec
import com.gscotrim.mate.lesson.model.InteractiveSpecSamples
import com.gscotrim.mate.lesson.repository.LessonRepository
import com.gscotrim.mate.progress.infrastructure.LessonPositionJpa
import com.gscotrim.mate.progress.infrastructure.LessonPositionJpaRepository
import com.gscotrim.mate.progress.infrastructure.LessonProgressJpa
import com.gscotrim.mate.progress.infrastructure.LessonProgressJpaRepository
import com.gscotrim.mate.subject.infrastructure.SubjectJpaRepository
import com.gscotrim.mate.track.infrastructure.TrackJpaRepository
import com.gscotrim.mate.user.infrastructure.UserJpa
import com.gscotrim.mate.user.infrastructure.UserJpaRepository
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.jdbc.Sql
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Tag("integration")
@SpringBootTest
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("test")
@Transactional
@Sql(
    statements = [
        "DELETE FROM lesson_position",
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
    private lateinit var lessonPositionJpaRepository: LessonPositionJpaRepository

    @Autowired
    private lateinit var exerciseJpaRepository: ExerciseJpaRepository

    @Autowired
    private lateinit var exerciseOptionJpaRepository: ExerciseOptionJpaRepository

    @Autowired
    private lateinit var userJpaRepository: UserJpaRepository

    @Autowired
    private lateinit var lessonRepository: LessonRepository

    @PersistenceContext
    private lateinit var entityManager: EntityManager

    private val mapper = ContentMapper()

    private val lessonId: UUID = ContentIds.lesson(SUBJECT_SLUG, TRACK_SLUG, LESSON_SLUG)

    private val otherLessonId: UUID = ContentIds.lesson(SUBJECT_SLUG, TRACK_SLUG, OTHER_LESSON_SLUG)

    private val lessonName: String = ContentIds.lessonName(SUBJECT_SLUG, TRACK_SLUG, LESSON_SLUG)

    @Test
    fun `sync inserts all rows with deterministic subject track and lesson ids and random block ids in order`() {
        syncRepo.sync(mapper.map(buildManifest()))

        val subject = subjectJpaRepository.findById(ContentIds.subject(SUBJECT_SLUG)).orElse(null)
        assertNotNull(subject)
        assertEquals(SUBJECT_NAME, subject.name)

        val tracks = trackJpaRepository.findAllBySubjectIdOrderByOrderIndexAsc(ContentIds.subject(SUBJECT_SLUG))
        assertEquals(1, tracks.size)
        assertEquals(ContentIds.track(SUBJECT_SLUG, TRACK_SLUG), tracks[0].id)

        val lessons = lessonJpaRepository.findAllByTrackIdOrderByOrderIndexAsc(tracks[0].id)
        assertEquals(1, lessons.size)
        assertEquals(lessonId, lessons[0].id)

        val blocks = lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId)
        assertEquals(2, blocks.size)
        assertEquals("CONTENT", blocks[0].type)
        assertEquals("EXERCISE", blocks[1].type)
    }

    @Test
    fun `sync is idempotent - second sync produces same row counts`() {
        syncRepo.sync(mapper.map(buildManifest()))
        syncRepo.sync(mapper.map(buildManifest()))

        val subjects = subjectJpaRepository.findAll().filter { it.id == ContentIds.subject(SUBJECT_SLUG) }
        assertEquals(1, subjects.size)

        val blocks = lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId)
        assertEquals(2, blocks.size)
    }

    @Test
    fun `sync preserves lesson_progress and lesson id when content changes`() {
        syncRepo.sync(mapper.map(buildManifest()))

        val userId = UUID.randomUUID()
        userJpaRepository.save(
            UserJpa(id = userId, email = "$userId@test.local", passwordHash = null, name = "Test User")
        )

        val progress = LessonProgressJpa(
            id = UUID.randomUUID(),
            userId = userId,
            lessonId = lessonId,
            completedAt = Instant.now()
        )
        lessonProgressJpaRepository.save(progress)

        syncRepo.sync(mapper.map(buildManifest(introMarkdown = "# Updated content")))

        val lesson = lessonJpaRepository.findById(lessonId).orElse(null)
        assertNotNull(lesson)
        assertEquals(lessonId, lesson.id)

        val savedProgress = lessonProgressJpaRepository.findById(progress.id).orElse(null)
        assertNotNull(savedProgress)
    }

    @Test
    fun `reorder keeps resume position pointing at the same logical block`() {
        syncRepo.sync(
            mapper.map(
                manifestOf(
                    contentBlock("intro", "# Intro"),
                    contentBlock("body", "# Body"),
                    contentBlock("outro", "# Outro")
                )
            )
        )
        flushAndClear()

        val userId = UUID.randomUUID()
        userJpaRepository.save(
            UserJpa(id = userId, email = "$userId@test.local", passwordHash = null, name = "Reorder User")
        )
        val bodyBlockId = blockIdForKey("body")
        lessonPositionJpaRepository.save(
            LessonPositionJpa(
                userId = userId,
                lessonId = lessonId,
                blockId = bodyBlockId,
                updatedAt = Instant.now()
            )
        )
        flushAndClear()

        syncRepo.sync(
            mapper.map(
                manifestOf(
                    contentBlock("outro", "# Outro"),
                    contentBlock("intro", "# Intro"),
                    contentBlock("body", "# Body")
                )
            )
        )
        flushAndClear()

        val position = lessonPositionJpaRepository.findByUserIdAndLessonId(userId, lessonId)
        assertNotNull(position)
        val pointedBlock = lessonBlockJpaRepository.findById(position!!.blockId).orElse(null)
        assertNotNull(pointedBlock)
        assertEquals("body", pointedBlock.blockKey)
        assertEquals(bodyBlockId, pointedBlock.id)
    }

    @Test
    fun `block id is preserved when identical content is re-synced`() {
        syncRepo.sync(
            mapper.map(
                manifestOf(
                    contentBlock("intro", "# Intro"),
                    contentBlock("body", "# Body")
                )
            )
        )
        flushAndClear()
        val originalBodyId = blockIdForKey("body")

        syncRepo.sync(
            mapper.map(
                manifestOf(
                    contentBlock("intro", "# Intro"),
                    contentBlock("body", "# Body")
                )
            )
        )
        flushAndClear()

        assertEquals(originalBodyId, blockIdForKey("body"))
    }

    @Test
    fun `type flip from exercise to content orphans the old exercise and options`() {
        syncRepo.sync(
            mapper.map(
                manifestOf(
                    exerciseBlock("q1", "Pick one")
                )
            )
        )
        flushAndClear()

        val exerciseId = ContentIds.exercise(
            ContentIds.lessonName(SUBJECT_SLUG, TRACK_SLUG, LESSON_SLUG),
            "q1"
        )
        assertTrue(exerciseJpaRepository.findById(exerciseId).isPresent)
        assertTrue(exerciseOptionJpaRepository.findByExerciseIdInOrderByOrderIndexAsc(listOf(exerciseId)).isNotEmpty())

        syncRepo.sync(
            mapper.map(
                manifestOf(
                    contentBlock("q1", "# Now content")
                )
            )
        )
        flushAndClear()

        val block = lessonBlockJpaRepository.findById(blockIdForKey("q1")).orElse(null)
        assertNotNull(block)
        assertEquals("CONTENT", block.type)
        assertNull(block.exerciseId)
        assertTrue(exerciseJpaRepository.findById(exerciseId).isEmpty)
        assertTrue(exerciseOptionJpaRepository.findByExerciseIdInOrderByOrderIndexAsc(listOf(exerciseId)).isEmpty())
    }

    @Test
    fun `placeholder blocks reorder and remove reconciles correctly`() {
        syncRepo.sync(
            mapper.map(
                manifestOf(
                    placeholderBlock("ph1"),
                    placeholderBlock("ph2"),
                    placeholderBlock("ph3")
                )
            )
        )
        flushAndClear()
        val ph2Id = blockIdForKey("ph2")

        syncRepo.sync(
            mapper.map(
                manifestOf(
                    placeholderBlock("ph2"),
                    placeholderBlock("ph1")
                )
            )
        )
        flushAndClear()

        val blocks = lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId)
        assertEquals(2, blocks.size)
        assertEquals(listOf("ph2", "ph1"), blocks.map { it.blockKey })
        assertTrue(blocks.all { it.type == "EXERCISE_PLACEHOLDER" })
        assertEquals(ph2Id, blocks.single { it.blockKey == "ph2" }.id)
        assertTrue(lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId).none { it.blockKey == "ph3" })
    }

    @Test
    fun `emptying a lesson reconciles its blocks but keeps the lesson row and progress`() {
        syncRepo.sync(
            mapper.map(
                manifestOf(
                    contentBlock("intro", "# Intro"),
                    contentBlock("body", "# Body")
                )
            )
        )
        flushAndClear()

        val userId = UUID.randomUUID()
        userJpaRepository.save(
            UserJpa(id = userId, email = "$userId@test.local", passwordHash = null, name = "Progress User")
        )
        val progress = LessonProgressJpa(
            id = UUID.randomUUID(),
            userId = userId,
            lessonId = lessonId,
            completedAt = Instant.now()
        )
        lessonProgressJpaRepository.save(progress)
        flushAndClear()

        syncRepo.sync(mapper.map(manifestOf()))
        flushAndClear()

        assertTrue(lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId).isEmpty())
        assertTrue(lessonJpaRepository.findById(lessonId).isPresent)
        assertTrue(lessonProgressJpaRepository.findById(progress.id).isPresent)
    }

    @Test
    fun `removing a block drops its row and pointing position while siblings survive`() {
        syncRepo.sync(
            mapper.map(
                manifestOf(
                    contentBlock("intro", "# Intro"),
                    contentBlock("body", "# Body"),
                    contentBlock("outro", "# Outro")
                )
            )
        )
        flushAndClear()

        val userId = UUID.randomUUID()
        userJpaRepository.save(
            UserJpa(id = userId, email = "$userId@test.local", passwordHash = null, name = "Remove User")
        )
        val bodyBlockId = blockIdForKey("body")
        lessonPositionJpaRepository.save(
            LessonPositionJpa(
                userId = userId,
                lessonId = lessonId,
                blockId = bodyBlockId,
                updatedAt = Instant.now()
            )
        )
        flushAndClear()

        syncRepo.sync(
            mapper.map(
                manifestOf(
                    contentBlock("intro", "# Intro"),
                    contentBlock("outro", "# Outro")
                )
            )
        )
        flushAndClear()

        val remaining = lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId)
        assertEquals(listOf("intro", "outro"), remaining.map { it.blockKey })
        assertTrue(lessonBlockJpaRepository.findById(bodyBlockId).isEmpty)
        assertNull(lessonPositionJpaRepository.findByUserIdAndLessonId(userId, lessonId))
    }

    @Test
    fun `removing an option from a surviving exercise deletes only that option row`() {
        syncRepo.sync(mapper.map(manifestOf(exerciseBlock("q1", "Pick one", optionTexts = listOf("A", "B", "C")))))
        flushAndClear()
        val exerciseId = exerciseIdForKey("q1")
        assertEquals(3, exerciseOptionJpaRepository.findByExerciseIdInOrderByOrderIndexAsc(listOf(exerciseId)).size)

        syncRepo.sync(mapper.map(manifestOf(exerciseBlock("q1", "Pick one", optionTexts = listOf("A", "B")))))
        flushAndClear()

        val options = exerciseOptionJpaRepository.findByExerciseIdInOrderByOrderIndexAsc(listOf(exerciseId))
        assertEquals(listOf("A", "B"), options.map { it.text })
        assertTrue(exerciseOptionJpaRepository.findById(ContentIds.option(lessonName, "q1", 2)).isEmpty)
    }

    @Test
    fun `changing a multiple choice exercise to written under the same key removes its options and keeps the exercise`() {
        syncRepo.sync(mapper.map(manifestOf(exerciseBlock("q1", "Pick one"))))
        flushAndClear()
        val blockId = blockIdForKey("q1")
        val exerciseId = exerciseIdForKey("q1")

        syncRepo.sync(mapper.map(manifestOf(writtenExerciseBlock("q1", "Explain"))))
        flushAndClear()

        assertEquals(blockId, blockIdForKey("q1"))
        val exercise = exerciseJpaRepository.findById(exerciseId).orElse(null)
        assertNotNull(exercise)
        assertEquals("WRITTEN", exercise.type)
        assertTrue(exerciseOptionJpaRepository.findByExerciseIdInOrderByOrderIndexAsc(listOf(exerciseId)).isEmpty())
    }

    @Test
    fun `type flip from content to exercise keeps the block id and creates the exercise and options`() {
        syncRepo.sync(mapper.map(manifestOf(contentBlock("q1", "# Was content"))))
        flushAndClear()
        val blockId = blockIdForKey("q1")

        syncRepo.sync(mapper.map(manifestOf(exerciseBlock("q1", "Pick one"))))
        flushAndClear()

        val block = lessonBlockJpaRepository.findById(blockId).orElse(null)
        assertNotNull(block)
        assertEquals("EXERCISE", block.type)
        assertNull(block.contentMarkdown)
        val exerciseId = exerciseIdForKey("q1")
        assertEquals(exerciseId, block.exerciseId)
        assertTrue(exerciseJpaRepository.findById(exerciseId).isPresent)
        assertEquals(2, exerciseOptionJpaRepository.findByExerciseIdInOrderByOrderIndexAsc(listOf(exerciseId)).size)
    }

    @Test
    fun `renaming an exercise block key replaces the block and reaps its old exercise and options`() {
        syncRepo.sync(mapper.map(manifestOf(exerciseBlock("q1", "Pick one"))))
        flushAndClear()
        val oldBlockId = blockIdForKey("q1")
        val oldExerciseId = exerciseIdForKey("q1")

        syncRepo.sync(mapper.map(manifestOf(exerciseBlock("q2", "Pick one"))))
        flushAndClear()

        assertTrue(lessonBlockJpaRepository.findById(oldBlockId).isEmpty)
        assertTrue(exerciseJpaRepository.findById(oldExerciseId).isEmpty)
        assertTrue(exerciseOptionJpaRepository.findByExerciseIdInOrderByOrderIndexAsc(listOf(oldExerciseId)).isEmpty())
        val blocks = lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId)
        assertEquals(listOf("q2"), blocks.map { it.blockKey })
        assertTrue(exerciseJpaRepository.findById(exerciseIdForKey("q2")).isPresent)
    }

    @Test
    fun `two lessons sharing a block key are reconciled independently`() {
        syncRepo.sync(
            mapper.map(
                manifestOfLessons(
                    lessonOf(LESSON_SLUG, exerciseBlock("q1", "Pick one")),
                    lessonOf(OTHER_LESSON_SLUG, exerciseBlock("q1", "Pick another"))
                )
            )
        )
        flushAndClear()

        val lessonABlock = lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId).single()
        val lessonBBlock = lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(otherLessonId).single()
        assertEquals("q1", lessonABlock.blockKey)
        assertEquals("q1", lessonBBlock.blockKey)
        assertNotEquals(lessonABlock.id, lessonBBlock.id)
        assertNotEquals(lessonABlock.exerciseId, lessonBBlock.exerciseId)

        syncRepo.sync(
            mapper.map(
                manifestOfLessons(
                    lessonOf(LESSON_SLUG, exerciseBlock("q1", "Pick one")),
                    lessonOf(OTHER_LESSON_SLUG)
                )
            )
        )
        flushAndClear()

        assertEquals(lessonABlock.id, blockIdForKey("q1"))
        assertTrue(exerciseJpaRepository.findById(lessonABlock.exerciseId!!).isPresent)
        assertTrue(lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(otherLessonId).isEmpty())
        assertTrue(exerciseJpaRepository.findById(lessonBBlock.exerciseId!!).isEmpty)
    }

    @Test
    fun `sync inserts an interactive block that reads back through the lesson repository`() {
        val spec = InteractiveSpecSamples.slopeExplorer()

        syncRepo.sync(mapper.map(manifestOf(contentBlock("intro", "# Intro"), interactiveBlock("i1", spec))))
        flushAndClear()

        val storedBlock = lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId)
            .single { it.blockKey == "i1" }
        assertEquals("INTERACTIVE", storedBlock.type)
        assertEquals(InteractiveSpecJson.encode(spec), storedBlock.interactiveSpec)
        val domainBlock = lessonRepository.findFullLesson(lessonId)!!.blocks.single { it.id == storedBlock.id }
        assertEquals(BlockType.INTERACTIVE, domainBlock.type)
        assertEquals(spec, domainBlock.interactive)
    }

    @Test
    fun `type flip from placeholder to interactive keeps the block id and stores the spec`() {
        val spec = InteractiveSpecSamples.slopeExplorer()
        syncRepo.sync(mapper.map(manifestOf(placeholderBlock("slot"))))
        flushAndClear()
        val blockId = blockIdForKey("slot")

        syncRepo.sync(mapper.map(manifestOf(interactiveBlock("slot", spec))))
        flushAndClear()

        val block = lessonBlockJpaRepository.findById(blockId).orElse(null)
        assertNotNull(block)
        assertEquals("INTERACTIVE", block.type)
        assertEquals(InteractiveSpecJson.encode(spec), block.interactiveSpec)
        assertNull(block.contentMarkdown)
        assertNull(block.exerciseId)
    }

    @Test
    fun `type flip from interactive to content keeps the block id and clears the spec`() {
        syncRepo.sync(mapper.map(manifestOf(interactiveBlock("slot", InteractiveSpecSamples.slopeExplorer()))))
        flushAndClear()
        val blockId = blockIdForKey("slot")

        syncRepo.sync(mapper.map(manifestOf(contentBlock("slot", "# Now content"))))
        flushAndClear()

        val block = lessonBlockJpaRepository.findById(blockId).orElse(null)
        assertNotNull(block)
        assertEquals("CONTENT", block.type)
        assertEquals("# Now content", block.contentMarkdown)
        assertNull(block.interactiveSpec)
    }

    private fun flushAndClear() {
        entityManager.flush()
        entityManager.clear()
    }

    private fun blockIdForKey(key: String): UUID =
        lessonBlockJpaRepository.findByLessonIdOrderByOrderIndexAscIdAsc(lessonId).single { it.blockKey == key }.id

    private fun exerciseIdForKey(key: String): UUID = ContentIds.exercise(lessonName, key)

    private fun buildManifest(introMarkdown: String = "# Intro"): ContentManifest = manifestOf(
        contentBlock("intro", introMarkdown),
        exerciseBlock("q1", "Pick one")
    )

    private fun manifestOf(vararg blocks: ContentBlock): ContentManifest =
        manifestOfLessons(lessonOf(LESSON_SLUG, *blocks))

    private fun manifestOfLessons(vararg lessons: ContentLesson): ContentManifest = ContentManifest(
        subject = ContentSubject(slug = SUBJECT_SLUG, name = SUBJECT_NAME),
        topics = emptyList(),
        tracks = listOf(
            ContentTrack(
                slug = TRACK_SLUG,
                title = "Track A",
                lessons = lessons.toList()
            )
        )
    )

    private fun lessonOf(slug: String, vararg blocks: ContentBlock): ContentLesson = ContentLesson(
        slug = slug,
        title = "Lesson $slug",
        blocks = blocks.toList()
    )

    private fun contentBlock(key: String, markdown: String): ContentBlock =
        ContentBlock(key = key, type = "content", markdown = markdown)

    private fun exerciseBlock(
        key: String,
        prompt: String,
        optionTexts: List<String> = listOf("A", "B")
    ): ContentBlock = ContentBlock(
        key = key,
        type = "exercise",
        exercise = ContentExercise(
            type = "multiple_choice",
            prompt = prompt,
            difficulty = "easy",
            options = optionTexts.mapIndexed { index, text ->
                ContentOption(text = text, correct = index == 0)
            }
        )
    )

    private fun writtenExerciseBlock(key: String, prompt: String): ContentBlock = ContentBlock(
        key = key,
        type = "exercise",
        exercise = ContentExercise(
            type = "written",
            prompt = prompt,
            difficulty = "easy",
            correctAnswer = "Because"
        )
    )

    private fun interactiveBlock(key: String, spec: InteractiveSpec): ContentBlock =
        ContentBlock(key = key, type = "interactive", interactive = spec)

    private fun placeholderBlock(key: String): ContentBlock = ContentBlock(
        key = key,
        type = "exercise_placeholder",
        placeholder = ContentExercisePlaceholder(skill = "practice")
    )

    companion object {

        private const val SUBJECT_SLUG = "sync-test"
        private const val SUBJECT_NAME = "Sync Test"
        private const val TRACK_SLUG = "track-a"
        private const val LESSON_SLUG = "lesson-a"
        private const val OTHER_LESSON_SLUG = "lesson-b"
    }
}
