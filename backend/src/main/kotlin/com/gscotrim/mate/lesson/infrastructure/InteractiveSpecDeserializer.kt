package com.gscotrim.mate.lesson.infrastructure

import com.fasterxml.jackson.annotation.JsonSetter
import com.fasterxml.jackson.annotation.Nulls
import com.fasterxml.jackson.core.JsonParser
import com.fasterxml.jackson.databind.DeserializationContext
import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.JsonDeserializer
import com.fasterxml.jackson.databind.JsonMappingException
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.MapperFeature
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.json.JsonMapper
import com.fasterxml.jackson.module.kotlin.kotlinModule
import com.gscotrim.mate.lesson.model.InteractiveKind
import com.gscotrim.mate.lesson.model.InteractiveParameters
import com.gscotrim.mate.lesson.model.InteractiveSpec

class InteractiveSpecDeserializer(
    private val parametersMapper: ObjectMapper = authoringMapper
) : JsonDeserializer<InteractiveSpec>() {

    override fun deserialize(parser: JsonParser, context: DeserializationContext): InteractiveSpec {
        val envelope = parser.codec.readTree<JsonNode>(parser)
        if (!envelope.isObject) {
            reject(context, MESSAGE_NOT_AN_OBJECT)
        }
        val kind = readKind(envelope, context)
        val parametersNode = readParametersNode(envelope, context)
        rejectUnknownFields(envelope, context)
        val prompt = readPrompt(envelope, context)
        return InteractiveSpec(prompt, bindParameters(parametersNode, kind))
    }

    private fun readKind(envelope: JsonNode, context: DeserializationContext): InteractiveKind {
        val kindNode = envelope.get(FIELD_KIND)
        if (kindNode == null || kindNode.isNull) {
            reject(context, MESSAGE_KIND_REQUIRED)
        }
        val declaredKind = kindNode.asText()
        return InteractiveKind.entries.firstOrNull { it.name.equals(declaredKind, ignoreCase = true) }
            ?: reject(context, "Unknown interactive kind '$declaredKind' (known: $KNOWN_KINDS)")
    }

    private fun readParametersNode(envelope: JsonNode, context: DeserializationContext): JsonNode {
        val parametersNode = envelope.get(FIELD_PARAMETERS)
        if (parametersNode == null || !parametersNode.isObject) {
            reject(context, MESSAGE_PARAMETERS_REQUIRED)
        }
        return parametersNode
    }

    private fun rejectUnknownFields(envelope: JsonNode, context: DeserializationContext) {
        if (!parametersMapper.isEnabled(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)) {
            return
        }
        envelope.fieldNames().asSequence().firstOrNull { it !in ENVELOPE_FIELDS }?.let { unknownField ->
            reject(context, "Unknown field '$unknownField' in interactive (allowed: $ALLOWED_FIELDS)")
        }
    }

    private fun readPrompt(envelope: JsonNode, context: DeserializationContext): String? {
        val promptNode = envelope.get(FIELD_PROMPT)
        if (promptNode == null || promptNode.isNull) {
            return null
        }
        if (!promptNode.isTextual) {
            reject(context, MESSAGE_PROMPT_NOT_TEXT)
        }
        return promptNode.asText()
    }

    private fun bindParameters(parametersNode: JsonNode, kind: InteractiveKind): InteractiveParameters =
        try {
            parametersMapper.treeToValue(parametersNode, kind.parametersType.java)
        } catch (exception: JsonMappingException) {
            throw JsonMappingException.wrapWithPath(exception, InteractiveSpec::class.java, FIELD_PARAMETERS)
        }

    private fun reject(context: DeserializationContext, message: String): Nothing =
        context.reportInputMismatch(InteractiveSpec::class.java, message)

    companion object {

        private const val FIELD_KIND = "kind"
        private const val FIELD_PROMPT = "prompt"
        private const val FIELD_PARAMETERS = "parameters"
        private const val LIST_SEPARATOR = ", "
        private const val MESSAGE_NOT_AN_OBJECT = "interactive must be an object"
        private const val MESSAGE_KIND_REQUIRED = "interactive.kind is required"
        private const val MESSAGE_PARAMETERS_REQUIRED = "interactive.parameters is required and must be an object"
        private const val MESSAGE_PROMPT_NOT_TEXT = "interactive.prompt must be text"
        private val ENVELOPE_FIELDS = listOf(FIELD_KIND, FIELD_PROMPT, FIELD_PARAMETERS)
        private val ALLOWED_FIELDS = ENVELOPE_FIELDS.joinToString(LIST_SEPARATOR)
        private val KNOWN_KINDS = InteractiveKind.entries.joinToString(LIST_SEPARATOR) { it.name.lowercase() }

        internal val authoringMapper: ObjectMapper = buildParametersMapper(failOnUnknownProperties = true)
        internal val storageMapper: ObjectMapper = buildParametersMapper(failOnUnknownProperties = false)

        private fun buildParametersMapper(failOnUnknownProperties: Boolean): ObjectMapper =
            JsonMapper.builder()
                .addModule(kotlinModule())
                .enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS)
                .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
                .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
                .enable(DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS)
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, failOnUnknownProperties)
                .defaultSetterInfo(JsonSetter.Value.forContentNulls(Nulls.FAIL))
                .build()
    }
}
