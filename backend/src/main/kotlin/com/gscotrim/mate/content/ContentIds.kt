package com.gscotrim.mate.content

import java.util.UUID

object ContentIds {

    const val SUBJECT_PREFIX = "subject"
    const val TOPIC_PREFIX = "topic"
    const val TRACK_PREFIX = "track"
    const val LESSON_PREFIX = "lesson"
    const val BLOCK_PREFIX = "block"
    const val EXERCISE_PREFIX = "exercise"
    const val OPTION_PREFIX = "option"
    const val SEPARATOR = "/"
    const val INDEX_MARKER = "#"

    fun lessonName(subjectSlug: String, trackSlug: String, lessonSlug: String): String =
        "$LESSON_PREFIX:$subjectSlug$SEPARATOR$trackSlug$SEPARATOR$lessonSlug"

    fun exerciseName(lessonName: String, blockIndex: Int): String =
        "$EXERCISE_PREFIX:$lessonName$INDEX_MARKER$blockIndex"

    fun subject(subjectSlug: String): UUID = uuid("$SUBJECT_PREFIX:$subjectSlug")
    fun topic(subjectSlug: String, topicSlug: String): UUID = uuid("$TOPIC_PREFIX:$subjectSlug$SEPARATOR$topicSlug")
    fun track(subjectSlug: String, trackSlug: String): UUID = uuid("$TRACK_PREFIX:$subjectSlug$SEPARATOR$trackSlug")
    fun lesson(subjectSlug: String, trackSlug: String, lessonSlug: String): UUID = uuid(lessonName(subjectSlug, trackSlug, lessonSlug))
    fun block(lessonName: String, index: Int): UUID = uuid("$BLOCK_PREFIX:$lessonName$INDEX_MARKER$index")
    fun exercise(lessonName: String, blockIndex: Int): UUID = uuid(exerciseName(lessonName, blockIndex))
    fun option(exerciseName: String, index: Int): UUID = uuid("$OPTION_PREFIX:$exerciseName$INDEX_MARKER$index")

    private fun uuid(name: String): UUID = UUID.nameUUIDFromBytes(name.toByteArray())
}
