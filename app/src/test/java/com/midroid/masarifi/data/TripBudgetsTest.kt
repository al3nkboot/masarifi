package com.midroid.masarifi.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TripBudgetsTest {
    private fun txn(amount: Long, tripId: Long?, type: Int = TxnType.EXPENSE) =
        Txn(type = type, amount = amount, accountId = 1, dateTime = 1, tripId = tripId)

    @Test fun spentSumsOnlyExpensesOfTheTrip() {
        val txns = listOf(
            txn(1_500, 7),
            txn(2_500, 7),
            txn(9_000, 8),
            txn(500, null),
        )
        assertEquals(4_000L, TripBudgets.spent(7, txns))
        assertEquals(9_000L, TripBudgets.spent(8, txns))
        assertEquals(0L, TripBudgets.spent(9, txns))
    }

    @Test fun remainingIsBudgetMinusSpent() {
        val txns = listOf(txn(4_000, 7))
        assertEquals(6_000L, TripBudgets.remaining(7, 10_000, txns))
        assertEquals(6_000L, TripBudgets.remaining(10_000, TripBudgets.spent(7, txns)))
    }

    @Test fun overBudgetRemainingCanBeNegative() {
        val txns = listOf(txn(12_000, 7))
        assertEquals(-2_000L, TripBudgets.remaining(7, 10_000, txns))
    }

    @Test fun incomeAndTransfersWithSameTripAreIgnored() {
        val txns = listOf(
            txn(1_000, 7),
            txn(5_000, 7, TxnType.INCOME),
            txn(3_000, 7, TxnType.TRANSFER),
        )
        assertEquals(1_000L, TripBudgets.spent(7, txns))
        assertEquals(9_000L, TripBudgets.remaining(7, 10_000, txns))
    }
}
