package com.gscotrim.mate.content

import com.gscotrim.mate.TestcontainersConfiguration
import com.gscotrim.mate.lesson.infrastructure.LessonJpaRepository
import com.gscotrim.mate.subject.infrastructure.SubjectJpaRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.nio.file.Path

@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("sync", "test")
class ContentSyncProfileIntegrationTest {

    @Autowired
    private lateinit var subjectJpaRepository: SubjectJpaRepository

    @Autowired
    private lateinit var lessonJpaRepository: LessonJpaRepository

    @Test
    fun `sync profile boots syncs content from disk and closes cleanly`() {
        val subject = subjectJpaRepository.findById(ContentIds.subject(SUBJECT_SLUG)).orElse(null)
        assertNotNull(subject)
        assertEquals(SUBJECT_NAME, subject.name)

        val lessons = lessonJpaRepository.findAllByTrackIdOrderByOrderIndexAsc(
            ContentIds.track(SUBJECT_SLUG, TRACK_SLUG)
        )
        assertEquals(1, lessons.size)
        assertEquals(ContentIds.lesson(SUBJECT_SLUG, TRACK_SLUG, LESSON_SLUG), lessons[0].id)
    }

    companion object {

        private const val SUBJECT_SLUG = "sync-smoke"
        private const val SUBJECT_NAME = "Sync Smoke"
        private const val TRACK_SLUG = "smoke-track"
        private const val LESSON_SLUG = "smoke-lesson"
        private const val FIXTURE_FILE_NAME = "sync-smoke.yml"
        private const val CONTENT_DIR_PROPERTY = "app.content.dir"

        @JvmStatic
        @TempDir
        lateinit var contentDir: Path

        @JvmStatic
        @BeforeAll
        fun writeContentFixture() {
            contentDir.resolve(FIXTURE_FILE_NAME).toFile().writeText(
                """
                subject:
                  slug: $SUBJECT_SLUG
                  name: $SUBJECT_NAME
                tracks:
                  - slug: $TRACK_SLUG
                    title: Smoke Track
                    lessons:
                      - slug: $LESSON_SLUG
                        title: Smoke Lesson
                        blocks:
                          - key: intro
                            type: content
                            markdown: "# Smoke"
                """.trimIndent()
            )
        }

        @JvmStatic
        @DynamicPropertySource
        fun contentProperties(registry: DynamicPropertyRegistry) {
            registry.add(CONTENT_DIR_PROPERTY) { contentDir.toString() }
        }
    }
}
