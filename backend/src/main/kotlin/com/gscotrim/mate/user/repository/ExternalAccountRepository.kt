package com.gscotrim.mate.user.repository

import com.gscotrim.mate.user.model.ExternalAccount
import java.util.UUID

interface ExternalAccountRepository {

    fun findUserIdBy(provider: String, subjectId: String): UUID?

    fun save(account: ExternalAccount)

}