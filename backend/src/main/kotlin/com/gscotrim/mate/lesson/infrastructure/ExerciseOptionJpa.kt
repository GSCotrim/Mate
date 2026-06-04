package com.gscotrim.mate.lesson.infrastructure

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "exercise_options")
class ExerciseOptionJpa(
    @Id
    val id: UUID,
    @Column(name = "exercise_id", nullable = false)
    val exerciseId: UUID,
    @Column(name = "order_index", nullable = false)
    val orderIndex: Int,
    @Column(nullable = false)
    val text: String,
    @Column(name = "is_correct", nullable = false)
    val isCorrect: Boolean,
    @Column
    val feedback: String?
)
