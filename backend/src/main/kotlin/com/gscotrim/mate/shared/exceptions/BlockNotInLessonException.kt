package com.gscotrim.mate.shared.exceptions

import java.util.UUID

class BlockNotInLessonException(blockId: UUID, lessonId: UUID) :
    RuntimeException("Block $blockId does not belong to lesson $lessonId")
