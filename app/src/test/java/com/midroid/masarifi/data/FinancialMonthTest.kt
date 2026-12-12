package com.midroid.masarifi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** 3.2.0: financial-month boundaries — short months, year wrap and the boundary day itself. */
class FinancialMonthTest {

    private fun d(s: String): LocalDate = LocalDate.parse(s)
    private fun ym(s: String): YearMonth = YearMonth.parse(s)

    @Test fun startDayOneIsTheCalendarMonth() {
        val p = FinancialMonth.period(ym("2026-12"), 1)
        assertEquals(d("2026-12-01"), p.start)
        assertEquals(d("2027-01-01"), p.endExclusive)
        assertEquals(ym("2026-12"), FinancialMonth.label(d("2026-12-31"), 1))
        assertEquals(ym("2027-01"), FinancialMonth.label(d("2027-01-01"), 1))
    }

    @Test fun salaryDayLabelsByTheMonthItFunds() {
        // Start day 25: December runs 25 Nov – 24 Dec; the 25th itself already opens January.
        val dec = FinancialMonth.period(ym("2026-12"), 25)
        assertEquals(d("2026-11-25"), dec.start)
        assertEquals(d("2026-12-24"), dec.endInclusive)
        assertEquals(30, dec.days)
        assertEquals(ym("2026-12"), FinancialMonth.label(d("2026-11-25"), 25))
        assertEquals(ym("2026-12"), FinancialMonth.label(d("2026-12-24"), 25))
        assertEquals(ym("2027-01"), FinancialMonth.label(d("2026-12-25"), 25))
        assertEquals(ym("2026-11"), FinancialMonth.label(d("2026-11-24"), 25))
    }

    @Test fun yearWrap() {
        val jan = FinancialMonth.period(ym("2027-01"), 28)
        assertEquals(d("2026-12-28"), jan.start)
        assertEquals(d("2027-01-27"), jan.endInclusive)
        assertEquals(ym("2027-01"), FinancialMonth.label(d("2026-12-31"), 28))
        assertEquals(ym("2026-12"), FinancialMonth.label(d("2026-12-27"), 28))
        // Previous period ends exactly where this one starts, across the year boundary.
        assertEquals(jan.start, FinancialMonth.period(ym("2026-12"), 28).endExclusive)
    }

    @Test fun shortMonthsClampTheBoundary() {
        // Start day 31: February's boundary clamps to its last day, in leap and common years.
        val feb26 = FinancialMonth.period(ym("2026-02"), 31)
        assertEquals(d("2026-01-31"), feb26.start)
        assertEquals(d("2026-02-27"), feb26.endInclusive)
        val mar26 = FinancialMonth.period(ym("2026-03"), 31)
        assertEquals(d("2026-02-28"), mar26.start)
        assertEquals(d("2026-03-30"), mar26.endInclusive)
        assertEquals(ym("2026-03"), FinancialMonth.label(d("2026-02-28"), 31))
        assertEquals(ym("2026-02"), FinancialMonth.label(d("2026-02-27"), 31))

        val mar28 = FinancialMonth.period(ym("2028-03"), 31) // leap year
        assertEquals(d("2028-02-29"), mar28.start)
        assertEquals(ym("2028-03"), FinancialMonth.label(d("2028-02-29"), 31))
        assertEquals(ym("2028-02"), FinancialMonth.label(d("2028-02-28"), 31))

        // Start day 30 in a 30-day month and in February.
        assertEquals(d("2026-04-30"), FinancialMonth.boundary(ym("2026-04"), 30))
        assertEquals(d("2026-02-28"), FinancialMonth.boundary(ym("2026-02"), 30))
        assertEquals(ym("2026-03"), FinancialMonth.label(d("2026-02-28"), 30))
    }

    @Test fun periodsTileWithoutGapsForEveryStartDay() {
        for (startDay in 1..31) {
            var label = ym("2025-01")
            var prev = FinancialMonth.period(label, startDay)
            repeat(36) {
                label = label.plusMonths(1)
                val next = FinancialMonth.period(label, startDay)
                assertEquals("startDay=$startDay label=$label", prev.endExclusive, next.start)
                assertTrue(next.days in 28..31)
                // Every day of the period carries its label; the boundary day opens the next one.
                assertEquals(label, FinancialMonth.label(next.start, startDay))
                assertEquals(label, FinancialMonth.label(next.endInclusive, startDay))
                assertEquals(label.plusMonths(1), FinancialMonth.label(next.endExclusive, startDay))
                prev = next
            }
        }
    }

