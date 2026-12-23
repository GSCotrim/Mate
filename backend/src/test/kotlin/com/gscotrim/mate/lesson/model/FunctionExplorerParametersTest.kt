package com.gscotrim.mate.lesson.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FunctionExplorerParametersTest {

    private val valid = InteractiveSpecSamples.slopeExplorerParameters()

    @Test
    fun `valid parameters have no violation`() {
        assertEquals(emptyList<SpecViolation>(), valid.violations())
    }

    @Test
    fun `the linear family declares coefficients a and b`() {
        assertEquals(listOf("a", "b"), FunctionFamily.LINEAR.coefficientNames)
    }

    @Test
    fun `a missing coefficient is reported on coefficients`() {
        val parameters = valid.copy(coefficients = mapOf("a" to valid.coefficients.getValue("a")))

        assertEquals(
            listOf(SpecViolation("coefficients", "family LINEAR requires exactly a, b (found a)")),
            parameters.violations()
        )
    }

    @Test
    fun `an extra coefficient is reported on coefficients`() {
        val parameters = valid.copy(coefficients = valid.coefficients + ("c" to FunctionCoefficient(1.0, null)))

        assertEquals(
            listOf(SpecViolation("coefficients", "family LINEAR requires exactly a, b (found a, b, c)")),
            parameters.violations()
        )
    }

    @Test
    fun `no adjustable coefficient is reported on coefficients`() {
        val parameters = valid.copy(
            coefficients = mapOf("a" to FunctionCoefficient(1.0, null), "b" to FunctionCoefficient(0.0, null))
        )

        assertEquals(
            listOf(SpecViolation("coefficients", "at least one coefficient must have a range")),
            parameters.violations()
        )
    }

    @Test
    fun `violations are ordered - set rules then each coefficient in map order then the viewport`() {
        val parameters = FunctionExplorerParameters(
            family = FunctionFamily.LINEAR,
            coefficients = linkedMapOf(
                "b" to FunctionCoefficient(0.125, null),
                "z" to FunctionCoefficient(9.0, CoefficientRange(0.0, 3.0, 1.0))
            ),
            viewport = PlotViewport(AxisRange(-6.0, 6.0), AxisRange(6.0, -6.0))
        )

        assertEquals(
            listOf(
                SpecViolation("coefficients", "family LINEAR requires exactly a, b (found b, z)"),
                SpecViolation("coefficients.b.value", "must have at most 2 decimal places"),
                SpecViolation("coefficients.z.value", "must be between range min and max"),
                SpecViolation("viewport.y", "min must be less than max")
            ),
            parameters.violations()
        )
    }
}
