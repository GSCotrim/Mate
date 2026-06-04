package com.gscotrim.mate.progress.business

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class StreakCalculatorTest {

    private val zone = ZoneId.of("America/Sao_Paulo")
    private val today = LocalDate.of(2026, 6, 4)

    private fun instant(date: LocalDate): Instant =
        date.atStartOfDay(zone).plusHours(10).toInstant()

    @Test
    fun `empty list returns zero streak and null lastActivityDate`() {
        val result = StreakCalculator.compute(emptyList(), today, zone)

        assertEquals(0, result.currentStreak)
        assertEquals(0, result.longestStreak)
        assertNull(result.lastActivityDate)
    }

    @Test
    fun `single completion today gives streak of 1`() {
        val result = StreakCalculator.compute(listOf(instant(today)), today, zone)

        assertEquals(1, result.currentStreak)
        assertEquals(1, result.longestStreak)
        assertEquals(today, result.lastActivityDate)
    }

    @Test
    fun `consecutive days ending today gives current streak equal to run length`() {
        val instants = listOf(
            instant(today.minusDays(2)),
            instant(today.minusDays(1)),
            instant(today)
        )
        val result = StreakCalculator.compute(instants, today, zone)

        assertEquals(3, result.currentStreak)
        assertEquals(3, result.longestStreak)
        assertEquals(today, result.lastActivityDate)
    }

    @Test
    fun `gap breaks current streak but longest is preserved`() {
        val instants = listOf(
            instant(today.minusDays(5)),
            instant(today.minusDays(4)),
            instant(today.minusDays(3)),
            instant(today)
        )
        val result = StreakCalculator.compute(instants, today, zone)

        assertEquals(1, result.currentStreak)
        assertEquals(3, result.longestStreak)
        assertEquals(today, result.lastActivityDate)
    }

    @Test
    fun `streak ending yesterday still counts as current`() {
        val yesterday = today.minusDays(1)
        val instants = listOf(
            instant(yesterday.minusDays(2)),
            instant(yesterday.minusDays(1)),
            instant(yesterday)
        )
        val result = StreakCalculator.compute(instants, today, zone)

        assertEquals(3, result.currentStreak)
        assertEquals(3, result.longestStreak)
        assertEquals(yesterday, result.lastActivityDate)
    }

    @Test
    fun `multiple instants on the same day count once`() {
        val instants = listOf(
            today.atStartOfDay(zone).plusHours(8).toInstant(),
            today.atStartOfDay(zone).plusHours(14).toInstant(),
            today.atStartOfDay(zone).plusHours(20).toInstant()
        )
        val result = StreakCalculator.compute(instants, today, zone)

        assertEquals(1, result.currentStreak)
        assertEquals(1, result.longestStreak)
        assertEquals(today, result.lastActivityDate)
    }

    @Test
    fun `current resets to 0 if last activity older than yesterday`() {
        val instants = listOf(
            instant(today.minusDays(5)),
            instant(today.minusDays(4)),
            instant(today.minusDays(3))
        )
        val result = StreakCalculator.compute(instants, today, zone)

        assertEquals(0, result.currentStreak)
        assertEquals(3, result.longestStreak)
        assertEquals(today.minusDays(3), result.lastActivityDate)
    }

    @Test
    fun `longest streak is found among multiple runs with gap`() {
        val instants = listOf(
            instant(today.minusDays(10)),
            instant(today.minusDays(9)),
            instant(today.minusDays(8)),
            instant(today.minusDays(5)),
            instant(today.minusDays(4))
        )
        val result = StreakCalculator.compute(instants, today, zone)

        assertEquals(0, result.currentStreak)
        assertEquals(3, result.longestStreak)
    }

    @Test
    fun `single completion yesterday gives current streak of 1`() {
        val yesterday = today.minusDays(1)
        val result = StreakCalculator.compute(listOf(instant(yesterday)), today, zone)

        assertEquals(1, result.currentStreak)
        assertEquals(1, result.longestStreak)
        assertEquals(yesterday, result.lastActivityDate)
    }

    @Test
    fun `instants spanning midnight in zone are correctly grouped by zone date`() {
        val sameDayMidnight = today.atStartOfDay(zone).toInstant()
        val sameDayEvening = today.atStartOfDay(zone).plusHours(23).toInstant()
        val result = StreakCalculator.compute(listOf(sameDayMidnight, sameDayEvening), today, zone)

        assertEquals(1, result.currentStreak)
        assertEquals(1, result.longestStreak)
    }
}
