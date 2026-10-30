package com.gscotrim.mate.content.ingest

fun interface ReleaseDownloader {
    fun download(version: String): ReleaseArchive
}
