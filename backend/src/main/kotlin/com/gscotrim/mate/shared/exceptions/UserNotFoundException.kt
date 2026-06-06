package com.gscotrim.mate.shared.exceptions

import java.util.UUID

class UserNotFoundException(userId: UUID) : RuntimeException("User not found: $userId")
