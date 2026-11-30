package com.improvement.bodyapp.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

object CalendarUtils {

    fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

    fun monthEpochDayRange(month: YearMonth): LongRange {
        val start = month.atDay(1).toEpochDay()
        val end = month.atEndOfMonth().toEpochDay()
        return start..end
    }

    fun buildMonthGridCells(
        month: YearMonth,
        mondayFirst: Boolean = true
    ): List<LocalDate?> {
        val firstDay = month.atDay(1)
        val leadingEmpty = if (mondayFirst) {
            firstDay.dayOfWeek.value - 1
        } else {
            firstDay.dayOfWeek.value % 7
        }
        val daysInMonth = month.lengthOfMonth()
        val totalRaw = leadingEmpty + daysInMonth
        val trailingEmpty = (7 - (totalRaw % 7)) % 7

        val cells = ArrayList<LocalDate?>(totalRaw + trailingEmpty)
        repeat(leadingEmpty) { cells.add(null) }
        for (day in 1..daysInMonth) {
            cells.add(month.atDay(day))
        }
        repeat(trailingEmpty) { cells.add(null) }
        return cells
    }

    fun dayOfWeekNumber(epochDay: Long): Int {
        return LocalDate.ofEpochDay(epochDay).dayOfWeek.value
    }

    fun weekStartEpochDay(epochDay: Long): Long {
        return LocalDate.ofEpochDay(epochDay)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .toEpochDay()
    }
}
