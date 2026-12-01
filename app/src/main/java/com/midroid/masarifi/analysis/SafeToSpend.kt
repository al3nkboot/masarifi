package com.midroid.masarifi.analysis

import com.midroid.masarifi.bills.Bill
import com.midroid.masarifi.bills.BillLogic
import com.midroid.masarifi.data.Recurring
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * How much can be spent per day until the next payday after reserving upcoming recurring expenses,
 * unpaid bills and planned savings. Pure JVM: no Android / balance definition of its own.
 */
object SafeToSpend {
    data class Plan(
        val enabled: Boolean,
        val payday: LocalDate?,
        val daysLeft: Int,
        val envelope: Long,
        val daily: Long,
        val reserved: Long,
        val plannedSavings: Long,
        val current: Long,
    )

    /** Next payday on or after [today]; day 31 is clamped to the month's last day. Null when unset. */
    fun nextPayday(today: LocalDate, paydayDay: Int): LocalDate? {
        if (paydayDay < 1) return null
        val day = paydayDay.coerceAtMost(31)
        val month = YearMonth.from(today)
        val thisMonth = month.atDay(day.coerceAtMost(month.lengthOfMonth()))
        if (!thisMonth.isBefore(today)) return thisMonth
        val next = month.plusMonths(1)
        return next.atDay(day.coerceAtMost(next.lengthOfMonth()))
    }

    /** [compute] with the unpaid bills up to payday (overdue included) already summed. */
    fun plan(
        current: Long,
        rules: List<Recurring>,
        bills: List<Bill>,
        plannedSavings: Long,
        paydayDay: Int,
        today: LocalDate,
        now: Long,
        advance: (Long, Int) -> Long,
    ): Plan {
        val payday = nextPayday(today, paydayDay)
        val unpaidBills = payday?.let {
            BillLogic.unpaid(bills, LocalDate.of(1970, 1, 1), it).sumOf { o -> o.amount }
        } ?: 0L
        return compute(current, rules, unpaidBills, plannedSavings, paydayDay, today, now, advance)
    }

    /**
     * @param current balance from the same source as the forecast card.
     * @param advance same recurrence-advance function as [BalanceForecast].
     */
    fun compute(
        current: Long,
        rules: List<Recurring>,
        unpaidBills: Long,
        plannedSavings: Long,
        paydayDay: Int,
        today: LocalDate,
        now: Long,
        advance: (Long, Int) -> Long,
    ): Plan {
        val payday = nextPayday(today, paydayDay)
            ?: return Plan(enabled = false, payday = null, daysLeft = 0, envelope = 0, daily = 0, reserved = 0, plannedSavings = plannedSavings, current = current)
        val daysLeft = (ChronoUnit.DAYS.between(today, payday) + 1).toInt()
        val paydayEnd = payday.atTime(LocalTime.MAX).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // Same occurrence counting as BalanceForecast; only its expense total is used (income is the period boundary).
        val reserved = BalanceForecast.compute(0, rules, 0, now, paydayEnd, advance).expense
        val envelope = current - reserved - unpaidBills - plannedSavings
        val daily = if (daysLeft <= 0) 0 else Math.floorDiv(envelope.coerceAtLeast(0), daysLeft.toLong())
        return Plan(true, payday, daysLeft, envelope, daily, reserved, plannedSavings, current)
    }
}
