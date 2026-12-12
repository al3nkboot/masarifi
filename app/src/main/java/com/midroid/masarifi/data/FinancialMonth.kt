package com.midroid.masarifi.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * A financial month: the period a salary is meant to cover, starting on a chosen day of month
 * (for example the 25th or 28th, when salaries land at the end of the month).
 *
 * The period is labelled by the calendar month in which it **ends**: with start day 25 the
 * December financial month runs 25 November – 24 December, and 25 December already belongs to
 * January. Start day 1 is exactly the calendar month, so existing data and habits are unchanged
 * until the user picks another day.
 *
 * A start day past the end of a short month is clamped to that month's last day (start day 31
 * starts on 28/29 February), and the next period starts on its own clamped boundary, so periods
 * always tile the calendar with no gaps or overlaps.
 */
object FinancialMonth {

    /** One financial month: [start] inclusive, [endExclusive] exclusive, named by [label]. */
    data class Period(val label: YearMonth, val start: LocalDate, val endExclusive: LocalDate) {
        val endInclusive: LocalDate get() = endExclusive.minusDays(1)
        val days: Int get() = ChronoUnit.DAYS.between(start, endExclusive).toInt()
        operator fun contains(date: LocalDate): Boolean = !date.isBefore(start) && date.isBefore(endExclusive)
    }

    fun normalize(startDay: Int): Int = startDay.coerceIn(1, 31)

    /** The boundary inside calendar month [ym]: [startDay] clamped to the month's last day. */
    fun boundary(ym: YearMonth, startDay: Int): LocalDate =
        ym.atDay(minOf(normalize(startDay), ym.lengthOfMonth()))

    /** The period labelled [label]. With start day 1 this is the calendar month itself. */
    fun period(label: YearMonth, startDay: Int): Period {
        val day = normalize(startDay)
        if (day == 1) return Period(label, label.atDay(1), label.plusMonths(1).atDay(1))
        return Period(label, boundary(label.minusMonths(1), day), boundary(label, day))
    }

    /** Label of the financial month containing [date]. */
    fun label(date: LocalDate, startDay: Int): YearMonth {
        val day = normalize(startDay)
        if (day == 1) return YearMonth.from(date)
        val ym = YearMonth.from(date)
        return if (date.isBefore(boundary(ym, day))) ym else ym.plusMonths(1)
    }

    /** The period containing [date]. */
    fun periodOf(date: LocalDate, startDay: Int): Period = period(label(date, startDay), startDay)

    /** Days of [period] already elapsed on [today], counting today (0 before it, [Period.days] after it). */
    fun elapsedDays(period: Period, today: LocalDate): Int = when {
        today.isBefore(period.start) -> 0
        !today.isBefore(period.endExclusive) -> period.days
        else -> ChronoUnit.DAYS.between(period.start, today).toInt() + 1
    }

    /** Days of [period] still to go on [today], counting today (full length before it, 0 after it). */
    fun daysLeft(period: Period, today: LocalDate): Int = when {
        today.isBefore(period.start) -> period.days
        !today.isBefore(period.endExclusive) -> 0
        else -> ChronoUnit.DAYS.between(today, period.endExclusive).toInt()
    }
}
