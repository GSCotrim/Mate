package com.gscotrim.mate.lesson.model

sealed interface InteractiveParameters {

    fun violations(): List<SpecViolation>
}
