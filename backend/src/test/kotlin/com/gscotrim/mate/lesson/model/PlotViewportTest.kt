package com.gscotrim.mate.lesson.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PlotViewportTest {

    @Test
    fun `a valid viewport has no violation`() {
        assertEquals(emptyList<SpecViolation>(), PlotViewport(AxisRange(-6.0, 6.0), AxisRange(-4.0, 4.0)).violations())
    }

    @Test
    fun `axis violations are placed under x then y`() {
        val viewport = PlotViewport(AxisRange(6.0, -6.0), AxisRange(0.125, 4.0))

        assertEquals(
            listOf(
                SpecViolation("x", "min must be less than max"),
                SpecViolation("y.min", "must have at most 2 decimal places")
            ),
            viewport.violations()
        )
    }
}
