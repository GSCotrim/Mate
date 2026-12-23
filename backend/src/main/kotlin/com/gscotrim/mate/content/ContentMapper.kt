package com.gscotrim.mate.content

import com.gscotrim.mate.content.model.ContentBlock
import com.gscotrim.mate.content.model.ContentExercise
import com.gscotrim.mate.content.model.ContentLesson
import com.gscotrim.mate.content.model.ContentManifest
import com.gscotrim.mate.content.model.ContentTopic
import com.gscotrim.mate.content.model.ContentTrack
import com.gscotrim.mate.lesson.infrastructure.ExerciseJpa
import com.gscotrim.mate.lesson.infrastructure.ExerciseOptionJpa
import com.gscotrim.mate.lesson.infrastructure.InteractiveSpecJson
import com.gscotrim.mate.lesson.infrastructure.LessonBlockJpa
import com.gscotrim.mate.lesson.infrastructure.LessonJpa
import com.gscotrim.mate.lesson.model.BlockType
import com.gscotrim.mate.subject.infrastructure.SubjectJpa
import com.gscotrim.mate.topic.infrastructure.TopicJpa
import com.gscotrim.mate.track.infrastructure.TrackJpa
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class ContentMapper {

    fun map(manifest: ContentManifest): ContentTree = manifest.toContentTree()
}

private fun ContentManifest.toContentTree(): ContentTree {
    val subjectSlug = subject.slug
    val subjectId = ContentIds.subject(subjectSlug)
    val topicSlugToId = topics.associate { topic -> topic.slug to ContentIds.topic(subjectSlug, topic.slug) }

    val subjectJpa = SubjectJpa(
        id = subjectId,
        name = subject.name,
        description = subject.description,
        orderIndex = 0
    )

    val topicJpas = mapTopics(subjectSlug, subjectId, topicSlugToId)

    val trackJpas = tracks.mapIndexed { trackIndex, track ->
        track.toTrackJpa(ContentIds.track(subjectSlug, track.slug), subjectId, trackIndex)
    }
    val lessonJpas = tracks.flatMap { track ->
        val trackId = ContentIds.track(subjectSlug, track.slug)
        track.lessons.mapIndexed { lessonIndex, lesson ->
            lesson.toLessonJpa(
                ContentIds.lesson(subjectSlug, track.slug, lesson.slug),
                trackId,
                lessonIndex
            )
        }
    }
    val mappedBlocks = tracks.flatMap { track ->
        track.lessons.flatMap { lesson ->
            val lessonName = ContentIds.lessonName(subjectSlug, track.slug, lesson.slug)
            val lessonId = ContentIds.lesson(subjectSlug, track.slug, lesson.slug)
            lesson.blocks.mapIndexed { blockIndex, block ->
                mapBlock(block, blockIndex, lessonName, lessonId, topicSlugToId)
            }
        }
    }

    return ContentTree(
        subject = subjectJpa,
        topics = topicJpas,
        tracks = trackJpas,
        lessons = lessonJpas,
        blocks = mappedBlocks.map { it.block },
        exercises = mappedBlocks.mapNotNull { it.exercise },
        options = mappedBlocks.flatMap { it.options }
    )
}

private fun ContentManifest.mapTopics(
    subjectSlug: String,
    subjectId: UUID,
    topicSlugToId: Map<String, UUID>
): List<TopicJpa> = topics.mapIndexed { index, topic ->
    topic.toTopicJpa(subjectSlug, subjectId, topicSlugToId, index)
}

private fun ContentTopic.toTopicJpa(
    subjectSlug: String,
    subjectId: UUID,
    topicSlugToId: Map<String, UUID>,
    index: Int
): TopicJpa = TopicJpa(
    id = ContentIds.topic(subjectSlug, slug),
    subjectId = subjectId,
    parentId = parent?.let { topicSlugToId[it] },
    name = name,
    orderIndex = index,
    officialRef = null
)

