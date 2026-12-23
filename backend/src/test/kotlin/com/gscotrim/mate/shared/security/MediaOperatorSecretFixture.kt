package com.gscotrim.mate.shared.security

object MediaOperatorSecretFixture {
    const val SECRET = "operator-secret-for-tests-0123456789abcdef0123456789abcdef-64chr"
    const val WRONG_SECRET = "mistaken-secret-for-tests-0123456789abcdef0123456789abcdef-64chr"
    const val SECRET_PROPERTY = "app.media.operator-secret=$SECRET"
}
