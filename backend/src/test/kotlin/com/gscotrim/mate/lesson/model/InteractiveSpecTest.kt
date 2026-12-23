package com.gscotrim.mate.lesson.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class InteractiveSpecTest {

    @Test
    fun `a valid spec with and without a prompt has no violation`() {
        assertEquals(emptyList<SpecViolation>(), InteractiveSpecSamples.slopeExplorer().violations())
        assertEquals(emptyList<SpecViolation>(), InteractiveSpecSamples.slopeExplorer(prompt = null).violations())
    }

    @Test
    fun `kind is derived from the parameters class`() {
        assertEquals(InteractiveKind.FUNCTION_EXPLORER, InteractiveSpecSamples.slopeExplorer().kind)
        assertEquals(FunctionExplorerParameters::class, InteractiveKind.FUNCTION_EXPLORER.parametersType)
    }

    @Test
    fun `a blank prompt is reported`() {
        assertEquals(
            listOf("prompt: must not be blank"),
            InteractiveSpecSamples.slopeExplorer(prompt = "   ").violations().map { it.text() }
        )
    }

    @Test
    fun `a prompt with a line break is reported`() {
        assertEquals(
            listOf("prompt: must be a single line"),
            InteractiveSpecSamples.slopeExplorer(prompt = "Linha um\nLinha dois").violations().map { it.text() }
        )
    }

    @Test
    fun `a prompt longer than 280 characters is reported and exactly 280 is accepted`() {
        val longest = "a".repeat(InteractiveSpec.MAXIMUM_PROMPT_LENGTH)

        assertEquals(280, InteractiveSpec.MAXIMUM_PROMPT_LENGTH)
        assertEquals(emptyList<SpecViolation>(), InteractiveSpecSamples.slopeExplorer(prompt = longest).violations())
        assertEquals(
            listOf("prompt: must have at most 280 characters"),
            InteractiveSpecSamples.slopeExplorer(prompt = longest + "a").violations().map { it.text() }
        )
    }

    @Test
    fun `prompt violations keep the order blank then single line then length`() {
        val prompt = " ".repeat(InteractiveSpec.MAXIMUM_PROMPT_LENGTH) + "\n"

        assertEquals(
            listOf(
                "prompt: must not be blank",
                "prompt: must be a single line",
                "prompt: must have at most 280 characters"
            ),
            InteractiveSpecSamples.slopeExplorer(prompt = prompt).violations().map { it.text() }
        )
    }

    @Test
    fun `a composed spec reports every violation with its full path, prompt first and parameters in field order`() {
        val spec = InteractiveSpec(
            prompt = "",
            parameters = FunctionExplorerParameters(
                family = FunctionFamily.LINEAR,
                coefficients = linkedMapOf(
                    "a" to FunctionCoefficient(1.0, CoefficientRange(3.0, -3.0, 0.5)),
                    "b" to FunctionCoefficient(0.25, CoefficientRange(-4.0, 4.0, 1.0))
                ),
                viewport = PlotViewport(AxisRange(-6.0, 6.0), AxisRange(6.0, 6.0))
            )
        )

        assertEquals(
            listOf(
                "prompt: must not be blank",
                "parameters.coefficients.a.range: min must be less than max",
                "parameters.coefficients.b.value: must be min plus a whole multiple of step",
                "parameters.viewport.y: min must be less than max"
            ),
            spec.violations().map { it.text() }
        )
    }
}
