package com.gscotrim.mate.content

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class ContentIdsTest {

    @Test
    fun `subject id is stable across calls`() {
        val id1 = ContentIds.subject("matematica")
        val id2 = ContentIds.subject("matematica")
        assertEquals(id1, id2)
    }

    @Test
    fun `topic id is stable across calls`() {
        val id1 = ContentIds.topic("matematica", "funcoes")
        val id2 = ContentIds.topic("matematica", "funcoes")
        assertEquals(id1, id2)
    }

    @Test
    fun `ids are distinct across kinds`() {
        val subjectId = ContentIds.subject("matematica")
        val topicId = ContentIds.topic("matematica", "matematica")
        val trackId = ContentIds.track("matematica", "matematica")
        assertNotEquals(subjectId, topicId)
        assertNotEquals(subjectId, trackId)
        assertNotEquals(topicId, trackId)
    }

    @Test
    fun `ids are distinct across slugs within same kind`() {
        val id1 = ContentIds.topic("matematica", "funcoes")
        val id2 = ContentIds.topic("matematica", "geometria")
        assertNotEquals(id1, id2)
    }

    @Test
    fun `subject matematica has expected deterministic UUID`() {
        val expected = UUID.nameUUIDFromBytes("subject:matematica".toByteArray())
        assertEquals(expected, ContentIds.subject("matematica"))
        assertEquals(UUID.fromString("b0df4379-6602-333f-b3a6-2fdf87884cc7"), ContentIds.subject("matematica"))
    }

    @Test
    fun `topic matematica funcoes has expected deterministic UUID`() {
        val expected = UUID.nameUUIDFromBytes("topic:matematica/funcoes".toByteArray())
        assertEquals(expected, ContentIds.topic("matematica", "funcoes"))
        assertEquals(UUID.fromString("07859689-e4d3-3c56-80a1-48dca58cd5d5"), ContentIds.topic("matematica", "funcoes"))
    }

    @Test
    fun `track id is stable across calls`() {
        val id1 = ContentIds.track("matematica", "base")
        val id2 = ContentIds.track("matematica", "base")
        assertEquals(id1, id2)
    }

    @Test
    fun `lesson id is stable across calls`() {
        val id1 = ContentIds.lesson("matematica", "base", "aula-1")
        val id2 = ContentIds.lesson("matematica", "base", "aula-1")
        assertEquals(id1, id2)
    }

    @Test
    fun `exercise id is derived from the stable block key and is reorder-independent`() {
        val lessonName = ContentIds.lessonName("matematica", "base", "aula-1")
        assertEquals(ContentIds.exercise(lessonName, "q1"), ContentIds.exercise(lessonName, "q1"))
        assertNotEquals(ContentIds.exercise(lessonName, "q1"), ContentIds.exercise(lessonName, "q2"))
    }

    @Test
    fun `option id is derived from block key and option index`() {
        val lessonName = ContentIds.lessonName("matematica", "base", "aula-1")
        assertNotEquals(ContentIds.option(lessonName, "q1", 0), ContentIds.option(lessonName, "q1", 1))
    }

    @Test
    fun `canonicalKey trims and preserves case, isValidKey rejects separators and blanks`() {
        assertEquals("Intro", ContentIds.canonicalKey("  Intro  "))
        assertTrue(ContentIds.isValidKey("intro"))
        assertFalse(ContentIds.isValidKey("a/b"))
        assertFalse(ContentIds.isValidKey("a#0"))
        assertFalse(ContentIds.isValidKey("   "))
    }
}
