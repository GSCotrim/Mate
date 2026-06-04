package com.gscotrim.mate.content.model

data class ContentManifest(
    val subject: ContentSubject,
    val topics: List<ContentTopic> = emptyList(),
    val tracks: List<ContentTrack> = emptyList()
)
