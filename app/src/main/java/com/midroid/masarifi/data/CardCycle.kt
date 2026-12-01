package com.midroid.masarifi.data

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Card/loan statement cycle math (only meaningful for CARD / LOAN accounts). */
object CardCycle {
    data class Cycle(val start: LocalDate, val end: LocalDate, val due: LocalDate)

    fun enabled(statementDay: Int, dueDay: Int): Boolean = statementDay in 1..31 && dueDay in 1..31

    /** The cycle around [today]: the period after the previous close through the next close, and its due date. */
    fun cycle(today: LocalDate, statementDay: Int, dueDay: Int): Cycle? {
        if (!enabled(statementDay, dueDay)) return null
        val thisMonth = YearMonth.from(today)
        val closeThisMonth = close(thisMonth, statementDay)
        val end = if (today.isAfter(closeThisMonth)) close(thisMonth.plusMonths(1), statementDay) else closeThisMonth
        val start = close(YearMonth.from(end).minusMonths(1), statementDay).plusDays(1)
        val dueThisMonth = close(YearMonth.from(end), dueDay)
        val due = if (dueThisMonth.isBefore(end)) close(YearMonth.from(end).plusMonths(1), dueDay) else dueThisMonth
        return Cycle(start, end, due)
    }

    /** Sum of EXPENSE rows on [accountId] whose date falls inside [cycle] (income and transfers are ignored). */
    fun total(txns: List<Txn>, accountId: Long, cycle: Cycle, zone: ZoneId = ZoneId.systemDefault()): Long =
        txns.filter {
            it.type == TxnType.EXPENSE && it.accountId == accountId &&
                Instant.ofEpochMilli(it.dateTime).atZone(zone).toLocalDate().let { d -> !d.isBefore(cycle.start) && !d.isAfter(cycle.end) }
        }.sumOf { it.amount }

    private fun close(ym: YearMonth, day: Int): LocalDate = ym.atDay(day.coerceAtMost(ym.lengthOfMonth()))
}
