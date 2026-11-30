package com.midroid.masarifi.analysis

import com.midroid.masarifi.data.Category
import com.midroid.masarifi.data.TxnType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickAddParserTest {
    private val categories = listOf(
        Category(id = 1, type = TxnType.EXPENSE, nameAr = "طعام", nameEn = "Food", emoji = "", key = "food"),
        Category(id = 2, type = TxnType.EXPENSE, nameAr = "بقالة", nameEn = "Grocery", emoji = "", key = "grocery"),
        Category(id = 3, type = TxnType.EXPENSE, nameAr = "وقود", nameEn = "Fuel", emoji = "", key = "fuel"),
        Category(id = 4, type = TxnType.INCOME, nameAr = "راتب", nameEn = "Salary", emoji = "", key = "salary"),
    )

    @Test fun arabicSentences() {
        val coffee = QuickAddParser.parse("صرفت 250 قهوة", categories)!!
        assertEquals(250_000L, coffee.amount)
        assertEquals(TxnType.EXPENSE, coffee.type)
        assertEquals(1L, coffee.categoryId)
        assertEquals("قهوة", coffee.note)

        val grocery = QuickAddParser.parse("اشتريت 10.5 بقالة", categories)!!
        assertEquals(10_500L, grocery.amount)
        assertEquals(2L, grocery.categoryId)
        assertEquals("بقالة", grocery.note)

        val fuel = QuickAddParser.parse("دفعت ٢٥٠ وقود", categories)!!
        assertEquals(250_000L, fuel.amount)
        assertEquals(3L, fuel.categoryId)
        assertEquals("وقود", fuel.note)
    }

    @Test fun englishSentences() {
        val coffee = QuickAddParser.parse("spent 20 coffee", categories)!!
        assertEquals(20_000L, coffee.amount)
        assertEquals(TxnType.EXPENSE, coffee.type)
        assertEquals(1L, coffee.categoryId)
        assertEquals("coffee", coffee.note)

        val salary = QuickAddParser.parse("received 500 salary", categories)!!
        assertEquals(500_000L, salary.amount)
        assertEquals(TxnType.INCOME, salary.type)
        assertEquals(4L, salary.categoryId)
        assertEquals("", salary.note)
    }

    @Test fun arabicIncomeAndArabicIndicDecimal() {
        val salary = QuickAddParser.parse("استلمت 500 راتب", categories)!!
        assertEquals(TxnType.INCOME, salary.type)
        assertEquals(4L, salary.categoryId)

        val noCategory = QuickAddParser.parse("دخل 100", categories)!!
        assertEquals(100_000L, noCategory.amount)
        assertEquals(TxnType.INCOME, noCategory.type)
        assertNull(noCategory.categoryId)

        val decimal = QuickAddParser.parse("صرفت ١٠٫٥ قهوة", categories)!!
        assertEquals(10_500L, decimal.amount)
        assertEquals(1L, decimal.categoryId)
    }

    @Test fun defaultsToExpenseWithoutKeyword() {
        val result = QuickAddParser.parse("قهوة 250", categories)!!
        assertEquals(TxnType.EXPENSE, result.type)
        assertEquals(1L, result.categoryId)
        assertEquals("قهوة", result.note)
    }

    @Test fun unknownCategoryKeepsNote() {
        val result = QuickAddParser.parse("spent 20 random shop", categories)!!
        assertEquals(TxnType.EXPENSE, result.type)
        assertNull(result.categoryId)
        assertEquals("random shop", result.note)
        assertEquals("spent 20 random shop", result.raw)
    }

    @Test fun mixedArabicAndEnglish() {
        val result = QuickAddParser.parse("دفعت 20 coffee", categories)!!
        assertEquals(TxnType.EXPENSE, result.type)
        assertEquals(1L, result.categoryId)
        assertEquals("coffee", result.note)
    }

    @Test fun noAmountFails() {
        assertNull(QuickAddParser.parse("صرفت قهوة", categories))
        assertNull(QuickAddParser.parse("coffee", categories))
        assertNull(QuickAddParser.parse("", categories))
    }
}
