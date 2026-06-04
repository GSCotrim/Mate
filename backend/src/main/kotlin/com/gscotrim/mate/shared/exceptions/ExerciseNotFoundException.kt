package com.gscotrim.mate.shared.exceptions

import java.util.UUID

class ExerciseNotFoundException(id: UUID) : RuntimeException("Exercise not found: $id")
