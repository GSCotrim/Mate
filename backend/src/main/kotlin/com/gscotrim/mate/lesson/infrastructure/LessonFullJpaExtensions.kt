package com.gscotrim.mate.lesson.infrastructure

import com.gscotrim.mate.lesson.model.BlockType
import java.util.UUID
import com.gscotrim.mate.lesson.model.Exercise
import com.gscotrim.mate.lesson.model.ExerciseOption
import com.gscotrim.mate.lesson.model.ExerciseType
import com.gscotrim.mate.lesson.model.FullLesson
import com.gscotrim.mate.lesson.model.LessonBlock

fun ExerciseOptionJpa.toExerciseOption() = ExerciseOption(
    id = id,
    orderIndex = orderIndex,
    text = text,
    isCorrect = isCorrect,
    feedback = feedback
)

fun ExerciseJpa.toExercise(options: List<ExerciseOptionJpa>): Exercise {
    val exerciseType = ExerciseType.valueOf(type)
    val domainOptions = if (exerciseType == ExerciseType.MULTIPLE_CHOICE) {
        options.map { it.toExerciseOption() }
    } else {
        emptyList()
    }
    return Exercise(
        id = id,
        type = exerciseType,
        prompt = prompt,
        options = domainOptions,
        correctAnswer = correctAnswer,
        explanation = explanation
    )
}

fun LessonBlockJpa.toLessonBlock(exercise: Exercise?) = LessonBlock(
    id = id,
    orderIndex = orderIndex,
    type = BlockType.valueOf(type),
    contentMarkdown = contentMarkdown,
    exercise = exercise,
    interactive = interactiveSpec?.let(InteractiveSpecJson::decode)
)

fun assembleFullLesson(
    lessonJpa: LessonJpa,
    blocks: List<LessonBlockJpa>,
    exercisesById: Map<UUID, ExerciseJpa>,
    optionsByExerciseId: Map<UUID, List<ExerciseOptionJpa>>
): FullLesson {
    val domainBlocks = blocks.map { block ->
        val exercise = block.exerciseId?.let { exId ->
            exercisesById[exId]?.toExercise(optionsByExerciseId[exId] ?: emptyList())
        }
        block.toLessonBlock(exercise)
    }
    return FullLesson(
        id = lessonJpa.id,
        title = lessonJpa.title,
        description = lessonJpa.description,
        blocks = domainBlocks,
        summary = lessonJpa.summary,
        tags = lessonJpa.tags
    )
}
