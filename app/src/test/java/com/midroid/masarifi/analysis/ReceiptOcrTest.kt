package com.midroid.masarifi.analysis

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class ReceiptOcrTest {
    private val zone = ZoneId.systemDefault()
    private val now = 1_700_000_000_000L

    private fun expectedDate(y: Int, m: Int, d: Int): Long =
        LocalDate.of(y, m, d)
            .atTime(Instant.ofEpochMilli(now).atZone(zone).toLocalTime())
            .atZone(zone).toInstant().toEpochMilli()

    @Test fun latinTotalIsParsedAndTaxIsIgnored() {
        val r = ReceiptOcr.parse(
            """
            Carrefour
            Subtotal 10.000
            VAT 0.500
            TOTAL 10.500
            """.trimIndent(),
            now,
        )
        assertEquals(10_500L, r.amountMilli)
        assertEquals("Carrefour", r.merchant)
    }

    @Test fun arabicIndicDigitsAreParsed() {
        val arabic = ReceiptOcr.parse("مطعم\nالإجمالي ١٢٫٥٠٠", now)
        assertEquals(12_500L, arabic.amountMilli)

        val latin = ReceiptOcr.parse("Cafe\nTOTAL 12.500", now)
        assertEquals(12_500L, latin.amountMilli)
    }

    @Test fun totalWinsOverSmallerTaxLine() {
        val r = ReceiptOcr.parse("Shop\nTax 0.250\nTOTAL 12.500", now)
        assertEquals(12_500L, r.amountMilli)
    }

    @Test fun withoutATotalTheLastReasonableNumberIsUsed() {
        val r = ReceiptOcr.parse("Shop\nCoffee 2.500\nCake 3.750\nVAT 5%", now)
        assertEquals(3_750L, r.amountMilli)
    }

    @Test fun dateKeepsTheCurrentTimeOfDay() {
        val r = ReceiptOcr.parse("Shop\nTOTAL 5.000\nDate 15/03/2024", now)
        assertEquals(expectedDate(2024, 3, 15), r.dateMillis)
    }

    @Test fun yearFirstDateIsParsed() {
        val r = ReceiptOcr.parse("Shop\nTOTAL 5.000\n2024-03-15", now)
        assertEquals(expectedDate(2024, 3, 15), r.dateMillis)
    }

    @Test fun merchantIsTheFirstSubstantialLine() {
        val r = ReceiptOcr.parse("INVOICE\nCarrefour\nTOTAL 1.000", now)
        assertEquals("Carrefour", r.merchant)
    }

    @Test fun emptyAndGarbageTextReturnEmptyResult() {
        assertEquals(ReceiptOcr.Result(), ReceiptOcr.parse("", now))
        assertEquals(ReceiptOcr.Result(), ReceiptOcr.parse("   \n\n", now))
        assertEquals(ReceiptOcr.Result(), ReceiptOcr.parse("### %%% !!!\n---", now))
    }
}
