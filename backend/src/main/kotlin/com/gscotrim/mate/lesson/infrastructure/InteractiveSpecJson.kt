package com.gscotrim.mate.lesson.infrastructure

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.json.JsonMapper
import com.fasterxml.jackson.databind.module.SimpleModule
import com.fasterxml.jackson.module.kotlin.kotlinModule
import com.gscotrim.mate.lesson.model.InteractiveSpec

object InteractiveSpecJson {

    private val mapper: ObjectMapper = JsonMapper.builder()
        .addModule(kotlinModule())
        .addModule(
            SimpleModule().addDeserializer(
                InteractiveSpec::class.java,
                InteractiveSpecDeserializer(InteractiveSpecDeserializer.storageMapper)
            )
        )
        .build()

    fun encode(spec: InteractiveSpec): String = mapper.writeValueAsString(spec)

    fun decode(json: String): InteractiveSpec = mapper.readValue(json, InteractiveSpec::class.java)
}
