package com.midroid.masarifi.widget

import com.midroid.masarifi.data.FinancialMonth
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.TxnType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class SpendingWidgetModelTest {
    private val zone: ZoneId = ZoneId.of("Asia/Muscat")

    private fun txn(type: Int, amount: Long, date: LocalDate) = Txn(
        type = type, amount = amount, accountId = 1,
        dateTime = date.atTime(LocalTime.NOON).atZone(zone).toInstant().toEpochMilli(),
    )

    @Test fun financialMonthBoundaries() {
        // Start day 25: the period containing 10 Dec runs 25 Nov (inclusive) to 25 Dec (exclusive).
        val today = LocalDate.of(2026, 12, 10)
        val period = FinancialMonth.periodOf(today, 25)
        val txns = listOf(
            txn(TxnType.EXPENSE, 100, LocalDate.of(2026, 11, 24)), // before period: excluded
            txn(TxnType.EXPENSE, 200, LocalDate.of(2026, 11, 25)), // first day: included
            txn(TxnType.EXPENSE, 300, today),                      // today: month + today
            txn(TxnType.EXPENSE, 400, LocalDate.of(2026, 12, 24)), // last day: included
            txn(TxnType.EXPENSE, 500, LocalDate.of(2026, 12, 25)), // next period: excluded
        )
        assertEquals(SpendingTotals(900, 300, 3), SpendingWidgetModel.totals(txns, period, today, zone))
    }

    @Test fun incomeAndTransfersAreExcluded() {
        val today = LocalDate.of(2026, 12, 10)
        val period = FinancialMonth.periodOf(today, 1)
        val txns = listOf(
            txn(TxnType.EXPENSE, 250, today),
            txn(TxnType.INCOME, 10_000, today),
            txn(TxnType.TRANSFER, 5_000, today),
        )
        assertEquals(SpendingTotals(250, 250, 1), SpendingWidgetModel.totals(txns, period, today, zone))
    }

    @Test fun emptyIsZero() {
        val today = LocalDate.of(2026, 12, 10)
        val period = FinancialMonth.periodOf(today, 25)
        assertEquals(SpendingTotals(0, 0, 0), SpendingWidgetModel.totals(emptyList(), period, today, zone))
    }
}
