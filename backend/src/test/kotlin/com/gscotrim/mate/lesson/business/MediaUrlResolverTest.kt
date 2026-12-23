package com.gscotrim.mate.lesson.business

import com.gscotrim.mate.lesson.media.FakeStoragePort
import com.gscotrim.mate.lesson.model.BlockType
import com.gscotrim.mate.lesson.model.Exercise
import com.gscotrim.mate.lesson.model.ExerciseType
import com.gscotrim.mate.lesson.model.FullLesson
import com.gscotrim.mate.lesson.model.InteractiveSpecSamples
import com.gscotrim.mate.lesson.model.LessonBlock
import com.gscotrim.mate.lesson.model.MediaAsset
import com.gscotrim.mate.lesson.model.MediaAssetStatus
import com.gscotrim.mate.lesson.repository.MediaAssetLookup
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.UUID

class MediaUrlResolverTest {

    private val confirmedKey = "media/${"a".repeat(64)}.svg"
    private val duplicatedKey = "media/${"b".repeat(64)}.png"
    private val unconfirmedKey = "media/${"c".repeat(64)}.jpg"

    private val storagePort = FakeStoragePort()

    private fun confirmedAsset(key: String, contentType: String) = MediaAsset(
        id = UUID.randomUUID(),
        storageKey = key,
        contentType = contentType,
        byteSize = 1024L,
        checksum = "x",
        width = 100,
        height = 200,
        altText = "alt for $key",
        status = MediaAssetStatus.CONFIRMED,
        createdAt = Instant.parse("2026-06-06T12:00:00Z")
    )

    private val lookup = object : MediaAssetLookup {
        private val confirmed = listOf(
            confirmedAsset(confirmedKey, "image/svg+xml"),
            confirmedAsset(duplicatedKey, "image/png")
        )

        override fun isConfirmed(key: String): Boolean = confirmed.any { it.storageKey == key }

        override fun findConfirmed(keys: Collection<String>): List<MediaAsset> =
            confirmed.filter { it.storageKey in keys }
    }

    private val resolver = MediaUrlResolver(lookup, storagePort)

    private fun lessonWith(contentMarkdown: String, prompt: String): FullLesson =
        FullLesson(
            id = UUID.randomUUID(),
            title = "Lesson",
            description = null,
            blocks = listOf(
                LessonBlock(
                    id = UUID.randomUUID(),
                    orderIndex = 1,
                    type = BlockType.CONTENT,
                    contentMarkdown = contentMarkdown,
                    exercise = null
                ),
                LessonBlock(
                    id = UUID.randomUUID(),
                    orderIndex = 2,
                    type = BlockType.EXERCISE,
                    contentMarkdown = null,
                    exercise = Exercise(
                        id = UUID.randomUUID(),
                        type = ExerciseType.WRITTEN,
                        prompt = prompt,
                        options = emptyList(),
                        correctAnswer = "answer",
                        explanation = "explanation"
                    )
                )
            )
        )

    @Test
    fun `resolves confirmed keys referenced across content and prompts into a manifest`() {
        val fullLesson = lessonWith(
            contentMarkdown = "See ![diagram](mate-media:$confirmedKey) here.",
            prompt = "Refer to ![figure](mate-media:$duplicatedKey)."
        )

        val manifest = resolver.resolve(fullLesson)

        assertThat(manifest.map { it.key }).containsExactlyInAnyOrder(confirmedKey, duplicatedKey)
        val svgRef = manifest.first { it.key == confirmedKey }
        assertThat(svgRef.contentType).isEqualTo("image/svg+xml")
        assertThat(svgRef.altText).isEqualTo("alt for $confirmedKey")
        assertThat(svgRef.width).isEqualTo(100)
        assertThat(svgRef.height).isEqualTo(200)
        assertThat(svgRef.url.toString()).contains(confirmedKey)
    }

    @Test
    fun `omits unconfirmed or missing keys from the manifest`() {
        val fullLesson = lessonWith(
            contentMarkdown = "![ok](mate-media:$confirmedKey)",
            prompt = "![bad](mate-media:$unconfirmedKey)"
        )

        val manifest = resolver.resolve(fullLesson)

        assertThat(manifest.map { it.key }).containsExactly(confirmedKey)
    }

    @Test
    fun `dedupes repeated references to the same key`() {
        val fullLesson = lessonWith(
            contentMarkdown = "![one](mate-media:$confirmedKey) and again ![two](mate-media:$confirmedKey)",
            prompt = "![three](mate-media:$confirmedKey)"
        )

        val manifest = resolver.resolve(fullLesson)

        assertThat(manifest).hasSize(1)
        assertThat(manifest.single().key).isEqualTo(confirmedKey)
    }

    @Test
    fun `returns an empty manifest when there are no references`() {
        val fullLesson = lessonWith(
            contentMarkdown = "Plain content with no media.",
            prompt = "A prompt with no media."
        )

        assertThat(resolver.resolve(fullLesson)).isEmpty()
    }

    @Test
    fun `an interactive block contributes no media keys even when its prompt looks like a media token`() {
        val fullLesson = FullLesson(
            id = UUID.randomUUID(),
            title = "Lesson",
            description = null,
            blocks = listOf(
                LessonBlock(
                    id = UUID.randomUUID(),
                    orderIndex = 1,
                    type = BlockType.INTERACTIVE,
                    contentMarkdown = null,
                    exercise = null,
                    interactive = InteractiveSpecSamples.slopeExplorer(prompt = "mate-media:$confirmedKey")
                )
            ),
            summary = emptyList(),
            tags = emptyList()
        )

        assertThat(resolver.resolve(fullLesson)).isEmpty()
    }
}
