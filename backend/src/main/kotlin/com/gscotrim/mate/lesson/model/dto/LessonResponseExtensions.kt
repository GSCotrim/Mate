package com.gscotrim.mate.lesson.model.dto

import com.gscotrim.mate.lesson.model.BlockType
import com.gscotrim.mate.lesson.model.Exercise
import com.gscotrim.mate.lesson.model.ExerciseType
import com.gscotrim.mate.lesson.model.FullLesson
import com.gscotrim.mate.lesson.model.LessonBlock

fun FullLesson.toResponse(media: List<MediaRef>): LessonResponse =
    LessonResponse(
        id = id,
        title = title,
        description = description,
        blocks = blocks.map { it.toResponse() },
        media = media,
        summary = summary,
        tags = tags
    )

fun LessonBlock.toResponse(): LessonBlockResponse =
    when (type) {
        BlockType.CONTENT -> ContentBlockResponse(id, contentMarkdown!!)
        BlockType.EXERCISE -> ExerciseBlockResponse(id, exercise!!.toResponse())
        BlockType.EXERCISE_PLACEHOLDER -> ExercisePlaceholderBlockResponse(id)
        BlockType.INTERACTIVE -> InteractiveBlockResponse(id, interactive!!)
    }

fun Exercise.toResponse(): ExerciseResponse =
    ExerciseResponse(
        id = id,
        type = type.name,
        prompt = prompt,
        options = if (type == ExerciseType.MULTIPLE_CHOICE) {
            options.map { OptionResponse(it.id, it.text) }
        } else {
            null
        }
    )
