package com.gscotrim.mate.shared.exceptions

import java.util.UUID

class TrackNotFoundException(trackId: UUID) : RuntimeException("Track not found: $trackId")
