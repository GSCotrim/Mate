package com.gscotrim.mate.content.model.dto

import com.gscotrim.mate.content.business.IngestOutcome
import com.gscotrim.mate.content.business.IngestResult

fun IngestResult.toResponse(): ContentIngestResponse =
    ContentIngestResponse(status.toLabel(), version)

private fun IngestOutcome.toLabel(): String =
    when (this) {
        IngestOutcome.SYNCED -> STATUS_SYNCED
        IngestOutcome.UNCHANGED -> STATUS_UNCHANGED
    }

private const val STATUS_SYNCED = "synced"
private const val STATUS_UNCHANGED = "unchanged"
