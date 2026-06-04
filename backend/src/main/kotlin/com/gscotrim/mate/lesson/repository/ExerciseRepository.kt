package com.gscotrim.mate.lesson.repository

import com.gscotrim.mate.lesson.model.Exercise
import java.util.UUID

interface ExerciseRepository {
    fun findById(id: UUID): Exercise?
}
