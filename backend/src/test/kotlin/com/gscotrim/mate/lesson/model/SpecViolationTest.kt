package com.gscotrim.mate.lesson.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SpecViolationTest {

    @Test
    fun `under replaces an empty path with the parent field`() {
        assertEquals(SpecViolation("range", "broken"), SpecViolation("", "broken").under("range"))
    }

    @Test
    fun `under prepends the parent field to a non-empty path`() {
        assertEquals(SpecViolation("range.step", "broken"), SpecViolation("step", "broken").under("range"))
    }

    @Test
    fun `text joins path and message`() {
        assertEquals("range.step: must be greater than 0", SpecViolation("range.step", "must be greater than 0").text())
    }

    @Test
    fun `a list is placed under a parent field element by element`() {
        val placed = listOf(SpecViolation("", "first"), SpecViolation("min", "second")).under("x")

        assertEquals(listOf(SpecViolation("x", "first"), SpecViolation("x.min", "second")), placed)
    }
}
