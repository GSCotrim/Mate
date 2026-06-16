package com.gscotrim.mate.user.security

import com.gscotrim.mate.user.model.ExternalUserInfo

interface ExternalIdentityVerifier {
    fun verify(idToken: String): ExternalUserInfo
}