    @Test fun elapsedAndDaysLeftCountToday() {
        val dec = FinancialMonth.period(ym("2026-12"), 25) // 25 Nov – 24 Dec, 30 days
        assertEquals(0, FinancialMonth.elapsedDays(dec, d("2026-11-24")))
        assertEquals(30, FinancialMonth.daysLeft(dec, d("2026-11-24")))
        assertEquals(1, FinancialMonth.elapsedDays(dec, d("2026-11-25")))
        assertEquals(30, FinancialMonth.daysLeft(dec, d("2026-11-25")))
        assertEquals(16, FinancialMonth.elapsedDays(dec, d("2026-12-10")))
        assertEquals(15, FinancialMonth.daysLeft(dec, d("2026-12-10")))
        assertEquals(30, FinancialMonth.elapsedDays(dec, d("2026-12-24")))
        assertEquals(1, FinancialMonth.daysLeft(dec, d("2026-12-24")))
        assertEquals(30, FinancialMonth.elapsedDays(dec, d("2026-12-25")))
        assertEquals(0, FinancialMonth.daysLeft(dec, d("2026-12-25")))
        assertTrue(d("2026-12-24") in dec)
        assertFalse(d("2026-12-25") in dec)
    }

    @Test fun budgetPaceFollowsTheFinancialMonth() {
        val dec = ym("2026-12")
        // 10 Dec is day 16 of the 30-day December financial month (25 Nov – 24 Dec).
        assertEquals(15, com.midroid.masarifi.analysis.BudgetPace.daysLeft(dec, d("2026-12-10"), 25))
        assertEquals(16.0 / 30.0, com.midroid.masarifi.analysis.BudgetPace.paceRatio(dec, d("2026-12-10"), 25)!!, 0.0001)
        // Before it starts: full length, no pace marker. After it ends: nothing left, pace complete.
        assertEquals(30, com.midroid.masarifi.analysis.BudgetPace.daysLeft(dec, d("2026-11-20"), 25))
        assertEquals(null, com.midroid.masarifi.analysis.BudgetPace.paceRatio(dec, d("2026-11-20"), 25))
        assertEquals(0, com.midroid.masarifi.analysis.BudgetPace.daysLeft(dec, d("2026-12-25"), 25))
        assertEquals(1.0, com.midroid.masarifi.analysis.BudgetPace.paceRatio(dec, d("2026-12-25"), 25)!!, 0.0001)
    }

    @Test fun carryOverGroupsByFinancialMonth() {
        fun txn(date: String, type: Int, amount: Long) = Txn(
            type = type, amount = amount, accountId = 1,
            dateTime = d(date).atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli(),
        )
        val txns = listOf(
            txn("2026-11-25", TxnType.INCOME, 1000), // December financial month opens
            txn("2026-12-24", TxnType.EXPENSE, 400), // still December
            txn("2026-12-25", TxnType.EXPENSE, 100), // January financial month
        )
        val dec = CarryOver.totals(ym("2026-12"), txns, enabled = true, zone = java.time.ZoneOffset.UTC, startDay = 25)
        assertEquals(1000L, dec.income)
        assertEquals(400L, dec.expense)
        val jan = CarryOver.totals(ym("2027-01"), txns, enabled = true, zone = java.time.ZoneOffset.UTC, startDay = 25)
        assertEquals(600L, jan.carry)
        assertEquals(100L, jan.expense)
    }

    @Test fun outOfRangeStartDaysAreClamped() {
        assertEquals(1, FinancialMonth.normalize(0))
        assertEquals(1, FinancialMonth.normalize(-5))
        assertEquals(31, FinancialMonth.normalize(45))
        assertEquals(FinancialMonth.period(ym("2026-12"), 1), FinancialMonth.period(ym("2026-12"), 0))
    }
}
