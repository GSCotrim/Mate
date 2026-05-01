package com.gscotrim.mate.shared.validation

import jakarta.validation.ConstraintValidatorContext
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock

class PasswordConstraintValidatorTest {

    private val context = mock(ConstraintValidatorContext::class.java)
    private val validator = PasswordConstraintValidator()

    @Test
    fun `isValid returns false for null`() {
        assertFalse(validator.isValid(null, context))
    }

    @Test
    fun `isValid returns false for blank`() {
        assertFalse(validator.isValid("", context))
    }

    @Test
    fun `isValid returns false when shorter than 8 characters`() {
        assertFalse(validator.isValid("Ab1!", context))
    }

    @Test
    fun `isValid returns false when no uppercase letter`() {
        assertFalse(validator.isValid("password1!", context))
    }

    @Test
    fun `isValid returns false when no lowercase letter`() {
        assertFalse(validator.isValid("PASSWORD1!", context))
    }

    @Test
    fun `isValid returns false when no digit`() {
        assertFalse(validator.isValid("Password!", context))
    }

    @Test
    fun `isValid returns false when no special character`() {
        assertFalse(validator.isValid("Password1", context))
    }

    @Test
    fun `isValid returns false when whitespace is the only non-alphanumeric character`() {
        assertFalse(validator.isValid("Password1 ", context))
    }

    @Test
    fun `isValid returns true for a valid password`() {
        assertTrue(validator.isValid("Password1!", context))
    }
}