package com.gscotrim.mate.content

import com.gscotrim.mate.content.model.ContentBlock
import com.gscotrim.mate.content.model.ContentExercise
import com.gscotrim.mate.content.model.ContentLesson
import com.gscotrim.mate.content.model.ContentManifest
import com.gscotrim.mate.content.model.ContentSubject
import com.gscotrim.mate.content.model.ContentTrack
import com.gscotrim.mate.lesson.model.MediaAsset
import com.gscotrim.mate.lesson.model.MediaAssetStatus
import com.gscotrim.mate.lesson.repository.MediaAssetLookup
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.UUID

class MediaReferenceValidatorTest {

    private val confirmedKey = "media/${"a".repeat(64)}.svg"
    private val unknownKey = "media/${"b".repeat(64)}.png"

    private fun lookupWith(confirmedKeys: Set<String>) = object : MediaAssetLookup {
        override fun isConfirmed(key: String): Boolean = key in confirmedKeys

        override fun findConfirmed(keys: Collection<String>): List<MediaAsset> =
            keys.filter { it in confirmedKeys }.map { key ->
                MediaAsset(
                    id = UUID.randomUUID(),
                    storageKey = key,
                    contentType = "image/svg+xml",
                    byteSize = 1024L,
                    checksum = "x",
                    width = null,
                    height = null,
                    altText = "alt",
                    status = MediaAssetStatus.CONFIRMED,
                    createdAt = Instant.parse("2026-06-06T12:00:00Z")
                )
            }
    }

    private fun manifest(contentMarkdown: String?, prompt: String?): ContentManifest =
        ContentManifest(
            subject = ContentSubject(slug = "math", name = "Math"),
            topics = emptyList(),
            tracks = listOf(
                ContentTrack(
                    slug = "track",
                    title = "Track",
                    lessons = listOf(
                        ContentLesson(
                            slug = "lesson",
                            title = "Lesson",
                            blocks = listOfNotNull(
                                contentMarkdown?.let {
                                    ContentBlock(type = ContentBlock.TYPE_CONTENT, markdown = it)
                                },
                                prompt?.let {
                                    ContentBlock(
                                        type = ContentBlock.TYPE_EXERCISE,
                                        exercise = ContentExercise(
                                            type = "WRITTEN",
                                            prompt = it,
                                            difficulty = "easy",
                                            correctAnswer = "answer"
                                        )
                                    )
                                }
                            )
                        )
                    )
                )
            )
        )

    @Test
    fun `passes when there are no media references`() {
        val validator = MediaReferenceValidator(lookupWith(emptySet()))

        assertThatCode {
            validator.validate(manifest("Plain content.", "Plain prompt."))
        }.doesNotThrowAnyException()
    }

    @Test
    fun `passes when all referenced keys are confirmed`() {
        val validator = MediaReferenceValidator(lookupWith(setOf(confirmedKey)))

        assertThatCode {
            validator.validate(manifest("![d](mate-media:$confirmedKey)", "![d](mate-media:$confirmedKey)"))
        }.doesNotThrowAnyException()
    }

    @Test
    fun `fails when a referenced key is unknown`() {
        val validator = MediaReferenceValidator(lookupWith(setOf(confirmedKey)))

        assertThatThrownBy {
            validator.validate(manifest("![ok](mate-media:$confirmedKey)", "![bad](mate-media:$unknownKey)"))
        }.isInstanceOf(ContentValidationException::class.java)
            .hasMessageContaining(unknownKey)
    }
}
