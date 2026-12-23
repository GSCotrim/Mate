package com.gscotrim.mate.lesson.model

private const val PATH_SEPARATOR = "."
private const val TEXT_SEPARATOR = ": "

data class SpecViolation(val path: String, val message: String) {

    fun under(parentField: String): SpecViolation =
        copy(path = if (path.isEmpty()) parentField else parentField + PATH_SEPARATOR + path)

    fun text(): String = path + TEXT_SEPARATOR + message
}

internal fun List<SpecViolation>.under(parentField: String): List<SpecViolation> =
    map { it.under(parentField) }
