package com.gscotrim.mate.lesson.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FunctionCoefficientTest {

    private val range = CoefficientRange(-3.0, 3.0, 0.5)

    @Test
    fun `a fixed coefficient and an adjustable coefficient on the grid have no violation`() {
        assertEquals(emptyList<SpecViolation>(), FunctionCoefficient(2.5, null).violations())
        assertEquals(emptyList<SpecViolation>(), FunctionCoefficient(-0.5, range).violations())
    }

    @Test
    fun `number rules apply to value`() {
        assertEquals(
            listOf(SpecViolation("value", "must have at most 2 decimal places")),
            FunctionCoefficient(0.125, null).violations()
        )
    }

    @Test
    fun `a value outside the range is reported on value`() {
        assertEquals(
            listOf(SpecViolation("value", "must be between range min and max")),
            FunctionCoefficient(4.0, range).violations()
        )
    }

    @Test
    fun `a value off the step grid is reported on value`() {
        assertEquals(
            listOf(SpecViolation("value", "must be min plus a whole multiple of step")),
            FunctionCoefficient(0.25, range).violations()
        )
    }

    @Test
    fun `the bounds of the range are valid values`() {
        assertEquals(emptyList<SpecViolation>(), FunctionCoefficient(-3.0, range).violations())
        assertEquals(emptyList<SpecViolation>(), FunctionCoefficient(3.0, range).violations())
    }

    @Test
    fun `range violations are placed under range and stop the checks of value against the range`() {
        assertEquals(
            listOf(
                SpecViolation("range", "min must be less than max"),
                SpecViolation("range.step", "must be greater than 0")
            ),
            FunctionCoefficient(50.0, CoefficientRange(3.0, -3.0, 0.0)).violations()
        )
    }

    @Test
    fun `value violations come before range violations and a non-finite value stops the checks of value against the range`() {
        assertEquals(
            listOf(SpecViolation("value", "must be a finite number")),
            FunctionCoefficient(Double.NaN, range).violations()
        )
    }
}
