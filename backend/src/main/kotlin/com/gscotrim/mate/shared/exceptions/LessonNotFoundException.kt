package com.gscotrim.mate.shared.exceptions

import java.util.UUID

class LessonNotFoundException(lessonId: UUID) : RuntimeException("Lesson not found: $lessonId")
