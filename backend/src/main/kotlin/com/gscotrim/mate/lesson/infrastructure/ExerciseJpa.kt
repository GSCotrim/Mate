package com.gscotrim.mate.lesson.infrastructure

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "exercises")
class ExerciseJpa(
    @Id
    val id: UUID,
    @Column(nullable = false)
    val type: String,
    @Column(nullable = false)
    val prompt: String,
    @Column(nullable = false)
    val difficulty: String,
    @Column(name = "topic_id")
    val topicId: UUID?,
    @Column(name = "source_exam")
    val sourceExam: String?,
    @Column(name = "source_year")
    val sourceYear: Int?,
    @Column(name = "source_ref")
    val sourceRef: String?,
    @Column
    val explanation: String?,
    @Column(name = "correct_answer")
    val correctAnswer: String?
)
