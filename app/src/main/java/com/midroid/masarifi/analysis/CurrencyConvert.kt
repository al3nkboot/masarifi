package com.midroid.masarifi.analysis

import com.midroid.masarifi.util.Currencies
import com.midroid.masarifi.util.Money
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Manual foreign-currency conversion (no network, no fetched rates): the user enters the rate,
 * and every amount is kept in thousandths of its currency unit.
 */
object CurrencyConvert {
    /** Converts an original-currency amount to the base currency using a user-entered rate. */
    fun toBase(orig: Long, rate: Double): Long = Math.round(orig * rate)

    /** One-line display of the original amount and its base-currency equivalent: «original ≈ base». */
    fun formatLine(orig: Long, rate: Double, origCurrency: String, baseCurrency: String, arabic: Boolean): String {
        val base = toBase(orig, rate)
        val left = Money.format(orig, Currencies.of(origCurrency), arabic)
        val right = Money.format(base, Currencies.of(baseCurrency), arabic)
        return "$left ≈ $right"
    }

    /** Parses a positive exchange-rate input (accepts Arabic-Indic digits and decimal comma/separator); null if invalid. */
    fun parseRate(text: String): Double? {
        val sb = StringBuilder()
        for (ch in text.trim()) {
            when (ch) {
                in '\u0660'..'\u0669' -> sb.append('0' + (ch - '\u0660'))
                in '\u06F0'..'\u06F9' -> sb.append('0' + (ch - '\u06F0'))
                '\u066B', ',' -> sb.append('.')
                '\u066C', ' ', '\u00A0' -> {}
                else -> sb.append(ch)
            }
        }
        val s = sb.toString()
        if (s.isEmpty()) return null
        return s.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
    }


    /** Lossless text for an amount field: keeps the currency's usual decimals and any extra milli digits. */
    fun formatAmount(milli: Long, currency: String): String {
        if (milli == 0L) return ""
        val decimals = Currencies.of(currency).decimals
        val exact = BigDecimal.valueOf(milli).movePointLeft(3).stripTrailingZeros()
        return exact.setScale(maxOf(exact.scale(), decimals), RoundingMode.UNNECESSARY).toPlainString()
    }
    /** Plain text for a rate field (e.g. 0.385 → "0.385"); empty for unset (0). */
    fun formatRate(rate: Double): String {
        if (rate == 0.0 || !rate.isFinite()) return ""
        return BigDecimal.valueOf(rate).stripTrailingZeros().toPlainString()
    }
}