private fun ContentTrack.toTrackJpa(trackId: UUID, subjectId: UUID, trackIndex: Int): TrackJpa = TrackJpa(
    id = trackId,
    subjectId = subjectId,
    title = title,
    description = description,
    orderIndex = trackIndex
)

private fun ContentLesson.toLessonJpa(lessonId: UUID, trackId: UUID, lessonIndex: Int): LessonJpa = LessonJpa(
    id = lessonId,
    trackId = trackId,
    title = title,
    description = description,
    orderIndex = lessonIndex,
    tags = tags,
    summary = summary
)

private fun mapBlock(
    block: ContentBlock,
    orderIndex: Int,
    lessonName: String,
    lessonId: UUID,
    topicSlugToId: Map<String, UUID>
): MappedBlock {
    val blockKey = ContentIds.canonicalKey(block.key!!)
    val blockId = UUID.randomUUID()
    return when (block.type.lowercase()) {
        ContentBlock.TYPE_CONTENT -> MappedBlock(
            block = LessonBlockJpa(
                id = blockId,
                lessonId = lessonId,
                blockKey = blockKey,
                orderIndex = orderIndex,
                type = BlockType.CONTENT.name,
                contentMarkdown = block.markdown,
                exerciseId = null
            ),
            exercise = null,
            options = emptyList()
        )
        ContentBlock.TYPE_EXERCISE -> {
            val exercise = block.exercise!!
            val exerciseId = ContentIds.exercise(lessonName, blockKey)
            val topicId = exercise.topic?.let { topicSlugToId[it] }
            MappedBlock(
                block = LessonBlockJpa(
                    id = blockId,
                    lessonId = lessonId,
                    blockKey = blockKey,
                    orderIndex = orderIndex,
                    type = BlockType.EXERCISE.name,
                    contentMarkdown = null,
                    exerciseId = exerciseId
                ),
                exercise = exercise.toExerciseJpa(exerciseId, topicId),
                options = mapOptions(exercise, lessonName, blockKey, exerciseId)
            )
        }
        ContentBlock.TYPE_EXERCISE_PLACEHOLDER -> MappedBlock(
            block = LessonBlockJpa(
                id = blockId,
                lessonId = lessonId,
                blockKey = blockKey,
                orderIndex = orderIndex,
                type = BlockType.EXERCISE_PLACEHOLDER.name,
                contentMarkdown = null,
                exerciseId = null
            ),
            exercise = null,
            options = emptyList()
        )
        ContentBlock.TYPE_INTERACTIVE -> MappedBlock(
            block = LessonBlockJpa(
                id = blockId,
                lessonId = lessonId,
                blockKey = blockKey,
                orderIndex = orderIndex,
                type = BlockType.INTERACTIVE.name,
                contentMarkdown = null,
                exerciseId = null,
                interactiveSpec = InteractiveSpecJson.encode(block.interactive!!)
            ),
            exercise = null,
            options = emptyList()
        )
        else -> throw IllegalArgumentException("Unknown block type: ${block.type}")
    }
}

private fun ContentExercise.toExerciseJpa(exerciseId: UUID, topicId: UUID?): ExerciseJpa = ExerciseJpa(
    id = exerciseId,
    type = type.uppercase(),
    prompt = prompt,
    difficulty = difficulty.uppercase(),
    topicId = topicId,
    sourceExam = source?.exam,
    sourceYear = source?.year,
    sourceRef = source?.ref,
    explanation = explanation,
    correctAnswer = correctAnswer
)

private fun mapOptions(
    exercise: ContentExercise,
    lessonName: String,
    blockKey: String,
    exerciseId: UUID
): List<ExerciseOptionJpa> = exercise.options.mapIndexed { optionIndex, option ->
    ExerciseOptionJpa(
        id = ContentIds.option(lessonName, blockKey, optionIndex),
        exerciseId = exerciseId,
        orderIndex = optionIndex,
        text = option.text,
        isCorrect = option.correct,
        feedback = option.feedback
    )
}
