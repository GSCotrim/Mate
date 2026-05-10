package com.gscotrim.mate.user.infrastructure

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table
import org.hibernate.annotations.CreationTimestamp
import java.io.Serializable
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "external_accounts")
@IdClass(ExternalAccountJpaId::class)
class ExternalAccountJpa(
    @Column(name = "user_id", nullable = false)
    val userId: UUID,
    @Id
    @Column(nullable = false)
    val provider: String,
    @Id
    @Column(name = "subject_id", nullable = false)
    val subjectId: String,
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant = Instant.EPOCH
)

data class ExternalAccountJpaId(
    val provider: String = "",
    val subjectId: String = "",
) : Serializable