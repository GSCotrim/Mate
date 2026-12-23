package com.gscotrim.mate.lesson.model

import java.math.BigDecimal

private const val FIELD_VALUE = "value"
private const val FIELD_RANGE = "range"
private const val MESSAGE_OUTSIDE_RANGE = "must be between range min and max"
private const val MESSAGE_OFF_GRID = "must be min plus a whole multiple of step"

data class FunctionCoefficient(val value: Double, val range: CoefficientRange?) {

    fun violations(): List<SpecViolation> {
        val valueViolations = numberViolations(FIELD_VALUE, value)
        val rangeViolations = range?.violations().orEmpty()
        return valueViolations + rangeViolations.under(FIELD_RANGE) + placementViolations(rangeViolations)
    }

    private fun placementViolations(rangeViolations: List<SpecViolation>): List<SpecViolation> {
        val adjustableRange = range ?: return emptyList()
        if (rangeViolations.isNotEmpty() || !value.isFinite()) {
            return emptyList()
        }
        return listOfNotNull(
            SpecViolation(FIELD_VALUE, MESSAGE_OUTSIDE_RANGE).takeIf { liesOutside(adjustableRange) },
            SpecViolation(FIELD_VALUE, MESSAGE_OFF_GRID).takeIf { liesOffGrid(adjustableRange) }
        )
    }

    private fun liesOutside(adjustableRange: CoefficientRange): Boolean =
        value < adjustableRange.min || value > adjustableRange.max

    private fun liesOffGrid(adjustableRange: CoefficientRange): Boolean =
        !isWholeMultipleOf(decimalDifference(value, adjustableRange.min), BigDecimal.valueOf(adjustableRange.step))
}
