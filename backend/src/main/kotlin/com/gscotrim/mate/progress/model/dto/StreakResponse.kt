package com.gscotrim.mate.progress.model.dto

import java.time.LocalDate

data class StreakResponse(
    val currentStreak: Int,
    val longestStreak: Int,
    val lastActivityDate: LocalDate?
)
