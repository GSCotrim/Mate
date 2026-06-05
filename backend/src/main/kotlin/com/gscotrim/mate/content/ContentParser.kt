package com.gscotrim.mate.content

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.gscotrim.mate.content.model.ContentBlock
import com.gscotrim.mate.content.model.ContentManifest
import org.springframework.stereotype.Component
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readText

@Component
class ContentParser(
    private val validator: ContentValidator = ContentValidator()
) {

    private val mapper = ObjectMapper(YAMLFactory()).registerKotlinModule()

    fun parse(bytes: ByteArray): ContentManifest {
        val manifest = mapper.readValue(bytes, ContentManifest::class.java)
        validateBlocks(manifest, yamlDir = null)
        validator.validate(manifest)
        return manifest
    }

    fun parse(yamlPath: Path): ContentManifest {
        val manifest = mapper.readValue(yamlPath.toFile(), ContentManifest::class.java)
        val yamlDir = yamlPath.parent
        validateBlocks(manifest, yamlDir)
        val resolved = resolveMarkdownFiles(manifest, yamlDir)
        validator.validate(resolved)
        return resolved
    }

    private fun validateBlocks(manifest: ContentManifest, yamlDir: Path?) {
        manifest.tracks.forEach { track ->
            track.lessons.forEach { lesson ->
                lesson.blocks.forEachIndexed { index, block ->
                    if (block.type.lowercase() == ContentBlock.TYPE_EXERCISE_PLACEHOLDER) {
                        if (block.placeholder == null) {
                            throw ContentValidationException(
                                "Exercise placeholder block at index $index in lesson '${lesson.slug}' is missing placeholder"
                            )
                        }
                    }
                    if (block.type.lowercase() == ContentBlock.TYPE_CONTENT) {
                        val hasInline = block.markdown != null
                        val hasFile = block.markdownFile != null
                        if (hasInline && hasFile) {
                            throw ContentValidationException(
                                "Content block at index $index in lesson '${lesson.slug}' specifies both 'markdown' and 'markdownFile' — use exactly one"
                            )
                        }
                        if (!hasInline && !hasFile) {
                            throw ContentValidationException(
                                "Content block at index $index in lesson '${lesson.slug}' must specify either 'markdown' or 'markdownFile'"
                            )
                        }
                        if (hasFile && yamlDir != null) {
                            val target = yamlDir.resolve(block.markdownFile!!)
                            if (!target.exists()) {
                                throw ContentValidationException(
                                    "Content block at index $index in lesson '${lesson.slug}' references markdownFile '${block.markdownFile}' which does not exist at '$target'"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun resolveMarkdownFiles(manifest: ContentManifest, yamlDir: Path): ContentManifest {
        return manifest.copy(
            tracks = manifest.tracks.map { track ->
                track.copy(
                    lessons = track.lessons.map { lesson ->
                        lesson.copy(
                            blocks = lesson.blocks.map { block ->
                                resolveBlock(block, yamlDir)
                            }
                        )
                    }
                )
            }
        )
    }

    private fun resolveBlock(block: ContentBlock, yamlDir: Path): ContentBlock {
        val markdownFile = block.markdownFile ?: return block
        val content = yamlDir.resolve(markdownFile).readText(Charsets.UTF_8)
        return block.copy(markdown = content, markdownFile = null)
    }
}
