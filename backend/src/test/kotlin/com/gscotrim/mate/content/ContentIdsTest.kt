package com.gscotrim.mate.content

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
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
    fun `all id helpers produce non-null UUIDs`() {
        val s = "matematica"
        val t = "funcoes"
        val l = "intro"
        ContentIds.subject(s)
        ContentIds.topic(s, t)
        ContentIds.track(s, t)
        ContentIds.lesson(s, t, l)
        ContentIds.block("lesson:$s/$t/$l", 0)
        ContentIds.exercise("lesson:$s/$t/$l", 0)
        ContentIds.option("exercise:$s/$t/$l#0", 0)
    }
}
