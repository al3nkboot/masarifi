package com.midroid.masarifi.analysis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyConvertTest {
    @Test
    fun convertsAndRoundsToNearestMilli() {
        assertEquals(3_850L, CurrencyConvert.toBase(10_000L, 0.385))
        assertEquals(1_283L, CurrencyConvert.toBase(3_333L, 0.385)) // 1283.205
        assertEquals(578L, CurrencyConvert.toBase(1_500L, 0.385)) // 577.5 → 578
        assertEquals(51L, CurrencyConvert.toBase(101L, 0.5))
        assertEquals(50L, CurrencyConvert.toBase(99L, 0.5))
        assertEquals(129L, CurrencyConvert.toBase(100L, 1.285)) // 128.5 → 129
    }

    @Test
    fun zeroAmountAlwaysConvertsToZero() {
        assertEquals(0L, CurrencyConvert.toBase(0L, 0.385))
        assertEquals(0L, CurrencyConvert.toBase(0L, 1_000.0))
        assertEquals(0L, CurrencyConvert.toBase(12_345L, 0.0))
    }

    @Test
    fun rateOneKeepsTheAmountUnchanged() {
        assertEquals(4_300L, CurrencyConvert.toBase(4_300L, 1.0))
        assertEquals(1L, CurrencyConvert.toBase(1L, 1.0))
        assertEquals(999_999_999_999L, CurrencyConvert.toBase(999_999_999_999L, 1.0))
    }

    @Test
    fun largeAmountsConvertWithoutOverflow() {
        assertEquals(3_500_000_000_000L, CurrencyConvert.toBase(1_000_000_000_000L, 3.5))
        assertEquals(385_000_000_000L, CurrencyConvert.toBase(1_000_000_000_000L, 0.385))
        assertEquals(123_456_600_000L, CurrencyConvert.toBase(321_000_000L, 384.6))
    }

    @Test
    fun formatLineShowsOriginalThenBase() {
        val en = CurrencyConvert.formatLine(10_000L, 0.385, "USD", "OMR", arabic = false)
        assertTrue(en.contains("≈"))
        assertTrue(en.contains("10.00"))
        assertTrue(en.contains("3.850"))
        assertTrue(en.startsWith("$"))

        val ar = CurrencyConvert.formatLine(10_000L, 0.385, "USD", "OMR", arabic = true)
        assertTrue(ar.contains("≈"))
        assertTrue(ar.contains("10.00"))
        assertTrue(ar.contains("3.850"))
    }

    @Test
    fun parsesRatesIncludingArabicDigitsAndRejectsInvalid() {
        assertEquals(0.385, CurrencyConvert.parseRate("0.385")!!, 0.0)
        assertEquals(3.65, CurrencyConvert.parseRate("3,65")!!, 0.0)
        assertEquals(0.385, CurrencyConvert.parseRate("٠٫٣٨٥")!!, 0.0)
        assertNull(CurrencyConvert.parseRate(""))
        assertNull(CurrencyConvert.parseRate("abc"))
        assertNull(CurrencyConvert.parseRate("0"))
        assertNull(CurrencyConvert.parseRate("-1.2"))
    }

    @Test
    fun formatsRateForInput() {
        assertEquals("0.385", CurrencyConvert.formatRate(0.385))
        assertEquals("2", CurrencyConvert.formatRate(2.0))
        assertEquals("", CurrencyConvert.formatRate(0.0))
    }
}
