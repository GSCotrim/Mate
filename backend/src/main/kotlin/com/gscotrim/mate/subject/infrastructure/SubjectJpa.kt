package com.gscotrim.mate.subject.infrastructure

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "subjects")
class SubjectJpa(
    @Id
    val id: UUID,
    @Column(nullable = false)
    val name: String,
    @Column
    val description: String?,
    @Column(name = "order_index", nullable = false)
    val orderIndex: Int
)
