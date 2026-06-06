package com.gscotrim.mate.lesson.media

class SvgSanitizer {

    fun sanitize(svg: String): String {
        var sanitized = svg
        sanitized = SCRIPT_ELEMENT_PATTERN.replace(sanitized, "")
        sanitized = FOREIGN_OBJECT_PATTERN.replace(sanitized, "")
        sanitized = EVENT_HANDLER_ATTRIBUTE_PATTERN.replace(sanitized, "")
        sanitized = EXTERNAL_REFERENCE_ATTRIBUTE_PATTERN.replace(sanitized) { matchResult ->
            val attributeName = matchResult.groupValues[1]
            val reference = matchResult.groupValues[2]
                .ifEmpty { matchResult.groupValues[3] }
                .ifEmpty { matchResult.groupValues[4] }
            if (isLocalReference(reference)) matchResult.value else "$attributeName=\"\""
        }
        return sanitized
    }

    private fun isLocalReference(reference: String): Boolean =
        reference.startsWith(LOCAL_FRAGMENT_PREFIX)

    companion object {
        private const val LOCAL_FRAGMENT_PREFIX = "#"
        private val SCRIPT_ELEMENT_PATTERN =
            Regex("""<script\b[^>]*>.*?</script>|<script\b[^>]*/>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        private val FOREIGN_OBJECT_PATTERN =
            Regex("""<foreignObject\b[^>]*>.*?</foreignObject>|<foreignObject\b[^>]*/>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        private val EVENT_HANDLER_ATTRIBUTE_PATTERN =
            Regex("""\s+on[a-zA-Z]+\s*=\s*("[^"]*"|'[^']*'|[^\s>]+)""", RegexOption.IGNORE_CASE)
        private val EXTERNAL_REFERENCE_ATTRIBUTE_PATTERN =
            Regex("""(href|xlink:href)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""", RegexOption.IGNORE_CASE)
    }
}
