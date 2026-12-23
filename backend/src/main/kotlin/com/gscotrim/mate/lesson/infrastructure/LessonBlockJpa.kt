package com.gscotrim.mate.lesson.infrastructure

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "lesson_blocks")
class LessonBlockJpa(
    @Id
    val id: UUID,
    @Column(name = "lesson_id", nullable = false)
    val lessonId: UUID,
    @Column(name = "block_key", nullable = false)
    val blockKey: String,
    @Column(name = "order_index", nullable = false)
    val orderIndex: Int,
    @Column(nullable = false)
    val type: String,
    @Column(name = "content_markdown")
    val contentMarkdown: String?,
    @Column(name = "exercise_id")
    val exerciseId: UUID?,
    @Column(name = "interactive_spec")
    val interactiveSpec: String? = null
)
