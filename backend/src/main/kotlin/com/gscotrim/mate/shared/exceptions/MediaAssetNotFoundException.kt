package com.gscotrim.mate.shared.exceptions

import java.util.UUID

class MediaAssetNotFoundException(mediaAssetId: UUID) : RuntimeException("Media asset not found: $mediaAssetId")
