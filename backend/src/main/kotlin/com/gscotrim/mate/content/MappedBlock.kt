package com.gscotrim.mate.content

import com.gscotrim.mate.lesson.infrastructure.ExerciseJpa
import com.gscotrim.mate.lesson.infrastructure.ExerciseOptionJpa
import com.gscotrim.mate.lesson.infrastructure.LessonBlockJpa

data class MappedBlock(
    val block: LessonBlockJpa,
    val exercise: ExerciseJpa?,
    val options: List<ExerciseOptionJpa>
)
