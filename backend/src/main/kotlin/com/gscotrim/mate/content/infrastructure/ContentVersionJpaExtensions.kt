package com.gscotrim.mate.content.infrastructure

import com.gscotrim.mate.content.model.ContentVersion

fun ContentVersionJpa.toContentVersion() = ContentVersion(
    id = id,
    version = version,
    releaseRef = releaseRef,
    bundleHash = bundleHash,
    loadedAt = loadedAt
)
