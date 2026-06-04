package com.gscotrim.mate.shared.exceptions

import java.util.UUID

class SubjectNotFoundException(subjectId: UUID) : RuntimeException("Subject not found: $subjectId")
