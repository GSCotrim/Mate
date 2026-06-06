package com.gscotrim.mate.lesson.repository

import com.gscotrim.mate.lesson.model.MediaAsset

interface MediaAssetLookup {

    fun isConfirmed(key: String): Boolean

    fun findConfirmed(keys: Collection<String>): List<MediaAsset>
}
