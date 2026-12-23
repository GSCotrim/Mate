package com.gscotrim.mate.lesson.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class SpecNumberRulesTest {

    @Test
    fun `a finite number within bounds with two decimals has no violation`() {
        assertEquals(emptyList<SpecViolation>(), numberViolations("value", -999.25))
    }

    @Test
    fun `a non-finite number reports only the finite rule`() {
        val expected = listOf(SpecViolation("value", "must be a finite number"))

        assertEquals(expected, numberViolations("value", Double.NaN))
        assertEquals(expected, numberViolations("value", Double.POSITIVE_INFINITY))
    }

    @Test
    fun `a magnitude above 1000 is a violation and exactly 1000 is not`() {
        assertEquals(
            listOf(SpecViolation("value", "must be between -1000 and 1000")),
            numberViolations("value", -1000.5)
        )
        assertEquals(emptyList<SpecViolation>(), numberViolations("value", 1000.0))
    }

    @Test
    fun `more than two decimal places is a violation`() {
        assertEquals(
            listOf(SpecViolation("value", "must have at most 2 decimal places")),
            numberViolations("value", 0.125)
        )
    }

    @Test
    fun `trailing zeros and whole numbers written with an exponent do not count as decimal places`() {
        assertEquals(emptyList<SpecViolation>(), numberViolations("value", 100.0))
        assertEquals(emptyList<SpecViolation>(), numberViolations("value", 0.50))
    }

    @Test
    fun `magnitude and decimal places are both reported in that order`() {
        assertEquals(
            listOf(
                SpecViolation("value", "must be between -1000 and 1000"),
                SpecViolation("value", "must have at most 2 decimal places")
            ),
            numberViolations("value", 1000.125)
        )
    }

    @Test
    fun `allFinite is false as soon as one number is not finite`() {
        assertTrue(allFinite(1.0, 2.0))
        assertFalse(allFinite(1.0, Double.NaN))
    }

    @Test
    fun `whole multiples are exact in decimal arithmetic`() {
        assertTrue(isWholeMultipleOf(decimalDifference(0.3, 0.0), BigDecimal.valueOf(0.1)))
        assertTrue(isWholeMultipleOf(decimalDifference(-0.5, -3.0), BigDecimal.valueOf(0.5)))
        assertFalse(isWholeMultipleOf(decimalDifference(1.0, 0.0), BigDecimal.valueOf(0.3)))
    }
}
