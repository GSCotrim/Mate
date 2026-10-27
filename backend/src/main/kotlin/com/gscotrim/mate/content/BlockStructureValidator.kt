package com.gscotrim.mate.content

import com.gscotrim.mate.content.model.ContentBlock
import com.gscotrim.mate.content.model.ContentManifest
import org.springframework.stereotype.Component
import java.nio.file.Path
import kotlin.io.path.exists

@Component
class BlockStructureValidator {

    fun validate(manifest: ContentManifest, yamlDir: Path?) {
        manifest.tracks.forEach { track ->
            track.lessons.forEach { lesson ->
                val seenKeys = mutableSetOf<String>()
                lesson.blocks.forEachIndexed { index, block ->
                    val rawKey = block.key
                    if (rawKey == null || !ContentIds.isValidKey(rawKey)) {
                        throw ContentValidationException(
                            "Block at index $index in lesson '${lesson.slug}' has a missing or invalid key " +
                                "(non-blank, no '${ContentIds.SEPARATOR}' or '${ContentIds.OPTION_INDEX_MARKER}'): '$rawKey'"
                        )
                    }
                    if (!seenKeys.add(ContentIds.canonicalKey(rawKey))) {
                        throw ContentValidationException(
                            "Duplicate block key '${ContentIds.canonicalKey(rawKey)}' in lesson '${lesson.slug}'"
                        )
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
                            val target = ContentPaths.resolveWithin(yamlDir, block.markdownFile!!)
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
}
