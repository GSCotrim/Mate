package com.gscotrim.mate.lesson.model

object InteractiveSpecSamples {

    const val PROMPT = "Arraste o controle e observe como a muda a reta."

    fun slopeExplorer(prompt: String? = PROMPT): InteractiveSpec =
        InteractiveSpec(prompt = prompt, parameters = slopeExplorerParameters())

    fun slopeExplorerParameters(): FunctionExplorerParameters =
        FunctionExplorerParameters(
            family = FunctionFamily.LINEAR,
            coefficients = linkedMapOf(
                "a" to FunctionCoefficient(1.0, CoefficientRange(-3.0, 3.0, 0.5)),
                "b" to FunctionCoefficient(0.0, null)
            ),
            viewport = PlotViewport(AxisRange(-6.0, 6.0), AxisRange(-6.0, 6.0))
        )
}
