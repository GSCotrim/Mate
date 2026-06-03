package com.gscotrim.mate.user.infrastructure

import com.gscotrim.mate.user.model.ExternalAccount
import com.gscotrim.mate.user.model.Provider
import com.gscotrim.mate.user.repository.ExternalAccountRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class ExternalAccountRepositoryImpl(
    private val externalAccountJpaRepository: ExternalAccountJpaRepository
) : ExternalAccountRepository {

    override fun findUserIdBy(provider: Provider, subjectId: String): UUID? {
        return externalAccountJpaRepository.findByProviderAndSubjectId(provider.storageValue, subjectId)?.userId
    }

    override fun save(account: ExternalAccount) {
        externalAccountJpaRepository.saveAndFlush(
            ExternalAccountJpa(
                userId = account.userId,
                provider = account.provider.storageValue,
                subjectId = account.subjectId,
            )
        )
    }
}
