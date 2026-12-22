package com.midroid.masarifi.data

import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs

data class BankRow(
    val date: LocalDate,
    val description: String,
    val amount: Double,
)

data class BankStatement(
    val rows: List<BankRow>,
    val rejectedCount: Int,
)

object BankCsvParser {

    private enum class Column { DATE, DESCRIPTION, AMOUNT, DEBIT, CREDIT, BALANCE }

    private data class Header(val rowIndex: Int, val columns: Map<Column, Int>)

    private val HEADER_KEYWORDS: List<Pair<Column, List<String>>> = listOf(
        Column.DATE to listOf("تاريخ", "date"),
        Column.DEBIT to listOf("مدين", "debit", "withdrawal"),
        Column.CREDIT to listOf("دائن", "credit", "deposit"),
        Column.BALANCE to listOf("رصيد", "balance"),
        Column.DESCRIPTION to listOf(
            "وصف", "بيان", "description", "narrative", "details", "detail", "memo", "particulars",
        ),
        Column.AMOUNT to listOf("مبلغ", "amount"),
    )

    private val ISO_DATE = Regex("""(\d{4})-(\d{1,2})-(\d{1,2})""")
    private val NUMERIC_DATE = Regex("""(\d{1,2})[/.\-](\d{1,2})[/.\-](\d{4})""")

    fun parseStatement(text: String): BankStatement? {
        val clean = text.removePrefix("\uFEFF")
        if (clean.isBlank()) return null

        val delimiter = detectDelimiter(clean)
        val records = tokenize(clean, delimiter)
        val header = detectHeader(records) ?: return null
        val data = records.subList(header.rowIndex + 1, records.size)

        val dateIndex = header.columns[Column.DATE]!!
        val dayFirst = detectDayFirst(data.map { field(it, dateIndex) })

        val moneyValues = data.flatMap { row ->
            listOf(Column.AMOUNT, Column.DEBIT, Column.CREDIT, Column.BALANCE)
                .mapNotNull { header.columns[it] }
                .map { field(row, it) }
        }.filter { it.any(Char::isDigit) }
        val decimalHint = detectDecimalHint(moneyValues)

        val rows = ArrayList<BankRow>()
        var rejected = 0
        for (record in data) {
            if (record.all { it.isBlank() }) continue
            val date = parseDate(field(record, dateIndex), dayFirst)
            if (date == null) {
                rejected++
                continue
            }
            val amount = resolveAmount(record, header.columns, decimalHint)
            if (amount == null) {
                rejected++
                continue
            }
            val description = header.columns[Column.DESCRIPTION]?.let { field(record, it) } ?: ""
            rows += BankRow(date, description, amount)
        }
        return BankStatement(rows, rejected)
    }

