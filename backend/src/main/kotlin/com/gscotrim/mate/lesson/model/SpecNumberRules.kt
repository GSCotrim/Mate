package com.gscotrim.mate.lesson.model

import java.math.BigDecimal
import kotlin.math.abs

internal const val MAXIMUM_MAGNITUDE = 1000.0
internal const val MAXIMUM_DECIMAL_PLACES = 2
internal const val WHOLE_OBJECT_PATH = ""

private const val MESSAGE_NOT_FINITE = "must be a finite number"
private val MESSAGE_MAGNITUDE = "must be between -${MAXIMUM_MAGNITUDE.toInt()} and ${MAXIMUM_MAGNITUDE.toInt()}"
private const val MESSAGE_DECIMAL_PLACES = "must have at most $MAXIMUM_DECIMAL_PLACES decimal places"

internal fun numberViolations(field: String, number: Double): List<SpecViolation> {
    if (!number.isFinite()) {
        return listOf(SpecViolation(field, MESSAGE_NOT_FINITE))
    }
    return listOfNotNull(
        SpecViolation(field, MESSAGE_MAGNITUDE).takeIf { exceedsMaximumMagnitude(number) },
        SpecViolation(field, MESSAGE_DECIMAL_PLACES).takeIf { exceedsMaximumDecimalPlaces(number) }
    )
}

internal fun allFinite(vararg numbers: Double): Boolean = numbers.all { it.isFinite() }

internal fun decimalDifference(minuend: Double, subtrahend: Double): BigDecimal =
    BigDecimal.valueOf(minuend).subtract(BigDecimal.valueOf(subtrahend))

internal fun isWholeMultipleOf(amount: BigDecimal, unit: BigDecimal): Boolean =
    amount.remainder(unit).signum() == 0

private fun exceedsMaximumMagnitude(number: Double): Boolean = abs(number) > MAXIMUM_MAGNITUDE

private fun exceedsMaximumDecimalPlaces(number: Double): Boolean =
    BigDecimal.valueOf(number).stripTrailingZeros().scale() > MAXIMUM_DECIMAL_PLACES
