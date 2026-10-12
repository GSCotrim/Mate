package com.gscotrim.mate.shared.observability

import io.sentry.protocol.User
import io.sentry.spring.jakarta.SentryUserProvider
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class AuthenticatedSentryUserProvider : SentryUserProvider {

    override fun provideUser(): User? {
        val principal = SecurityContextHolder.getContext().authentication?.principal
        if (principal !is UUID) {
            return null
        }
        return User().apply { id = principal.toString() }
    }
}
