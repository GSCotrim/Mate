package com.gscotrim.mate.user.security

import com.gscotrim.mate.user.model.ExternalUserInfo
import com.gscotrim.mate.user.model.Platform

interface ExternalIdentityExchanger {
    fun exchange(platform: Platform, code: String, codeVerifier: String): ExternalUserInfo
}