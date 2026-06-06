package com.gscotrim.mate.content

import com.gscotrim.mate.content.model.ContentManifest
import com.gscotrim.mate.lesson.repository.MediaAssetLookup
import org.springframework.stereotype.Component

@Component
class MediaReferenceValidator(
    private val mediaAssetLookup: MediaAssetLookup
) {

    fun validate(manifest: ContentManifest) {
        val referencedKeys = extractKeys(manifest)
        if (referencedKeys.isEmpty()) {
            return
        }
        val confirmedKeys = mediaAssetLookup.findConfirmed(referencedKeys).map { it.storageKey }.toSet()
        val missingKeys = referencedKeys - confirmedKeys
        if (missingKeys.isNotEmpty()) {
            throw ContentValidationException(
                "Unknown or unconfirmed media references: ${missingKeys.sorted().joinToString(", ")}"
            )
        }
    }

    private fun extractKeys(manifest: ContentManifest): Set<String> {
        val bodies = manifest.tracks.flatMap { track ->
            track.lessons.flatMap { lesson ->
                lesson.blocks.flatMap { block ->
                    listOfNotNull(block.markdown, block.exercise?.prompt)
                }
            }
        }
        return bodies
            .flatMap { body -> MEDIA_TOKEN_PATTERN.findAll(body).map { it.groupValues[1] } }
            .toSet()
    }

    companion object {
        private val MEDIA_TOKEN_PATTERN = Regex("""mate-media:([A-Za-z0-9/._-]+)""")
    }
}
