package com.gscotrim.mate.shared.validation

import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext

private const val MIN_LENGTH = 8

class PasswordConstraintValidator : ConstraintValidator<ValidPassword, String> {

    override fun isValid(value: String?, context: ConstraintValidatorContext): Boolean {
        if (value == null) return false
        return value.length >= MIN_LENGTH &&
            value.any { it.isUpperCase() } &&
            value.any { it.isLowerCase() } &&
            value.any { it.isDigit() } &&
            value.any { it in '!'..'~' && !it.isLetterOrDigit() }
    }
}