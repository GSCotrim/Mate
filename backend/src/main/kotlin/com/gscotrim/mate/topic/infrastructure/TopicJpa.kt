package com.gscotrim.mate.topic.infrastructure

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "topics")
class TopicJpa(
    @Id
    val id: UUID,
    @Column(name = "subject_id", nullable = false)
    val subjectId: UUID,
    @Column(name = "parent_id")
    val parentId: UUID?,
    @Column(nullable = false)
    val name: String,
    @Column(name = "order_index", nullable = false)
    val orderIndex: Int,
    @Column(name = "official_ref")
    val officialRef: String?
)
