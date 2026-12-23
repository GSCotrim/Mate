package com.gscotrim.mate.lesson.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CoefficientRangeTest {

    @Test
    fun `a valid range has no violation`() {
        assertEquals(emptyList<SpecViolation>(), CoefficientRange(-3.0, 3.0, 0.5).violations())
    }

    @Test
    fun `a decimal step that does not divide exactly in floating point is accepted`() {
        assertEquals(emptyList<SpecViolation>(), CoefficientRange(0.0, 0.3, 0.1).violations())
    }

    @Test
    fun `min not below max is reported on the whole object`() {
        assertEquals(
            listOf(SpecViolation("", "min must be less than max")),
            CoefficientRange(3.0, 3.0, 0.5).violations()
        )
    }

    @Test
    fun `a step of zero or less is reported on step`() {
        val expected = listOf(SpecViolation("step", "must be greater than 0"))

        assertEquals(expected, CoefficientRange(-3.0, 3.0, 0.0).violations())
        assertEquals(expected, CoefficientRange(-3.0, 3.0, -1.0).violations())
    }

    @Test
    fun `min not below max and a non-positive step are reported together and stop the grid checks`() {
        assertEquals(
            listOf(
                SpecViolation("", "min must be less than max"),
                SpecViolation("step", "must be greater than 0")
            ),
            CoefficientRange(3.0, -3.0, 0.0).violations()
        )
    }

    @Test
    fun `a span that is not a whole multiple of step is reported on the whole object`() {
        assertEquals(
            listOf(SpecViolation("", "max minus min must be a whole multiple of step")),
            CoefficientRange(0.0, 1.0, 0.3).violations()
        )
    }

    @Test
    fun `more than 200 steps is reported and exactly 200 is accepted`() {
        assertEquals(
            listOf(SpecViolation("", "must have at most 200 steps")),
            CoefficientRange(0.0, 201.0, 1.0).violations()
        )
        assertEquals(emptyList<SpecViolation>(), CoefficientRange(0.0, 200.0, 1.0).violations())
        assertEquals(200, CoefficientRange.MAXIMUM_STEP_COUNT)
    }

    @Test
    fun `an off-grid span and too many steps are both reported when both fail`() {
        assertEquals(
            listOf(
                SpecViolation("", "max minus min must be a whole multiple of step"),
                SpecViolation("", "must have at most 200 steps")
            ),
            CoefficientRange(0.0, 100.0, 0.03).violations()
        )
    }

    @Test
    fun `number rules run for min then max then step and stop the relational rules when a number is not finite`() {
        assertEquals(
            listOf(
                SpecViolation("min", "must have at most 2 decimal places"),
                SpecViolation("max", "must be a finite number"),
                SpecViolation("step", "must be between -1000 and 1000")
            ),
            CoefficientRange(0.125, Double.POSITIVE_INFINITY, 5000.0).violations()
        )
    }
}
