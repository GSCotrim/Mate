package com.gscotrim.mate.lesson.business

import com.gscotrim.mate.lesson.media.StoragePort
import com.gscotrim.mate.lesson.model.BlockType
import com.gscotrim.mate.lesson.model.FullLesson
import com.gscotrim.mate.lesson.model.MediaAsset
import com.gscotrim.mate.lesson.model.dto.MediaRef
import com.gscotrim.mate.lesson.repository.MediaAssetLookup
import org.springframework.stereotype.Service

@Service
class MediaUrlResolver(
    private val mediaAssetLookup: MediaAssetLookup,
    private val storagePort: StoragePort
) {

    fun resolve(fullLesson: FullLesson): List<MediaRef> {
        val keys = extractKeys(fullLesson)
        if (keys.isEmpty()) {
            return emptyList()
        }
        return mediaAssetLookup.findConfirmed(keys).map { it.toMediaRef() }
    }

    private fun extractKeys(fullLesson: FullLesson): Set<String> {
        val bodies = fullLesson.blocks.flatMap { block ->
            when (block.type) {
                BlockType.CONTENT -> listOfNotNull(block.contentMarkdown)
                BlockType.EXERCISE -> listOfNotNull(block.exercise?.prompt)
                BlockType.EXERCISE_PLACEHOLDER -> emptyList()
                BlockType.INTERACTIVE -> emptyList()
            }
        }
        return bodies
            .flatMap { body -> MEDIA_TOKEN_PATTERN.findAll(body).map { it.groupValues[1] } }
            .toSet()
    }

    private fun MediaAsset.toMediaRef(): MediaRef =
        MediaRef(
            key = storageKey,
            url = storagePort.presignGet(storageKey),
            contentType = contentType,
            altText = altText,
            width = width,
            height = height
        )

    companion object {
        private val MEDIA_TOKEN_PATTERN = Regex("""mate-media:([A-Za-z0-9/._-]+)""")
    }
}
