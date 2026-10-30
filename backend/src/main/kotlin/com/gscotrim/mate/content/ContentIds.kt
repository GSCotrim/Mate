package com.gscotrim.mate.content

import java.util.UUID

object ContentIds {

    const val SUBJECT_PREFIX = "subject"
    const val TOPIC_PREFIX = "topic"
    const val TRACK_PREFIX = "track"
    const val LESSON_PREFIX = "lesson"
    const val EXERCISE_PREFIX = "exercise"
    const val OPTION_PREFIX = "option"
    const val SEPARATOR = "/"
    const val OPTION_INDEX_MARKER = "#"

    fun lessonName(subjectSlug: String, trackSlug: String, lessonSlug: String): String =
        "$LESSON_PREFIX:$subjectSlug$SEPARATOR$trackSlug$SEPARATOR$lessonSlug"

    fun canonicalKey(raw: String): String = raw.trim()

    fun isValidKey(raw: String): Boolean {
        val key = canonicalKey(raw)
        return key.isNotEmpty() && !key.contains(SEPARATOR) && !key.contains(OPTION_INDEX_MARKER)
    }

    fun subject(subjectSlug: String): UUID = uuid("$SUBJECT_PREFIX:$subjectSlug")
    fun topic(subjectSlug: String, topicSlug: String): UUID = uuid("$TOPIC_PREFIX:$subjectSlug$SEPARATOR$topicSlug")
    fun track(subjectSlug: String, trackSlug: String): UUID = uuid("$TRACK_PREFIX:$subjectSlug$SEPARATOR$trackSlug")
    fun lesson(subjectSlug: String, trackSlug: String, lessonSlug: String): UUID = uuid(lessonName(subjectSlug, trackSlug, lessonSlug))

    fun exercise(lessonName: String, blockKey: String): UUID =
        uuid("$EXERCISE_PREFIX:$lessonName$SEPARATOR${canonicalKey(blockKey)}")

    fun option(lessonName: String, blockKey: String, optionIndex: Int): UUID =
        uuid("$OPTION_PREFIX:$lessonName$SEPARATOR${canonicalKey(blockKey)}$OPTION_INDEX_MARKER$optionIndex")

    private fun uuid(name: String): UUID = UUID.nameUUIDFromBytes(name.toByteArray())
}
