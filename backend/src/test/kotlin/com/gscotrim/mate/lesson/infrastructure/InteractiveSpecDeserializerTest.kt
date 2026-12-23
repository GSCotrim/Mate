package com.gscotrim.mate.lesson.infrastructure

import com.fasterxml.jackson.databind.JsonMappingException
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.json.JsonMapper
import com.fasterxml.jackson.databind.module.SimpleModule
import com.gscotrim.mate.lesson.model.InteractiveSpec
import com.gscotrim.mate.lesson.model.InteractiveSpecSamples
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class InteractiveSpecDeserializerTest {

    private val authoring = mapperWith(InteractiveSpecDeserializer())
    private val storage = mapperWith(InteractiveSpecDeserializer(InteractiveSpecDeserializer.storageMapper))

    private fun mapperWith(deserializer: InteractiveSpecDeserializer): ObjectMapper =
        JsonMapper.builder()
            .addModule(SimpleModule().addDeserializer(InteractiveSpec::class.java, deserializer))
            .build()

    private fun envelope(
        kind: String = "\"kind\": \"FUNCTION_EXPLORER\",",
        prompt: String = "\"prompt\": \"${InteractiveSpecSamples.PROMPT}\",",
        parameters: String = "\"parameters\": ${parameters()}",
        extra: String = ""
    ): String = "{ $kind $prompt $extra $parameters }"

    private fun parameters(
        family: String = "\"family\": \"LINEAR\",",
        coefficientA: String = "\"a\": { \"value\": 1, \"range\": { \"min\": -3, \"max\": 3, \"step\": 0.5 } }",
        coefficientB: String = "\"b\": { \"value\": 0 }",
        viewport: String = "\"viewport\": { \"x\": { \"min\": -6, \"max\": 6 }, \"y\": { \"min\": -6, \"max\": 6 } }",
        extra: String = ""
    ): String = "{ $family \"coefficients\": { $coefficientA, $coefficientB }, $extra $viewport }"

    private fun read(mapper: ObjectMapper, json: String): InteractiveSpec =
        mapper.readValue(json, InteractiveSpec::class.java)

    private fun failure(mapper: ObjectMapper, json: String): String =
        assertThrows<JsonMappingException> { read(mapper, json) }.message!!

    @Test
    fun `a complete envelope binds to the typed spec`() {
        assertEquals(InteractiveSpecSamples.slopeExplorer(), read(authoring, envelope()))
    }

    @Test
    fun `kind and family are case-insensitive`() {
        val json = envelope(
            kind = "\"kind\": \"function_explorer\",",
            parameters = "\"parameters\": ${parameters(family = "\"family\": \"linear\",")}"
        )

        assertEquals(InteractiveSpecSamples.slopeExplorer(), read(authoring, json))
    }

    @Test
    fun `a scalar or a list is not an object`() {
        assertTrue(failure(authoring, "\"text\"").contains("interactive must be an object"))
        assertTrue(failure(authoring, "[]").contains("interactive must be an object"))
    }

    @Test
    fun `kind is required`() {
        assertTrue(failure(authoring, envelope(kind = "")).contains("interactive.kind is required"))
        assertTrue(failure(authoring, envelope(kind = "\"kind\": null,")).contains("interactive.kind is required"))
    }

    @Test
    fun `an unknown kind names the value and the known kinds`() {
        assertTrue(
            failure(authoring, envelope(kind = "\"kind\": \"unit_circle\","))
                .contains("Unknown interactive kind 'unit_circle' (known: function_explorer)")
        )
    }

    @Test
    fun `parameters is required and must be an object`() {
        val message = "interactive.parameters is required and must be an object"

        assertTrue(failure(authoring, "{ \"kind\": \"FUNCTION_EXPLORER\" }").contains(message))
        assertTrue(failure(authoring, envelope(parameters = "\"parameters\": 3")).contains(message))
        assertTrue(failure(authoring, envelope(parameters = "\"parameters\": null")).contains(message))
    }

    @Test
    fun `the authoring path rejects an unknown envelope field`() {
        assertTrue(
            failure(authoring, envelope(extra = "\"title\": \"x\","))
                .contains("Unknown field 'title' in interactive (allowed: kind, prompt, parameters)")
        )
    }

    @Test
    fun `a prompt that is not text is rejected on both paths`() {
        assertTrue(failure(authoring, envelope(prompt = "\"prompt\": 3,")).contains("interactive.prompt must be text"))
        assertTrue(failure(storage, envelope(prompt = "\"prompt\": 3,")).contains("interactive.prompt must be text"))
    }

    @Test
    fun `a null prompt and a null range are the same as absent`() {
        val json = envelope(
            prompt = "\"prompt\": null,",
            parameters = "\"parameters\": ${parameters(coefficientB = "\"b\": { \"value\": 0, \"range\": null }")}"
        )

        assertEquals(InteractiveSpecSamples.slopeExplorer(prompt = null), read(authoring, json))
        assertEquals(InteractiveSpecSamples.slopeExplorer(prompt = null), read(authoring, envelope(prompt = "")))
    }

    @Test
    fun `family is required and must be known`() {
        val missing = failure(authoring, envelope(parameters = "\"parameters\": ${parameters(family = "")}"))
        val unknown = failure(
            authoring,
            envelope(parameters = "\"parameters\": ${parameters(family = "\"family\": \"cubic\",")}")
        )

        assertTrue(missing.contains("family"))
        assertTrue(unknown.contains("family"))
        assertTrue(unknown.contains("cubic"))
    }

    @Test
    fun `a number is not an enum value on either path`() {
        val numericKind = envelope(kind = "\"kind\": 0,")
        val numericFamily = envelope(parameters = "\"parameters\": ${parameters(family = "\"family\": 0,")}")

        assertTrue(failure(authoring, numericKind).contains("Unknown interactive kind '0'"))
        assertTrue(failure(storage, numericKind).contains("Unknown interactive kind '0'"))
        assertTrue(failure(authoring, numericFamily).contains("family"))
        assertTrue(failure(storage, numericFamily).contains("family"))
    }

    @Test
    fun `an unknown field inside parameters fails with the path through parameters`() {
        val message = failure(
            authoring,
            envelope(
                parameters = "\"parameters\": ${
                    parameters(coefficientA = "\"a\": { \"value\": 1, \"rnge\": { \"min\": -3, \"max\": 3, \"step\": 0.5 } }")
                }"
            )
        )

        assertTrue(message.contains("rnge"))
        assertTrue(message.contains("InteractiveSpec[\"parameters\"]"))
        assertTrue(message.contains("[\"coefficients\"]"))
        assertTrue(message.contains("[\"a\"]"))
    }

    @Test
    fun `a missing number fails instead of becoming zero`() {
        val withoutRangeMin = parameters(
            coefficientA = "\"a\": { \"value\": 1, \"range\": { \"max\": 3, \"step\": 0.5 } }"
        )
        val withoutViewportMax = parameters(
            viewport = "\"viewport\": { \"x\": { \"min\": -6 }, \"y\": { \"min\": -6, \"max\": 6 } }"
        )

        assertTrue(failure(authoring, envelope(parameters = "\"parameters\": $withoutRangeMin")).contains("min"))
        assertTrue(failure(storage, envelope(parameters = "\"parameters\": $withoutViewportMax")).contains("max"))
    }

    @Test
    fun `a null number fails`() {
        val nullValue = parameters(coefficientB = "\"b\": { \"value\": null }")

        assertTrue(failure(authoring, envelope(parameters = "\"parameters\": $nullValue")).contains("value"))
    }

    @Test
    fun `text or a boolean where a number is required fails`() {
        val textValue = parameters(coefficientB = "\"b\": { \"value\": \"1\" }")
        val booleanValue = parameters(coefficientB = "\"b\": { \"value\": true }")

        assertTrue(failure(authoring, envelope(parameters = "\"parameters\": $textValue")).contains("value"))
        assertTrue(failure(authoring, envelope(parameters = "\"parameters\": $booleanValue")).contains("value"))
    }

    @Test
    fun `coefficients and viewport are required`() {
        val viewport = "\"viewport\": { \"x\": { \"min\": -6, \"max\": 6 }, \"y\": { \"min\": -6, \"max\": 6 } }"
        val withoutViewport = "{ \"family\": \"LINEAR\", \"coefficients\": {} }"
        val withoutCoefficients = "{ \"family\": \"LINEAR\", $viewport }"

        assertTrue(failure(authoring, envelope(parameters = "\"parameters\": $withoutViewport")).contains("viewport"))
        assertTrue(
            failure(authoring, envelope(parameters = "\"parameters\": $withoutCoefficients")).contains("coefficients")
        )
    }

    @Test
    fun `a null coefficient entry fails at binding with the entry path on both paths`() {
        val nullEntry = envelope(parameters = "\"parameters\": ${parameters(coefficientB = "\"b\": null")}")

        listOf(authoring, storage).forEach { mapper ->
            val message = failure(mapper, nullEntry)
            assertTrue(message.contains("[\"coefficients\"]"))
            assertTrue(message.contains("[\"b\"]"))
        }
    }

    @Test
    fun `the storage path ignores unknown fields in the envelope and inside parameters`() {
        val json = envelope(
            extra = "\"hint\": \"later\",",
            parameters = "\"parameters\": ${parameters(extra = "\"grid\": true,")}"
        )

        assertEquals(InteractiveSpecSamples.slopeExplorer(), read(storage, json))
    }
}
