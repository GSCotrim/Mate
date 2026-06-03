package com.gscotrim.mate.user.infrastructure

import com.gscotrim.mate.user.model.ExternalAccount
import com.gscotrim.mate.user.model.Provider
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.UUID

class ExternalAccountRepositoryImplTest {

    private val externalAccountJpaRepository = mock<ExternalAccountJpaRepository>()
    private val repository = ExternalAccountRepositoryImpl(externalAccountJpaRepository)

    private val userId = UUID.randomUUID()

    @Test
    fun `findUserIdBy returns userId when account exists`() {
        val jpa = ExternalAccountJpa(userId = userId, provider = "google", subjectId = "sub-1")
        whenever(externalAccountJpaRepository.findByProviderAndSubjectId("google", "sub-1")).thenReturn(jpa)

        assertEquals(userId, repository.findUserIdBy(Provider.GOOGLE, "sub-1"))
    }

    @Test
    fun `findUserIdBy returns null when account does not exist`() {
        whenever(externalAccountJpaRepository.findByProviderAndSubjectId("google", "sub-1")).thenReturn(null)

        assertNull(repository.findUserIdBy(Provider.GOOGLE, "sub-1"))
    }

    @Test
    fun `save persists a new ExternalAccountJpa via JpaRepository`() {
        val account = ExternalAccount(userId = userId, provider = Provider.GOOGLE, subjectId = "sub-1")

        repository.save(account)

        val captor = argumentCaptor<ExternalAccountJpa>()
        verify(externalAccountJpaRepository).saveAndFlush(captor.capture())
        assertEquals(userId, captor.firstValue.userId)
        assertEquals("google", captor.firstValue.provider)
        assertEquals("sub-1", captor.firstValue.subjectId)
    }
}
