package com.gscotrim.mate.user.repository

import com.gscotrim.mate.user.model.ExternalAccount
import com.gscotrim.mate.user.model.Provider
import java.util.UUID

interface ExternalAccountRepository {

    fun findUserIdBy(provider: Provider, subjectId: String): UUID?

    fun save(account: ExternalAccount)

}