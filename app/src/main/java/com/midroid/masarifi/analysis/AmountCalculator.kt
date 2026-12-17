package com.midroid.masarifi.analysis

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Pure arithmetic for the amount field: `+ - * /`, parentheses and decimals,
 * with the usual operator precedence. Returns milli-units (amount × 1000)
 * rounded half-up to three decimals, or null for an empty/malformed
 * expression, division by zero, overflow, or a negative result (amounts in
 * the app are never negative). Never throws.
 *
 * Accepts Arabic-Indic (٠-٩) and Eastern Arabic (۰-۹) digits, the Arabic
 * decimal separator "٫" and a plain comma as decimal separators, "×"/"÷"
 * and the Unicode minus, matching what [com.midroid.masarifi.util.Money.parse]
 * accepts for a plain amount.
 */
object AmountCalculator {

    private const val MAX_LENGTH = 200
    private const val MAX_DEPTH = 50
    private val MC = MathContext(34, RoundingMode.HALF_UP)

    fun evaluate(expression: String): Long? {
        val text = normalize(expression) ?: return null
        if (text.isEmpty()) return null
        return try {
            val parser = Parser(text)
            val value = parser.parseExpression(0)
            if (!parser.atEnd()) return null
            value.movePointRight(3).setScale(0, RoundingMode.HALF_UP).longValueExact()
                .takeIf { it >= 0 }
        } catch (e: Exception) {
            null
        }
    }

    /** Maps locale digits/separators to ASCII and drops spaces; null on any other character. */
    private fun normalize(expression: String): String? {
        if (expression.length > MAX_LENGTH) return null
        val sb = StringBuilder(expression.length)
        for (ch in expression) {
            when (ch) {
                in '0'..'9', '.', '+', '-', '*', '/', '(', ')' -> sb.append(ch)
                in '٠'..'٩' -> sb.append('0' + (ch - '٠'))
                in '۰'..'۹' -> sb.append('0' + (ch - '۰'))
                '٫', ',' -> sb.append('.')
                '٬', ' ', '\u00A0' -> {}
                '×' -> sb.append('*')
                '÷' -> sb.append('/')
                '−', '–' -> sb.append('-')
                else -> return null
            }
        }
        return sb.toString()
    }

    private class Parser(private val text: String) {
        private var pos = 0

        fun atEnd() = pos >= text.length

        private fun peek(): Char? = text.getOrNull(pos)

        private fun fail(): Nothing = throw IllegalArgumentException("bad expression")

        /** expression := term (('+' | '-') term)* */
        fun parseExpression(depth: Int): BigDecimal {
            var value = parseTerm(depth)
            while (true) {
                when (peek()) {
                    '+' -> { pos++; value = value.add(parseTerm(depth), MC) }
                    '-' -> { pos++; value = value.subtract(parseTerm(depth), MC) }
                    else -> return value
                }
            }
        }

        /** term := factor (('*' | '/') factor)* */
        private fun parseTerm(depth: Int): BigDecimal {
            var value = parseFactor(depth)
            while (true) {
                when (peek()) {
                    '*' -> { pos++; value = value.multiply(parseFactor(depth), MC) }
                    '/' -> {
                        pos++
                        val divisor = parseFactor(depth)
                        if (divisor.signum() == 0) fail()
                        value = value.divide(divisor, MC)
                    }
                    else -> return value
                }
            }
        }

        /** factor := ('+' | '-') factor | '(' expression ')' | number */
        private fun parseFactor(depth: Int): BigDecimal {
            if (depth > MAX_DEPTH) fail()
            return when (peek()) {
                '+' -> { pos++; parseFactor(depth + 1) }
                '-' -> { pos++; parseFactor(depth + 1).negate() }
                '(' -> {
                    pos++
                    val value = parseExpression(depth + 1)
                    if (peek() != ')') fail()
                    pos++
                    value
                }
                else -> parseNumber()
            }
        }

        private fun parseNumber(): BigDecimal {
            val start = pos
            var digits = 0
            var dots = 0
            while (true) {
                val ch = peek() ?: break
                when {
                    ch in '0'..'9' -> { digits++; pos++ }
                    ch == '.' -> { dots++; pos++ }
                    else -> break
                }
            }
            if (digits == 0 || dots > 1) fail()
            return BigDecimal(text.substring(start, pos))
        }
    }
}
