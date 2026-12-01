package com.midroid.masarifi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class PlansLogicTest {
    @Test fun installmentsRemainingNeverGoesNegative() {
        assertEquals(10, Installments.remainingMonths(12, 2))
        assertEquals(0, Installments.remainingMonths(12, 12))
        assertEquals(0, Installments.remainingMonths(12, 20))
        assertEquals(500_000L, Installments.remainingAmount(600_000, 50_000, 2))
        assertEquals(0L, Installments.remainingAmount(600_000, 50_000, 20))
    }

    @Test fun fullyPaidInstallmentCannotPayAgain() {
        val plan = InstallmentPlan(name = "Laptop", total = 600_000, monthlyAmount = 50_000, months = 12, startDate = 20_000, paidCount = 12)
        assertFalse(Installments.canPay(plan))
        assertTrue(Installments.canPay(plan.copy(paidCount = 11)))
    }

    @Test fun jamaiyaPayoutIsStartPlusTurnMinusOne() {
        val start = 202_601
        assertEquals(YearMonth.of(2026, 1), JamaiyaLogic.month(start))
        assertEquals(YearMonth.of(2026, 3), JamaiyaLogic.payoutMonth(start, 3))
        assertEquals(100_000L, JamaiyaLogic.totalDue(10_000, 10))
    }

    @Test fun jamaiyaTracksPaidMonthsAndNextUnpaid() {
        assertEquals(setOf(0, 2), JamaiyaLogic.paid("0,2,2"))
        assertEquals(1, JamaiyaLogic.nextUnpaid("0,2", 4))
        assertNull(JamaiyaLogic.nextUnpaid("0,1,2,3", 4))
        assertEquals("0,1,2", JamaiyaLogic.markPaid("0,2,1", 2))
        assertEquals(YearMonth.of(2026, 2), JamaiyaLogic.nextUnpaidMonth(202_601, "0", 3))
    }

    @Test fun jamaiyaStatusMovesFromUpcomingToThisMonthToReceived() {
        val start = 202_601
        assertEquals(JamaiyaLogic.Status.UPCOMING, JamaiyaLogic.status(YearMonth.of(2026, 1), start, 3, ""))
        assertEquals(JamaiyaLogic.Status.THIS_MONTH, JamaiyaLogic.status(YearMonth.of(2026, 3), start, 3, ""))
        assertEquals(JamaiyaLogic.Status.RECEIVED, JamaiyaLogic.status(YearMonth.of(2026, 4), start, 3, "2"))
    }
}
