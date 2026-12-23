package com.gscotrim.mate.lesson.model

private const val FIELD_PROMPT = "prompt"
private const val FIELD_PARAMETERS = "parameters"
private const val LINE_FEED = '\n'
private const val CARRIAGE_RETURN = '\r'
private const val MESSAGE_BLANK = "must not be blank"
private const val MESSAGE_NOT_SINGLE_LINE = "must be a single line"
private const val MESSAGE_TOO_LONG = "must have at most ${InteractiveSpec.MAXIMUM_PROMPT_LENGTH} characters"

data class InteractiveSpec(val prompt: String?, val parameters: InteractiveParameters) {

    val kind: InteractiveKind
        get() = InteractiveKind.of(parameters)

    fun violations(): List<SpecViolation> =
        promptViolations() + parameters.violations().under(FIELD_PARAMETERS)

    private fun promptViolations(): List<SpecViolation> {
        val text = prompt ?: return emptyList()
        return listOfNotNull(
            SpecViolation(FIELD_PROMPT, MESSAGE_BLANK).takeIf { text.isBlank() },
            SpecViolation(FIELD_PROMPT, MESSAGE_NOT_SINGLE_LINE)
                .takeIf { text.contains(LINE_FEED) || text.contains(CARRIAGE_RETURN) },
            SpecViolation(FIELD_PROMPT, MESSAGE_TOO_LONG).takeIf { text.length > MAXIMUM_PROMPT_LENGTH }
        )
    }

    companion object {
        const val MAXIMUM_PROMPT_LENGTH = 280
    }
}
