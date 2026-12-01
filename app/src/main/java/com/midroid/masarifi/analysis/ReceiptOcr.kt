package com.midroid.masarifi.analysis

import com.midroid.masarifi.util.Money
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Pure parsing of on-device receipt OCR text.
 *
 * The OCR engine only produces raw text; this object finds the amount, date and merchant so the
 * caller can pre-fill the add-expense form. It never saves anything: the user still reviews and
 * confirms the transaction.
 */
object ReceiptOcr {
    data class Result(
        val amountMilli: Long? = null,
        val dateMillis: Long? = null,
        val merchant: String? = null,
    )

    private val zone: ZoneId get() = ZoneId.systemDefault()

    private val yearFirst = Regex("""(?<!\d)(\d{4})[/.-](\d{1,2})[/.-](\d{1,2})(?!\d)""")
    private val dayFirst = Regex("""(?<!\d)(\d{1,2})[/.-](\d{1,2})[/.-](\d{2,4})(?!\d)""")
    private val timeOnly = Regex("""(?<!\d)\d{1,2}:\d{2}(?::\d{2})?(?!\d)""")
    private val numberToken = Regex("""\d[\d.,]*""")

    private val strongTotal = listOf(
        "grand total", "total due", "amount due", "total", "المجموع", "الإجمالي", "الاجمالي",
        "المبلغ الإجمالي", "المطلوب",
    )
    private val amountWord = listOf("amount", "المبلغ")
    private val taxWord = listOf("tax", "vat", "ضريبة", "الضريبة")
    private val discountWord = listOf("discount", "خصم", "الخصم")
    private val currencyWord = listOf(
        "omr", "sar", "aed", "kwd", "bhd", "qar", "egp", "jod", "usd", "eur", "inr", "ريال", "درهم",
        "دينار", "ر.ع", "ر.س", "ر.ق", "د.إ", "د.ك", "د.ب", "ج.م", "₹", "$", "€",
    )
    private val merchantHeader = Regex(
        "(?i)invoice|receipt|tax|vat|total|subtotal|فاتورة|إجمالي|الاجمالي|المجموع|ضريبة|" +
            "رقم الفاتورة|التاريخ|الوقت|هاتف|جوال|شكرا|thank|tel|phone|customer|عميل",
    )

    fun parse(text: String, nowMillis: Long = System.currentTimeMillis()): Result {
        if (text.isBlank()) return Result()
        val ascii = asciiDigits(text)
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val asciiLines = ascii.lines().map { it.trim() }
        return Result(
            amountMilli = parseAmount(asciiLines),
            dateMillis = parseDate(ascii, nowMillis),
            merchant = parseMerchant(lines),
        )
    }

    private data class Candidate(
        val value: Long,
        val score: Int,
        val excluded: Boolean,
        val plausible: Boolean,
    )

    private fun parseAmount(lines: List<String>): Long? {
        val candidates = mutableListOf<Candidate>()
        for (raw in lines) {
            var line = raw
            line = yearFirst.replace(line, " ")
            line = dayFirst.replace(line, " ")
            line = timeOnly.replace(line, " ")
            val lower = line.lowercase()
            val isSubtotal = lower.contains("subtotal") || lower.contains("sub total") ||
                lower.contains("sub-total") || lower.contains("المجموع الفرعي")
            val isTotal = !isSubtotal && strongTotal.any { lower.contains(it) }
            val isAmount = amountWord.any { lower.contains(it) }
            val isTax = taxWord.any { lower.contains(it) }
            val isDiscount = discountWord.any { lower.contains(it) }
            val hasCurrency = currencyWord.any { lower.contains(it) }
            for (m in numberToken.findAll(line)) {
                val token = m.value.trim('.', ',')
                if (token.isEmpty()) continue
                // Skip percentages (e.g. "VAT 5%").
                val after = line.substring(m.range.last + 1).trimStart()
                if (after.startsWith("%") || after.startsWith("٪")) continue
                val value = moneyOf(token) ?: continue
                if (value <= 0) continue
                val score = when {
                    !isTotal -> if (isAmount) 1 else 0
                    else -> 2
                }
                val excluded = (isTax || isDiscount) && !isTotal
                val hasFraction = token.any { it == '.' || it == ',' } || raw.any { it == '٫' || it == '٬' }
                candidates += Candidate(
                    value = value,
                    score = score,
                    excluded = excluded,
                    plausible = score > 0 || hasFraction || hasCurrency,
                )
            }
        }
        if (candidates.isEmpty()) return null
        val totals = candidates.filter { it.score > 0 && !it.excluded }
        if (totals.isNotEmpty()) {
            return totals.maxWithOrNull(compareBy({ it.score }, { it.value }))?.value
        }
        val fallback = candidates.filter { !it.excluded && it.plausible }
            .ifEmpty { candidates.filter { !it.excluded } }
        return fallback.lastOrNull()?.value
    }

