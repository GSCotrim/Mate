package com.gscotrim.mate.content

import com.fasterxml.jackson.core.JsonParser
import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.gscotrim.mate.content.model.ContentManifest
import org.springframework.stereotype.Component
import java.nio.file.Path

@Component
class ContentParser(
    private val validator: ContentValidator = ContentValidator(),
    private val blockValidator: BlockStructureValidator = BlockStructureValidator(),
    private val resolver: MarkdownResolver = MarkdownResolver()
) {

    private val mapper = ObjectMapper(YAMLFactory())
        .registerKotlinModule()
        .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)

    fun parse(bytes: ByteArray): ContentManifest {
        val manifest = bind { mapper.readValue(bytes, ContentManifest::class.java) }
        blockValidator.validate(manifest, null)
        validator.validate(manifest)
        return manifest
    }

    fun parse(yamlPath: Path): ContentManifest {
        val manifest = bind { mapper.readValue(yamlPath.toFile(), ContentManifest::class.java) }
        val yamlDir = yamlPath.parent
        blockValidator.validate(manifest, yamlDir)
        val resolved = resolver.resolve(manifest, yamlDir)
        validator.validate(resolved)
        return resolved
    }

    private fun bind(readManifest: () -> ContentManifest): ContentManifest =
        try {
            readManifest()
        } catch (exception: JsonProcessingException) {
            throw ContentValidationException(INVALID_YAML_MESSAGE_PREFIX + exception.message, exception)
        }

    private companion object {
        const val INVALID_YAML_MESSAGE_PREFIX = "Invalid content YAML: "
    }
}
