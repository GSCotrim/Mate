package com.gscotrim.mate.lesson.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AxisRangeTest {

    @Test
    fun `a valid axis has no violation`() {
        assertEquals(emptyList<SpecViolation>(), AxisRange(-6.0, 6.0).violations())
    }

    @Test
    fun `min equal to or above max is reported on the whole object`() {
        val expected = listOf(SpecViolation("", "min must be less than max"))

        assertEquals(expected, AxisRange(6.0, 6.0).violations())
        assertEquals(expected, AxisRange(7.0, 6.0).violations())
    }

    @Test
    fun `number rules are reported for min then max`() {
        assertEquals(
            listOf(
                SpecViolation("min", "must have at most 2 decimal places"),
                SpecViolation("max", "must be between -1000 and 1000")
            ),
            AxisRange(0.125, 2000.0).violations()
        )
    }

    @Test
    fun `the order rule is skipped when a number is not finite`() {
        assertEquals(
            listOf(SpecViolation("min", "must be a finite number")),
            AxisRange(Double.NaN, 6.0).violations()
        )
    }
}
