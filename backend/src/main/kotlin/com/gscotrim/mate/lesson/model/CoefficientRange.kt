package com.gscotrim.mate.lesson.model

import java.math.BigDecimal

private const val FIELD_MIN = "min"
private const val FIELD_MAX = "max"
private const val FIELD_STEP = "step"
private const val MESSAGE_MIN_NOT_BELOW_MAX = "min must be less than max"
private const val MESSAGE_STEP_NOT_POSITIVE = "must be greater than 0"
private const val MESSAGE_SPAN_OFF_GRID = "max minus min must be a whole multiple of step"
private const val MESSAGE_TOO_MANY_STEPS = "must have at most ${CoefficientRange.MAXIMUM_STEP_COUNT} steps"
private const val NO_STEP = 0.0

data class CoefficientRange(val min: Double, val max: Double, val step: Double) {

    fun violations(): List<SpecViolation> =
        numberViolations(FIELD_MIN, min) +
            numberViolations(FIELD_MAX, max) +
            numberViolations(FIELD_STEP, step) +
            relationViolations()

    private fun relationViolations(): List<SpecViolation> {
        if (!allFinite(min, max, step)) {
            return emptyList()
        }
        return orderViolations().ifEmpty { gridViolations() }
    }

    private fun orderViolations(): List<SpecViolation> =
        listOfNotNull(
            SpecViolation(WHOLE_OBJECT_PATH, MESSAGE_MIN_NOT_BELOW_MAX).takeIf { min >= max },
            SpecViolation(FIELD_STEP, MESSAGE_STEP_NOT_POSITIVE).takeIf { step <= NO_STEP }
        )

    private fun gridViolations(): List<SpecViolation> {
        val span = decimalDifference(max, min)
        val stepSize = BigDecimal.valueOf(step)
        val widestSpan = stepSize.multiply(BigDecimal.valueOf(MAXIMUM_STEP_COUNT.toLong()))
        return listOfNotNull(
            SpecViolation(WHOLE_OBJECT_PATH, MESSAGE_SPAN_OFF_GRID).takeIf { !isWholeMultipleOf(span, stepSize) },
            SpecViolation(WHOLE_OBJECT_PATH, MESSAGE_TOO_MANY_STEPS).takeIf { span > widestSpan }
        )
    }

    companion object {
        const val MAXIMUM_STEP_COUNT = 200
    }
}
