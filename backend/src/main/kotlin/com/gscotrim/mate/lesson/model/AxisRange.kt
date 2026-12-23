package com.gscotrim.mate.lesson.model

private const val FIELD_MIN = "min"
private const val FIELD_MAX = "max"
private const val MESSAGE_MIN_NOT_BELOW_MAX = "min must be less than max"

data class AxisRange(val min: Double, val max: Double) {

    fun violations(): List<SpecViolation> =
        numberViolations(FIELD_MIN, min) + numberViolations(FIELD_MAX, max) + orderViolations()

    private fun orderViolations(): List<SpecViolation> =
        listOfNotNull(
            SpecViolation(WHOLE_OBJECT_PATH, MESSAGE_MIN_NOT_BELOW_MAX)
                .takeIf { allFinite(min, max) && min >= max }
        )
}
