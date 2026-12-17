package com.midroid.masarifi.analysis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountCalculatorTest {

    @Test
    fun precedence_multiplicationAndDivisionBeforeAddition() {
        assertEquals(14_000L, AmountCalculator.evaluate("2+3*4"))
        assertEquals(10_000L, AmountCalculator.evaluate("20-10/2+ -5"))
        assertEquals(2_000L, AmountCalculator.evaluate("8/4/1"))
    }

    @Test
    fun parentheses_overridePrecedence() {
        assertEquals(20_000L, AmountCalculator.evaluate("(2+3)*4"))
        assertEquals(9_000L, AmountCalculator.evaluate("((1+2)*(4-1))"))
        assertEquals(8_000L, AmountCalculator.evaluate("(3-5)+10"))
    }

    @Test
    fun decimals_dotCommaAndArabicSeparators() {
        assertEquals(3_750L, AmountCalculator.evaluate("1.5+2.25"))
        assertEquals(3_750L, AmountCalculator.evaluate("1,5+2,25"))
        assertEquals(3_750L, AmountCalculator.evaluate("١٫٥+٢٫٢٥"))
        assertEquals(500L, AmountCalculator.evaluate(".5"))
        assertEquals(333L, AmountCalculator.evaluate("1/3"))
        assertEquals(1_000L, AmountCalculator.evaluate("1/3*3"))
        assertEquals(2_001L, AmountCalculator.evaluate("2.0005"))
    }

    @Test
    fun operators_unicodeAndSpaces() {
        assertEquals(6_000L, AmountCalculator.evaluate(" 2 × 3 "))
        assertEquals(4_000L, AmountCalculator.evaluate("8 ÷ 2"))
        assertEquals(5_000L, AmountCalculator.evaluate("10 − 5"))
        assertEquals(12_500L, AmountCalculator.evaluate("12.500"))
    }

    @Test
    fun divisionByZero_returnsNull() {
        assertNull(AmountCalculator.evaluate("1/0"))
        assertNull(AmountCalculator.evaluate("1/(2-2)"))
        assertNull(AmountCalculator.evaluate("0/0"))
    }

    @Test
    fun malformed_returnsNull() {
        assertNull(AmountCalculator.evaluate("2+"))
        assertNull(AmountCalculator.evaluate("(2+3"))
        assertNull(AmountCalculator.evaluate("2+3)"))
        assertNull(AmountCalculator.evaluate("2**3"))
        assertNull(AmountCalculator.evaluate("2(3)"))
        assertNull(AmountCalculator.evaluate("1.2.3"))
        assertNull(AmountCalculator.evaluate("abc"))
        assertNull(AmountCalculator.evaluate("()"))
        assertNull(AmountCalculator.evaluate("."))
        assertNull(AmountCalculator.evaluate("2+*3"))
    }

    @Test
    fun emptyAndNegative_returnsNull() {
        assertNull(AmountCalculator.evaluate(""))
        assertNull(AmountCalculator.evaluate("   "))
        assertNull(AmountCalculator.evaluate("3-5"))
        assertNull(AmountCalculator.evaluate("-5"))
    }

    @Test
    fun zeroAndOverflow() {
        assertEquals(0L, AmountCalculator.evaluate("5-5"))
        assertNull(AmountCalculator.evaluate("9999999999999999999*9999999999999999999"))
        assertNull(AmountCalculator.evaluate("(".repeat(120) + "1" + ")".repeat(120)))
    }
}
