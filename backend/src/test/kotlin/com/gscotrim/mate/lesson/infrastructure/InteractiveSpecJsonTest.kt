package com.gscotrim.mate.lesson.infrastructure

import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import com.gscotrim.mate.lesson.model.InteractiveSpecSamples
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class InteractiveSpecJsonTest {

    private val json = ObjectMapper()

    @Test
    fun `encode then decode returns an equal spec`() {
        val spec = InteractiveSpecSamples.slopeExplorer()

        assertEquals(spec, InteractiveSpecJson.decode(InteractiveSpecJson.encode(spec)))
    }

    @Test
    fun `encode writes the derived kind in upper case and no violations property`() {
        val tree = json.readTree(InteractiveSpecJson.encode(InteractiveSpecSamples.slopeExplorer()))

        assertEquals("FUNCTION_EXPLORER", tree.get("kind").asText())
        assertEquals("LINEAR", tree.get("parameters").get("family").asText())
        assertEquals(setOf("kind", "prompt", "parameters"), tree.fieldNames().asSequence().toSet())
        assertFalse(tree.toString().contains("violations"))
    }

    @Test
    fun `an absent prompt and a fixed coefficient round-trip as explicit nulls`() {
        val spec = InteractiveSpecSamples.slopeExplorer(prompt = null)

        val tree = json.readTree(InteractiveSpecJson.encode(spec))

        assertTrue(tree.has("prompt") && tree.get("prompt").isNull)
        val fixedCoefficient = tree.get("parameters").get("coefficients").get("b")
        assertTrue(fixedCoefficient.has("range") && fixedCoefficient.get("range").isNull)
        assertEquals(spec, InteractiveSpecJson.decode(tree.toString()))
    }

    @Test
    fun `a stored spec with unknown extra fields decodes to the same spec as without them`() {
        val spec = InteractiveSpecSamples.slopeExplorer()
        val stored = json.readTree(InteractiveSpecJson.encode(spec)) as ObjectNode
        stored.put("hint", "added by a newer writer")
        (stored.get("parameters") as ObjectNode).put("grid", true)

        assertEquals(spec, InteractiveSpecJson.decode(stored.toString()))
    }

    @Test
    fun `an unknown kind fails to decode`() {
        val stored = InteractiveSpecJson.encode(InteractiveSpecSamples.slopeExplorer())
            .replace("FUNCTION_EXPLORER", "UNIT_CIRCLE")

        assertThrows<JsonProcessingException> { InteractiveSpecJson.decode(stored) }
    }

    @Test
    fun `a missing number fails to decode`() {
        val stored = json.readTree(InteractiveSpecJson.encode(InteractiveSpecSamples.slopeExplorer()))
        (stored.get("parameters").get("viewport").get("x") as ObjectNode).remove("max")

        assertThrows<JsonProcessingException> { InteractiveSpecJson.decode(stored.toString()) }
    }

    @Test
    fun `a null coefficient entry fails to decode`() {
        val stored = json.readTree(InteractiveSpecJson.encode(InteractiveSpecSamples.slopeExplorer()))
        (stored.get("parameters").get("coefficients") as ObjectNode).putNull("b")

        assertThrows<JsonProcessingException> { InteractiveSpecJson.decode(stored.toString()) }
    }

    @Test
    fun `malformed json fails to decode`() {
        assertThrows<JsonProcessingException> { InteractiveSpecJson.decode("{ not json") }
    }

    @Test
    fun `stored json equals the interactive object of the api fixture`() {
        val fixture = json.readTree(javaClass.getResource(INTERACTIVE_FIXTURE)!!.readText())
        val apiInteractive = fixture.get("blocks").get(0).get("interactive")

        val stored = json.readTree(InteractiveSpecJson.encode(InteractiveSpecSamples.slopeExplorer()))

        assertEquals(apiInteractive, stored)
    }

    private companion object {
        const val INTERACTIVE_FIXTURE = "/fixtures/lesson-with-interactive-block.json"
    }
}