    private fun tokenize(text: String, delimiter: Char): List<List<String>> {
        val records = ArrayList<List<String>>()
        var fields = ArrayList<String>()
        val current = StringBuilder()
        var inQuotes = false
        var index = 0
        while (index < text.length) {
            val c = text[index]
            when {
                inQuotes -> {
                    if (c == '"') {
                        if (index + 1 < text.length && text[index + 1] == '"') {
                            current.append('"')
                            index++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        current.append(c)
                    }
                }
                c == '"' && current.isEmpty() -> inQuotes = true
                c == delimiter -> {
                    fields.add(current.toString())
                    current.clear()
                }
                c == '\r' || c == '\n' -> {
                    if (c == '\r' && index + 1 < text.length && text[index + 1] == '\n') index++
                    fields.add(current.toString())
                    current.clear()
                    records.add(fields)
                    fields = ArrayList()
                }
                else -> current.append(c)
            }
            index++
        }
        if (current.isNotEmpty() || fields.isNotEmpty()) {
            fields.add(current.toString())
            records.add(fields)
        }
        return records
    }

    private fun detectDelimiter(text: String): Char {
        var best = ','
        var bestScore = -1
        for (candidate in charArrayOf(',', ';', '\t')) {
            val records = tokenize(text, candidate)
                .filter { record -> record.any { it.isNotBlank() } }
                .take(10)
            val counts = records.map { it.size }.filter { it > 1 }
            if (counts.isEmpty()) continue
            val mode = counts.groupingBy { it }.eachCount().maxByOrNull { it.value }!!
            val score = mode.value * 100 + mode.key
            if (score > bestScore) {
                bestScore = score
                best = candidate
            }
        }
        return best
    }

    private fun detectHeader(records: List<List<String>>): Header? {
        for (index in 0 until minOf(records.size, 30)) {
            val columns = LinkedHashMap<Column, Int>()
            records[index].forEachIndexed { i, cell ->
                val column = classifyHeader(normalizeHeader(cell)) ?: return@forEachIndexed
                columns.putIfAbsent(column, i)
            }
            val hasDate = columns.containsKey(Column.DATE)
            val hasMoney = columns.keys.any { it == Column.AMOUNT || it == Column.DEBIT || it == Column.CREDIT }
            if (hasDate && hasMoney) return Header(index, columns)
        }
        return null
    }

    private fun normalizeHeader(raw: String): String {
        var value = raw.trim().lowercase(Locale.ROOT)
        value = value.filterNot { it.isWhitespace() || it in ":_-()[]{}.\"'/،:" }
        if (value.any { it in '\u0600'..'\u06FF' } && value.startsWith("ال")) {
            value = value.removePrefix("ال")
        }
        return value
    }

    private fun classifyHeader(name: String): Column? {
        if (name.isEmpty()) return null
        for ((column, keywords) in HEADER_KEYWORDS) {
            if (keywords.any { name == it || name.contains(it) }) return column
        }
        return null
    }

    private fun field(row: List<String>, index: Int): String =
        if (index in row.indices) row[index].trim() else ""

    private fun detectDayFirst(values: List<String>): Boolean {
        var dayFirst = false
        var monthFirst = false
        for (value in values) {
            if (ISO_DATE.containsMatchIn(value)) continue
            val match = NUMERIC_DATE.find(value) ?: continue
            val first = match.groupValues[1].toInt()
            val second = match.groupValues[2].toInt()
            if (first > 12 && second <= 12) dayFirst = true
            if (second > 12 && first <= 12) monthFirst = true
        }
        return when {
            dayFirst && !monthFirst -> true
            monthFirst && !dayFirst -> false
            else -> true
        }
    }

    private fun parseDate(raw: String, dayFirst: Boolean): LocalDate? {
        val value = raw.trim()
        if (value.isEmpty()) return null
        ISO_DATE.find(value)?.let { match ->
            return localDate(
                match.groupValues[1].toInt(),
                match.groupValues[2].toInt(),
                match.groupValues[3].toInt(),
            )
        }
        NUMERIC_DATE.find(value)?.let { match ->
            val a = match.groupValues[1].toInt()
            val b = match.groupValues[2].toInt()
            val year = match.groupValues[3].toInt()
            return if (dayFirst) localDate(year, b, a) else localDate(year, a, b)
        }
        return null
    }

    private fun localDate(year: Int, month: Int, day: Int): LocalDate? =
        runCatching { LocalDate.of(year, month, day) }.getOrNull()

    private fun detectDecimalHint(values: List<String>): Char? {
        var dot = false
        var comma = false
        for (raw in values) {
            val value = numericOnly(raw)
            val lastDot = value.lastIndexOf('.')
            val lastComma = value.lastIndexOf(',')
            when {
                lastDot >= 0 && lastComma >= 0 -> if (lastDot > lastComma) dot = true else comma = true
                lastDot >= 0 -> if (tailLength(value, '.') in 1..2) dot = true
                lastComma >= 0 -> if (tailLength(value, ',') in 1..2) comma = true
            }
        }
        return when {
            dot && !comma -> '.'
            comma && !dot -> ','
            else -> null
        }
    }

    private fun resolveAmount(row: List<String>, columns: Map<Column, Int>, hint: Char?): Double? {
        columns[Column.DEBIT]?.let { index ->
            val raw = field(row, index)
            if (raw.any(Char::isDigit)) {
                val amount = parseAmount(raw, hint) ?: return null
                return -abs(amount)
            }
        }
        columns[Column.CREDIT]?.let { index ->
            val raw = field(row, index)
            if (raw.any(Char::isDigit)) {
                val amount = parseAmount(raw, hint) ?: return null
                return abs(amount)
            }
        }
        columns[Column.AMOUNT]?.let { index ->
            val raw = field(row, index)
            if (raw.isNotBlank()) return parseAmount(raw, hint)
        }
        return null
    }

    private fun parseAmount(raw: String, hint: Char?): Double? {
        var value = numericOnly(raw)
        if (value.none { it.isDigit() }) return null

        var negative = raw.trim().let { it.startsWith("(") && it.endsWith(")") }
        if (value.startsWith("-")) {
            negative = !negative
            value = value.substring(1)
        } else if (value.startsWith("+")) {
            value = value.substring(1)
        }
        if (value.endsWith("-")) {
            negative = !negative
            value = value.dropLast(1)
        }
        if (value.none { it.isDigit() }) return null

        val lastDot = value.lastIndexOf('.')
        val lastComma = value.lastIndexOf(',')
        val decimal = when {
            lastDot >= 0 && lastComma >= 0 -> if (lastDot > lastComma) '.' else ','
            lastDot >= 0 -> if (hint == '.' || tailLength(value, '.') != 3) '.' else null
            lastComma >= 0 -> if (hint == ',' || tailLength(value, ',') != 3) ',' else null
            else -> null
        }

        val integerPart: String
        val fraction: String
        if (decimal != null) {
            val index = value.lastIndexOf(decimal)
            integerPart = value.substring(0, index)
            fraction = value.substring(index + 1)
            if (fraction.any { !it.isDigit() }) return null
        } else {
            integerPart = value
            fraction = ""
        }

        val digits = integerPart.filter { it.isDigit() }
        if (digits.isEmpty() && fraction.isEmpty()) return null
        val normalized = (digits.ifEmpty { "0" }) + if (fraction.isNotEmpty()) ".$fraction" else ""
        val parsed = normalized.toDoubleOrNull() ?: return null
        return if (negative) -parsed else parsed
    }

    private fun numericOnly(raw: String): String =
        raw.filter { it.isDigit() || it == '.' || it == ',' || it == '-' || it == '+' }

    private fun tailLength(value: String, separator: Char): Int {
        val index = value.lastIndexOf(separator)
        return if (index < 0) 0 else value.length - index - 1
    }
}
