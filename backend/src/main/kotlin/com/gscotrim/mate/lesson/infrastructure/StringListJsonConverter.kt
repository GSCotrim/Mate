package com.gscotrim.mate.lesson.infrastructure

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter
import org.slf4j.LoggerFactory

@Converter
class StringListJsonConverter : AttributeConverter<List<String>, String> {

    override fun convertToDatabaseColumn(attribute: List<String>?): String =
        objectMapper.writeValueAsString(attribute ?: emptyList<String>())

    override fun convertToEntityAttribute(dbData: String?): List<String> {
        if (dbData.isNullOrBlank()) {
            return emptyList()
        }
        return runCatching { objectMapper.readValue(dbData, stringListType) }
            .onFailure { failure ->
                logger.warn("Malformed string-list JSON in DB column; defaulting to empty list", failure)
            }
            .getOrDefault(emptyList())
    }

    private companion object {
        val logger = LoggerFactory.getLogger(StringListJsonConverter::class.java)
        val objectMapper = ObjectMapper()
        val stringListType = object : TypeReference<List<String>>() {}
    }
}
