package com.gscotrim.mate.lesson.infrastructure

import com.gscotrim.mate.lesson.model.MediaAsset
import com.gscotrim.mate.lesson.model.MediaAssetStatus

fun MediaAssetJpa.toMediaAsset() = MediaAsset(
    id = id,
    storageKey = storageKey,
    contentType = contentType,
    byteSize = byteSize,
    checksum = checksum,
    width = width,
    height = height,
    altText = altText,
    status = MediaAssetStatus.valueOf(status),
    createdAt = createdAt
)

fun MediaAsset.toJpa() = MediaAssetJpa(
    id = id,
    storageKey = storageKey,
    contentType = contentType,
    byteSize = byteSize,
    checksum = checksum,
    width = width,
    height = height,
    altText = altText,
    status = status.name,
    createdAt = createdAt
)
