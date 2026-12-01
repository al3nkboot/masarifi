package com.midroid.masarifi.analysis

import com.midroid.masarifi.data.TxnType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionInferenceTest {
    private fun day(n: Long) = n * 86_400_000L
    private fun charge(amount: Long, day: Long, merchant: String? = "Netflix", note: String = "", type: Int = TxnType.EXPENSE) =
        SubscriptionInference.Charge(amount = amount, dateTime = day(day), merchant = merchant, note = note, type = type)

    @Test fun monthlySeriesUsesLatestAmountTimesTwelve() {
        val result = SubscriptionInference.infer(
            listOf(charge(5_000, 0), charge(5_000, 30), charge(5_500, 60)),
        )
        assertEquals(1, result.size)
        val sub = result.single()
        assertEquals(SubscriptionInference.MONTHLY, sub.interval)
        assertEquals(66_000L, sub.yearlyCost)
        assertEquals(5_500L, sub.latestAmount)
        assertEquals(5_000L, sub.previousAmount)
        assertEquals(3, sub.count)
    }

    @Test fun weeklySeriesUsesLatestAmountTimesFiftyTwo() {
        val result = SubscriptionInference.infer(
            listOf(charge(1_000, 0), charge(1_000, 7), charge(1_100, 14), charge(1_100, 21)),
        )
        val sub = result.single()
        assertEquals(SubscriptionInference.WEEKLY, sub.interval)
        assertEquals(1_100L * 52, sub.yearlyCost)
    }

    @Test fun yearlySeriesUsesLatestAmountTimesOne() {
        val result = SubscriptionInference.infer(
            listOf(charge(50_000, 0), charge(50_000, 365), charge(60_000, 730)),
        )
        val sub = result.single()
        assertEquals(SubscriptionInference.YEARLY, sub.interval)
        assertEquals(60_000L, sub.yearlyCost)
        assertTrue(sub.risen)
    }

    @Test fun priceRiseIsFlagged() {
        val sub = SubscriptionInference.infer(
            listOf(charge(5_000, 0), charge(5_000, 30), charge(6_000, 60)),
        ).single()
        assertTrue(sub.risen)
        assertEquals(5_000L, sub.previousAmount)
        assertEquals(6_000L, sub.latestAmount)
    }

    @Test fun noRiseWhenAmountDropsOrStays() {
        val dropped = SubscriptionInference.infer(
            listOf(charge(6_000, 0), charge(6_000, 30), charge(5_000, 60)),
        ).single()
        assertFalse(dropped.risen)

        val same = SubscriptionInference.infer(
            listOf(charge(5_000, 0), charge(5_000, 30), charge(5_000, 60)),
        ).single()
        assertFalse(same.risen)
    }

    @Test fun twoChargesAreNotASubscription() {
        assertTrue(SubscriptionInference.infer(listOf(charge(5_000, 0), charge(5_000, 30))).isEmpty())
    }

    @Test fun irregularGapsAreNotASubscription() {
        assertTrue(SubscriptionInference.infer(listOf(charge(5_000, 0), charge(5_000, 2), charge(5_000, 70))).isEmpty())
        assertTrue(SubscriptionInference.infer(listOf(charge(5_000, 0), charge(5_000, 2), charge(5_000, 60))).isEmpty())
        assertTrue(SubscriptionInference.infer(listOf(charge(5_000, 0), charge(5_000, 10), charge(5_000, 60))).isEmpty())
    }

    @Test fun blankMerchantAndNoteIsSkippedInsteadOfGroupingTheCategory() {
        val result = SubscriptionInference.infer(
            listOf(charge(5_000, 0, merchant = "  ", note = ""), charge(5_000, 30, merchant = null, note = " "), charge(5_000, 60, merchant = "", note = "")),
        )
        assertTrue(result.isEmpty())
    }

    @Test fun incomeIsIgnored() {
        val result = SubscriptionInference.infer(
            listOf(
                charge(5_000, 0, type = TxnType.INCOME),
                charge(5_000, 30, type = TxnType.INCOME),
                charge(5_000, 60, type = TxnType.INCOME),
            ),
        )
        assertTrue(result.isEmpty())
    }

    @Test fun merchantGroupingIgnoresCaseAndWhitespace() {
        val result = SubscriptionInference.infer(
            listOf(charge(5_000, 0, merchant = " Netflix "), charge(5_000, 30, merchant = "NETFLIX"), charge(5_000, 60, merchant = "netflix")),
        )
        val sub = result.single()
        assertEquals("Netflix", sub.name)
        assertEquals(3, sub.count)
    }

    @Test fun blankMerchantFallsBackToNote() {
        val result = SubscriptionInference.infer(
            listOf(
                charge(5_000, 0, merchant = null, note = "iCloud"),
                charge(5_000, 30, merchant = " ", note = "iCloud"),
                charge(5_000, 60, merchant = "", note = " iCloud "),
            ),
        )
        val sub = result.single()
        assertEquals("iCloud", sub.name)
        assertEquals(SubscriptionInference.MONTHLY, sub.interval)
    }

    @Test fun sortedByYearlyCostDescending() {
        val result = SubscriptionInference.infer(
            listOf(
                charge(1_000, 0, merchant = "Weekly"), charge(1_000, 7, merchant = "Weekly"), charge(1_000, 14, merchant = "Weekly"),
                charge(5_000, 0, merchant = "Monthly"), charge(5_000, 30, merchant = "Monthly"), charge(5_000, 60, merchant = "Monthly"),
            ),
        )
        assertEquals(listOf("Monthly", "Weekly"), result.map { it.name })
    }
}
