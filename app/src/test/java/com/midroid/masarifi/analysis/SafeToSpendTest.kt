package com.midroid.masarifi.analysis

import com.midroid.masarifi.data.Recurring
import com.midroid.masarifi.data.Repeat
import com.midroid.masarifi.data.TxnType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class SafeToSpendTest {
    private val zone = ZoneId.systemDefault()
    private fun start(d: LocalDate): Long = d.atStartOfDay(zone).toInstant().toEpochMilli()
    private val advance: (Long, Int) -> Long = { t, f ->
        val d = Instant.ofEpochMilli(t).atZone(zone).toLocalDate()
        start(if (f == Repeat.DAILY) d.plusDays(1) else d.plusMonths(1))
    }

    private fun rule(type: Int, amount: Long, freq: Int, next: LocalDate, active: Boolean = true) =
        Recurring(type = type, amount = amount, accountId = 1, frequency = freq, nextDate = start(next), active = active)

    @Test fun paydayClampsToMonthEndAndRollsForward() {
        assertEquals(LocalDate.of(2026, 2, 28), SafeToSpend.nextPayday(LocalDate.of(2026, 2, 15), 31))
        assertEquals(LocalDate.of(2028, 2, 29), SafeToSpend.nextPayday(LocalDate.of(2028, 2, 15), 31))
        assertEquals(LocalDate.of(2026, 4, 15), SafeToSpend.nextPayday(LocalDate.of(2026, 3, 20), 15))
        assertNull(SafeToSpend.nextPayday(LocalDate.of(2026, 3, 20), 0))
    }

    @Test fun paydayTodayLeavesOneDayAndFullEnvelope() {
        val today = LocalDate.of(2026, 3, 15)
        val plan = SafeToSpend.compute(100_000, emptyList(), 0, 0, 15, today, start(today), advance)

        assertTrue(plan.enabled)
        assertEquals(today, plan.payday)
        assertEquals(1, plan.daysLeft)
        assertEquals(100_000L, plan.envelope)
        assertEquals(100_000L, plan.daily)
    }

    @Test fun reservedCountsOnlyActiveUpcomingExpensesUntilPayday() {
        val today = LocalDate.of(2026, 3, 10)
        val payday = LocalDate.of(2026, 3, 15)
        val plan = SafeToSpend.compute(
            current = 100_000,
            rules = listOf(
                rule(TxnType.EXPENSE, 1_000, Repeat.DAILY, today), // today at 00:00 is not after now
                rule(TxnType.EXPENSE, 9_999, Repeat.DAILY, today.plusDays(1), active = false),
                rule(TxnType.INCOME, 5_000, Repeat.DAILY, today.plusDays(1)), // next paycheck is the boundary
                rule(TxnType.TRANSFER, 7_000, Repeat.DAILY, today.plusDays(1)),
                rule(TxnType.EXPENSE, 2_000, Repeat.DAILY, payday.plusDays(1)), // after payday
            ),
            unpaidBills = 10_000,
            plannedSavings = 20_000,
            paydayDay = payday.dayOfMonth,
            today = today,
            now = start(today),
            advance = advance,
        )

        assertEquals(5 * 1_000L, plan.reserved)
        assertEquals(100_000L - 5_000L - 10_000L - 20_000L, plan.envelope)
        assertEquals(65_000L / 6, plan.daily)
    }

    @Test fun negativeOrZeroEnvelopeGivesZeroDaily() {
        val today = LocalDate.of(2026, 3, 15)
        val negative = SafeToSpend.compute(1_000, emptyList(), 2_000, 0, 15, today, start(today), advance)
        assertEquals(-1_000L, negative.envelope)
        assertEquals(0L, negative.daily)

        val zero = SafeToSpend.compute(0, emptyList(), 0, 0, 15, today, start(today), advance)
        assertEquals(0L, zero.envelope)
        assertEquals(0L, zero.daily)
    }

    @Test fun unsetPaydayDisablesAndGivesZeroDaily() {
        val plan = SafeToSpend.compute(100_000, emptyList(), 0, 0, 0, LocalDate.of(2026, 3, 15), 0, advance)

        assertFalse(plan.enabled)
        assertNull(plan.payday)
        assertEquals(0L, plan.daily)
    }

    @Test fun dailyUsesIntegerFloor() {
        val today = LocalDate.of(2026, 3, 10)
        val plan = SafeToSpend.compute(1_000, emptyList(), 0, 0, 12, today, start(today), advance)

        assertEquals(3, plan.daysLeft)
        assertEquals(333L, plan.daily)
    }
}
