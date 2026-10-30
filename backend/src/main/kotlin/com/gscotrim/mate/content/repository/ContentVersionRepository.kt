package com.gscotrim.mate.content.repository

import com.gscotrim.mate.content.model.ContentVersion

interface ContentVersionRepository {
    fun append(version: ContentVersion)
    fun findLatest(): ContentVersion?
}
