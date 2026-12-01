package com.midroid.masarifi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class CardCycleTest {
    private val zone = ZoneId.of("UTC")
    private fun at(d: LocalDate): Long = d.atStartOfDay(zone).toInstant().toEpochMilli()

    @Test fun day31ClosesOnTheLastDayOfFebruary() {
        val cycle = CardCycle.cycle(LocalDate.of(2026, 2, 10), statementDay = 31, dueDay = 5)!!
        assertEquals(LocalDate.of(2026, 2, 1), cycle.start)
        assertEquals(LocalDate.of(2026, 2, 28), cycle.end)
        assertEquals(LocalDate.of(2026, 3, 5), cycle.due)
    }

    @Test fun cycleIsAfterThePreviousCloseThroughThisClose() {
        val cycle = CardCycle.cycle(LocalDate.of(2026, 2, 20), statementDay = 15, dueDay = 10)!!
        assertEquals(LocalDate.of(2026, 2, 16), cycle.start)
        assertEquals(LocalDate.of(2026, 3, 15), cycle.end)
        assertEquals(LocalDate.of(2026, 4, 10), cycle.due)
    }

    @Test fun closingDayItselfEndsTheCycle() {
        val cycle = CardCycle.cycle(LocalDate.of(2026, 2, 15), statementDay = 15, dueDay = 10)!!
        assertEquals(LocalDate.of(2026, 1, 16), cycle.start)
        assertEquals(LocalDate.of(2026, 2, 15), cycle.end)
        assertEquals(LocalDate.of(2026, 3, 10), cycle.due)
    }

    @Test fun cycleTotalCountsOnlyExpensesOnTheAccount() {
        val cycle = CardCycle.cycle(LocalDate.of(2026, 2, 10), statementDay = 31, dueDay = 5)!!
        val txns = listOf(
            txn(1_000, accountId = 1, day = LocalDate.of(2026, 2, 1)),
            txn(2_500, accountId = 1, day = LocalDate.of(2026, 2, 28)),
            txn(9_000, accountId = 1, day = LocalDate.of(2026, 3, 1)),
            txn(700, accountId = 2, day = LocalDate.of(2026, 2, 10)),
            txn(5_000, accountId = 1, day = LocalDate.of(2026, 2, 10), type = TxnType.INCOME),
            txn(3_000, accountId = 1, day = LocalDate.of(2026, 2, 10), type = TxnType.TRANSFER),
        )
        assertEquals(3_500L, CardCycle.total(txns, 1, cycle, zone))
    }

    @Test fun unsetDaysDisableTheFeature() {
        assertFalse(CardCycle.enabled(0, 5))
        assertFalse(CardCycle.enabled(31, 0))
        assertTrue(CardCycle.enabled(31, 1))
        assertNull(CardCycle.cycle(LocalDate.of(2026, 2, 10), 0, 0))
    }

    private fun txn(amount: Long, accountId: Long, day: LocalDate, type: Int = TxnType.EXPENSE) =
        Txn(type = type, amount = amount, accountId = accountId, dateTime = at(day))
}
