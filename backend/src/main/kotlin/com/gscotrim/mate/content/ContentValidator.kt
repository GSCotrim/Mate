package com.gscotrim.mate.content

import com.gscotrim.mate.content.model.ContentBlock
import com.gscotrim.mate.content.model.ContentManifest
import com.gscotrim.mate.lesson.model.ExerciseType
import org.springframework.stereotype.Component

@Component
class ContentValidator {

    fun validate(manifest: ContentManifest) {
        val topicSlugs = manifest.topics.map { it.slug }.toSet()

        validateTopicParents(manifest, topicSlugs)
        validateTracks(manifest, topicSlugs)
    }

    private fun validateTopicParents(manifest: ContentManifest, topicSlugs: Set<String>) {
        manifest.topics.forEach { topic ->
            topic.parent?.let { parentSlug ->
                if (parentSlug !in topicSlugs) {
                    throw ContentValidationException(
                        "Unknown parent topic slug '$parentSlug' for topic '${topic.slug}'"
                    )
                }
            }
        }
    }

    private fun validateTracks(manifest: ContentManifest, topicSlugs: Set<String>) {
        manifest.tracks.forEach { track ->
            track.lessons.forEach { lesson ->
                lesson.blocks.forEachIndexed { blockIndex, block ->
                    rejectStrayInteractive(block, blockIndex, lesson.slug)
                    when (block.type.lowercase()) {
                        ContentBlock.TYPE_CONTENT -> {
                            if (block.markdown == null) {
                                throw ContentValidationException(
                                    "Content block at index $blockIndex in lesson '${lesson.slug}' is missing markdown"
                                )
                            }
                        }
                        ContentBlock.TYPE_EXERCISE -> {
                            val exercise = block.exercise
                                ?: throw ContentValidationException(
                                    "Exercise block at index $blockIndex in lesson '${lesson.slug}' is missing exercise"
                                )
                            exercise.topic?.let { topicSlug ->
                                if (topicSlug !in topicSlugs) {
                                    throw ContentValidationException(
                                        "Unknown topic slug '$topicSlug' in exercise at block index $blockIndex of lesson '${lesson.slug}'"
                                    )
                                }
                            }
                            validateExercise(exercise, blockIndex, lesson.slug)
                        }
                        ContentBlock.TYPE_EXERCISE_PLACEHOLDER -> {
                            val placeholder = block.placeholder
                                ?: throw ContentValidationException(
                                    "Exercise placeholder block at index $blockIndex in lesson '${lesson.slug}' is missing placeholder"
                                )
                            placeholder.topic?.let { topicSlug ->
                                if (topicSlug !in topicSlugs) {
                                    throw ContentValidationException(
                                        "Unknown topic slug '$topicSlug' in exercise placeholder at block index $blockIndex of lesson '${lesson.slug}'"
                                    )
                                }
                            }
                        }
                        ContentBlock.TYPE_INTERACTIVE -> validateInteractive(block, blockIndex, lesson.slug)
                        else -> throw ContentValidationException(
                            "Unknown block type '${block.type}' at index $blockIndex in lesson '${lesson.slug}'"
                        )
                    }
                }
            }
        }
    }

    private fun rejectStrayInteractive(block: ContentBlock, blockIndex: Int, lessonSlug: String) {
        if (block.interactive != null && block.type.lowercase() != ContentBlock.TYPE_INTERACTIVE) {
            throw ContentValidationException(
                "Block of type '${block.type}' at index $blockIndex in lesson '$lessonSlug' must not declare interactive"
            )
        }
    }

    private fun validateInteractive(block: ContentBlock, blockIndex: Int, lessonSlug: String) {
        val spec = block.interactive
            ?: throw ContentValidationException(
                "Interactive block at index $blockIndex in lesson '$lessonSlug' is missing interactive"
            )
        if (block.declaresAnotherPayload()) {
            throw ContentValidationException(
                "Interactive block at index $blockIndex in lesson '$lessonSlug' must not declare markdown, markdownFile, exercise or placeholder"
            )
        }
        val violations = spec.violations()
        if (violations.isNotEmpty()) {
            throw ContentValidationException(
                "Interactive block at index $blockIndex in lesson '$lessonSlug' is invalid: " +
                    violations.joinToString(VIOLATION_SEPARATOR) { it.text() }
            )
        }
    }

    private fun ContentBlock.declaresAnotherPayload(): Boolean =
        markdown != null || markdownFile != null || exercise != null || placeholder != null

    private fun validateExercise(exercise: com.gscotrim.mate.content.model.ContentExercise, blockIndex: Int, lessonSlug: String) {
        when (exercise.type.uppercase()) {
            ExerciseType.MULTIPLE_CHOICE.name -> {
                if (exercise.options.size < 2) {
                    throw ContentValidationException(
                        "Multiple choice exercise at block index $blockIndex in lesson '$lessonSlug' must have at least 2 options"
                    )
                }
                if (exercise.options.none { it.correct }) {
                    throw ContentValidationException(
                        "Multiple choice exercise at block index $blockIndex in lesson '$lessonSlug' must have at least one correct option"
                    )
                }
            }
            ExerciseType.WRITTEN.name -> {
                if (exercise.correctAnswer == null) {
                    throw ContentValidationException(
                        "Written exercise at block index $blockIndex in lesson '$lessonSlug' is missing correctAnswer"
                    )
                }
            }
            else -> throw ContentValidationException(
                "Unknown exercise type '${exercise.type}' at block index $blockIndex in lesson '$lessonSlug'"
            )
        }
    }

    private companion object {
        const val VIOLATION_SEPARATOR = "; "
    }
}
