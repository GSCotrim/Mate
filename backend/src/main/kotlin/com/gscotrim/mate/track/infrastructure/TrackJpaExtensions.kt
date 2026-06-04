package com.gscotrim.mate.track.infrastructure

import com.gscotrim.mate.track.model.Track

fun TrackJpa.toTrack() = Track(id, subjectId, title, description, orderIndex)
