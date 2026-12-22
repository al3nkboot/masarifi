package com.midroid.masarifi.data

import com.midroid.masarifi.analysis.BalanceForecast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Subscription freeze: a paused rule generates nothing, keeps its date, and drops out of active stats. Pure JVM. */
class RecurringFreezeTest {
    private val day = 86_400_000L
    private val advance: (Long, Int) -> Long = { t, f -> t + if (f == Repeat.DAILY) day else 30 * day }

    private fun rule(next: Long, frozen: Boolean = false, active: Boolean = true) =
        Recurring(type = TxnType.EXPENSE, amount = 1_000, accountId = 1, frequency = Repeat.DAILY, nextDate = next, active = active, frozen = frozen)

    @Test fun frozenRuleGeneratesNothingAndDoesNotAdvance() {
        val r = rule(next = 2 * day, frozen = true)
        val (dates, next) = RecurringLogic.occurrences(r, now = 5 * day, advance = advance)
        assertTrue(dates.isEmpty())
        assertEquals(r.nextDate, next)
    }

    @Test fun unfreezingResumesFromTheSameNextDate() {
        val frozen = rule(next = 2 * day, frozen = true)
        val (_, kept) = RecurringLogic.occurrences(frozen, now = 5 * day, advance = advance)
        assertEquals(frozen.nextDate, kept)
        val (dates, next) = RecurringLogic.occurrences(frozen.copy(frozen = false), now = 5 * day, advance = advance)
        assertEquals(listOf(2 * day, 3 * day, 4 * day, 5 * day), dates)
        assertEquals(6 * day, next)
    }

    @Test fun activeRuleStillGenerates() {
        val (dates, next) = RecurringLogic.occurrences(rule(next = 4 * day), now = 5 * day, advance = advance)
        assertEquals(listOf(4 * day, 5 * day), dates)
        assertEquals(6 * day, next)
    }

    @Test fun frozenRuleIsExcludedFromForecast() {
        val now = day
        val end = 10 * day
        assertEquals(9 * 1_000L, BalanceForecast.compute(0, listOf(rule(next = 2 * day)), 0, now, end, advance).expense)
        assertEquals(0L, BalanceForecast.compute(0, listOf(rule(next = 2 * day, frozen = true)), 0, now, end, advance).expense)
    }
}
