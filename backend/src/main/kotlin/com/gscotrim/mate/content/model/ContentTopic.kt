package com.gscotrim.mate.content.model

data class ContentTopic(
    val slug: String,
    val name: String,
    val parent: String? = null
)
