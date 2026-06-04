package com.gscotrim.mate.progress.business

import com.gscotrim.mate.progress.model.dto.StreakResponse
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object StreakCalculator {

    fun compute(completionInstants: List<Instant>, today: LocalDate, zone: ZoneId): StreakResponse {
        if (completionInstants.isEmpty()) return StreakResponse(0, 0, null)

        val dates = completionInstants.map { it.atZone(zone).toLocalDate() }.toSortedSet()
        val lastActivityDate = dates.last()

        val longest = longestConsecutiveRun(dates)
        val current = currentStreakEndingTodayOrYesterday(dates, today)

        return StreakResponse(current, longest, lastActivityDate)
    }

    private fun longestConsecutiveRun(dates: Set<LocalDate>): Int =
        dates.filter { it.minusDays(1) !in dates }
            .maxOfOrNull { start ->
                generateSequence(start) { it.plusDays(1) }
                    .takeWhile { it in dates }
                    .count()
            } ?: 0

    private fun currentStreakEndingTodayOrYesterday(dates: Set<LocalDate>, today: LocalDate): Int {
        val yesterday = today.minusDays(1)
        val anchor = when {
            dates.contains(today) -> today
            dates.contains(yesterday) -> yesterday
            else -> return 0
        }
        return generateSequence(anchor) { it.minusDays(1) }
            .takeWhile(dates::contains)
            .count()
    }
}
