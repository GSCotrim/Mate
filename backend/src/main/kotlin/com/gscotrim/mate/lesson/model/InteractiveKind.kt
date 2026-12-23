package com.gscotrim.mate.lesson.model

import kotlin.reflect.KClass

enum class InteractiveKind(val parametersType: KClass<out InteractiveParameters>) {
    FUNCTION_EXPLORER(FunctionExplorerParameters::class);

    companion object {

        fun of(parameters: InteractiveParameters): InteractiveKind =
            entries.first { it.parametersType.isInstance(parameters) }
    }
}
