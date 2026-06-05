package com.gscotrim.mate.lesson.infrastructure

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class StringListJsonConverterTest {

    private val converter = StringListJsonConverter()

    @Test
    fun `serializes a list to a json array string`() {
        assertThat(converter.convertToDatabaseColumn(listOf("enem", "quimica")))
            .isEqualTo("""["enem","quimica"]""")
    }

    @Test
    fun `serializes null and empty to an empty json array`() {
        assertThat(converter.convertToDatabaseColumn(null)).isEqualTo("[]")
        assertThat(converter.convertToDatabaseColumn(emptyList())).isEqualTo("[]")
    }

    @Test
    fun `round-trips values including accents and special characters`() {
        val original = listOf("Função quadrática", "a > 0 → \"mínimo\"")
        val column = converter.convertToDatabaseColumn(original)

        assertThat(converter.convertToEntityAttribute(column)).isEqualTo(original)
    }

    @Test
    fun `reads null or blank column as an empty list`() {
        assertThat(converter.convertToEntityAttribute(null)).isEmpty()
        assertThat(converter.convertToEntityAttribute("")).isEmpty()
        assertThat(converter.convertToEntityAttribute("   ")).isEmpty()
    }

    @Test
    fun `reads malformed column as an empty list rather than throwing`() {
        assertThat(converter.convertToEntityAttribute("not json")).isEmpty()
    }
}
