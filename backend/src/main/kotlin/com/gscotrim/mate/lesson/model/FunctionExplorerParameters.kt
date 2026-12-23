package com.gscotrim.mate.lesson.model

private const val FIELD_COEFFICIENTS = "coefficients"
private const val FIELD_VIEWPORT = "viewport"
private const val NAME_SEPARATOR = ", "
private const val MESSAGE_NO_RANGE = "at least one coefficient must have a range"

data class FunctionExplorerParameters(
    val family: FunctionFamily,
    val coefficients: Map<String, FunctionCoefficient>,
    val viewport: PlotViewport
) : InteractiveParameters {

    override fun violations(): List<SpecViolation> =
        coefficientSetViolations() + coefficientViolations() + viewport.violations().under(FIELD_VIEWPORT)

    private fun coefficientSetViolations(): List<SpecViolation> =
        listOfNotNull(
            SpecViolation(FIELD_COEFFICIENTS, unexpectedNamesMessage())
                .takeIf { coefficients.keys != family.coefficientNames.toSet() },
            SpecViolation(FIELD_COEFFICIENTS, MESSAGE_NO_RANGE)
                .takeIf { coefficients.values.none { it.range != null } }
        )

    private fun unexpectedNamesMessage(): String =
        "family ${family.name} requires exactly ${family.coefficientNames.joinToString(NAME_SEPARATOR)} " +
            "(found ${coefficients.keys.joinToString(NAME_SEPARATOR)})"

    private fun coefficientViolations(): List<SpecViolation> =
        coefficients.flatMap { (name, coefficient) ->
            coefficient.violations().under(name).under(FIELD_COEFFICIENTS)
        }
}
