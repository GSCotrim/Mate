package com.gscotrim.mate.user.infrastructure

import com.gscotrim.mate.user.model.ExternalAccount
import com.gscotrim.mate.user.repository.ExternalAccountRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class ExternalAccountRepositoryImpl(
    private val externalAccountJpaRepository: ExternalAccountJpaRepository
) : ExternalAccountRepository {

    override fun findUserIdBy(provider: String, subjectId: String): UUID? {
        return externalAccountJpaRepository.findByProviderAndSubjectId(provider, subjectId)?.userId
    }

    override fun save(account: ExternalAccount) {
        externalAccountJpaRepository.saveAndFlush(
            ExternalAccountJpa(
                userId = account.userId,
                provider = account.provider,
                subjectId = account.subjectId,
            )
        )
    }
}
