package com.gscotrim.mate.lesson.infrastructure

import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "lessons")
class LessonJpa(
    @Id
    val id: UUID,
    @Column(name = "track_id", nullable = false)
    val trackId: UUID,
    @Column(nullable = false)
    val title: String,
    @Column
    val description: String?,
    @Column(name = "order_index", nullable = false)
    val orderIndex: Int,
    @Convert(converter = StringListJsonConverter::class)
    @Column(nullable = false)
    val tags: List<String> = emptyList(),
    @Convert(converter = StringListJsonConverter::class)
    @Column(nullable = false)
    val summary: List<String> = emptyList()
)