    /** Handles 1,234.50 / 1.234,50 / ١٢٫٥٠٠ while still routing through [Money.parse]. */
    private fun moneyOf(token: String): Long? {
        var t = token.trim('.', ',')
        if (t.isEmpty()) return null
        val hasDot = t.contains('.')
        val hasComma = t.contains(',')
        t = when {
            hasDot && hasComma -> {
                val lastDot = t.lastIndexOf('.')
                val lastComma = t.lastIndexOf(',')
                if (lastDot > lastComma) t.replace(",", "")
                else t.replace(".", "").replace(',', '.')
            }
            hasComma -> if (Regex("""^\d{1,3}(,\d{3})+$""").matches(t)) t.replace(",", "") else t.replace(',', '.')
            else -> t
        }
        return Money.parse(t)
    }

    private fun parseDate(text: String, nowMillis: Long): Long? {
        data class Hit(val index: Int, val date: LocalDate)
        val hits = mutableListOf<Hit>()
        for (m in yearFirst.findAll(text)) {
            val y = m.groupValues[1].toIntOrNull() ?: continue
            val mo = m.groupValues[2].toIntOrNull() ?: continue
            val d = m.groupValues[3].toIntOrNull() ?: continue
            val date = runCatching { LocalDate.of(y, mo, d) }.getOrNull() ?: continue
            hits += Hit(m.range.first, date)
        }
        for (m in dayFirst.findAll(text)) {
            val d = m.groupValues[1].toIntOrNull() ?: continue
            val mo = m.groupValues[2].toIntOrNull() ?: continue
            val rawYear = m.groupValues[3].toIntOrNull() ?: continue
            val y = when {
                m.groupValues[3].length == 2 -> if (rawYear <= 69) 2000 + rawYear else 1900 + rawYear
                m.groupValues[3].length == 4 -> rawYear
                else -> continue
            }
            val date = runCatching { LocalDate.of(y, mo, d) }.getOrNull() ?: continue
            hits += Hit(m.range.first, date)
        }
        val date = hits.minByOrNull { it.index }?.date ?: return null
        val time = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalTime()
        return date.atTime(time).atZone(zone).toInstant().toEpochMilli()
    }

    private fun parseMerchant(lines: List<String>): String? {
        for (line in lines) {
            val l = line.trim()
            if (l.length < 3) continue
            if (!l.any { it.isLetter() }) continue
            if (merchantHeader.containsMatchIn(l)) continue
            if (l.count { it.isDigit() } > l.count { it.isLetter() }) continue
            val name = l.replace(Regex("\\s+"), " ").trim().take(80)
            if (name.length >= 3) return name
        }
        return null
    }

    private fun asciiDigits(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            when (ch) {
                in '\u0660'..'\u0669' -> sb.append('0' + (ch - '\u0660'))
                in '\u06F0'..'\u06F9' -> sb.append('0' + (ch - '\u06F0'))
                '\u066B' -> sb.append('.')
                '\u066C' -> sb.append(',')
                '٪' -> sb.append('%')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
