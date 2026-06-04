package com.gscotrim.mate.lesson.infrastructure

import com.gscotrim.mate.lesson.model.Lesson

fun LessonJpa.toLesson() = Lesson(id, trackId, title, description, orderIndex)
