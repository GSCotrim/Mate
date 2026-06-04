package com.gscotrim.mate.content.repository

import com.gscotrim.mate.content.ContentTree

interface ContentSyncRepository {
    fun sync(tree: ContentTree)
}
