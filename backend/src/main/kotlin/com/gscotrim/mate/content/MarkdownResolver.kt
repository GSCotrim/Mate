package com.gscotrim.mate.content

import com.gscotrim.mate.content.model.ContentBlock
import com.gscotrim.mate.content.model.ContentManifest
import org.springframework.stereotype.Component
import java.nio.file.Path
import kotlin.io.path.readText

@Component
class MarkdownResolver {

    fun resolve(manifest: ContentManifest, yamlDir: Path): ContentManifest {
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
        val target = ContentPaths.resolveWithin(yamlDir, markdownFile)
        val content = target.readText(Charsets.UTF_8)
        return block.copy(markdown = content, markdownFile = null)
    }
}
