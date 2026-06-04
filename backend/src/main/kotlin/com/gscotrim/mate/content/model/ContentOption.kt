package com.gscotrim.mate.content.model

data class ContentOption(
    val text: String,
    val correct: Boolean,
    val feedback: String? = null
)
