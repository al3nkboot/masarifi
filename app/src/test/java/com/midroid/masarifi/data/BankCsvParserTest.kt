package com.midroid.masarifi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate

class BankCsvParserTest {

    private fun parse(csv: String): BankStatement =
        BankCsvParser.parseStatement(csv) ?: error("statement was not parsed")

    @Test fun detectsCommaDelimiter() {
        val statement = parse(
            """
            Date,Description,Amount
            2024-01-01,Coffee,-2.50
            2024-01-02,Lunch,-10.00
            """.trimIndent(),
        )
        assertEquals(2, statement.rows.size)
        assertEquals("Coffee", statement.rows[0].description)
        assertEquals(-2.5, statement.rows[0].amount, 0.0001)
        assertEquals(0, statement.rejectedCount)
    }

    @Test fun detectsSemicolonDelimiter() {
        val statement = parse(
            """
            Date;Description;Amount
            2024-01-01;Coffee;-2,50
            """.trimIndent(),
        )
        assertEquals(1, statement.rows.size)
        assertEquals(-2.5, statement.rows[0].amount, 0.0001)
    }

    @Test fun detectsTabDelimiter() {
        val statement = parse(
            "Date\tDescription\tAmount\n2024-01-01\tCoffee\t-2.50",
        )
        assertEquals(1, statement.rows.size)
        assertEquals("Coffee", statement.rows[0].description)
        assertEquals(-2.5, statement.rows[0].amount, 0.0001)
    }

    @Test fun readsArabicHeaders() {
        val statement = parse(
            """
            التاريخ,البيان,المبلغ
            2024-01-01,راتب,100.00
            2024-01-02,بنزين,-5.50
            """.trimIndent(),
        )
        assertEquals(2, statement.rows.size)
        assertEquals("راتب", statement.rows[0].description)
        assertEquals(100.0, statement.rows[0].amount, 0.0001)
        assertEquals(-5.5, statement.rows[1].amount, 0.0001)
    }

    @Test fun readsEnglishHeaders() {
        val narrative = parse(
            """
            Date,Narrative,Amount
            2024-01-01,Coffee,-2.50
            """.trimIndent(),
        )
        assertEquals(1, narrative.rows.size)
        assertEquals("Coffee", narrative.rows[0].description)

        val details = parse(
            """
            Date,Details,Amount
            2024-01-01,Tea,-1.25
            """.trimIndent(),
        )
        assertEquals(1, details.rows.size)
        assertEquals("Tea", details.rows[0].description)
    }

    @Test fun parsesDayMonthYearDate() {
        val statement = parse("Date,Description,Amount\n31/12/2024,New year,1.00")
        assertEquals(LocalDate.of(2024, 12, 31), statement.rows[0].date)
    }

    @Test fun parsesIsoDate() {
        val statement = parse("Date,Description,Amount\n2024-03-05,Payment,1.00")
        assertEquals(LocalDate.of(2024, 3, 5), statement.rows[0].date)
    }

    @Test fun parsesMonthDayYearDate() {
        val statement = parse("Date,Description,Amount\n12/31/2024,New year,1.00")
        assertEquals(LocalDate.of(2024, 12, 31), statement.rows[0].date)
    }

    @Test fun parsesIsoTimestamps() {
        val statement = parse(
            """
            Date,Description,Amount
            2024-03-05T14:30,Card,1.00
            2024-03-06 09:15:00,Cash,2.00
            """.trimIndent(),
        )
        assertEquals(LocalDate.of(2024, 3, 5), statement.rows[0].date)
        assertEquals(LocalDate.of(2024, 3, 6), statement.rows[1].date)
    }

    @Test fun parsesPointDecimals() {
        val statement = parse(
            """
            Date;Description;Amount
            2024-01-01;A;1,234.50
            2024-01-02;B;1234.50
            """.trimIndent(),
        )
        assertEquals(1234.5, statement.rows[0].amount, 0.0001)
        assertEquals(1234.5, statement.rows[1].amount, 0.0001)
    }

    @Test fun parsesCommaDecimals() {
        val statement = parse(
            """
            Date;Description;Amount
            2024-01-01;A;1.234,50
            2024-01-02;B;1234,50
            """.trimIndent(),
        )
        assertEquals(1234.5, statement.rows[0].amount, 0.0001)
        assertEquals(1234.5, statement.rows[1].amount, 0.0001)
    }

    @Test fun mapsDebitNegativeAndCreditPositive() {
        val statement = parse(
            """
            Date,Description,Debit,Credit
            2024-01-01,Salary,,5000.00
            2024-01-02,Rent,1200.00,
            """.trimIndent(),
        )
        assertEquals(2, statement.rows.size)
        assertEquals(5000.0, statement.rows[0].amount, 0.0001)
        assertEquals(-1200.0, statement.rows[1].amount, 0.0001)
    }

    @Test fun keepsSignOfSingleAmountColumn() {
        val statement = parse(
            """
            Date,Description,Amount
            2024-01-01,Refund,50.00
            2024-01-02,Purchase,-20.00
            """.trimIndent(),
        )
        assertEquals(50.0, statement.rows[0].amount, 0.0001)
        assertEquals(-20.0, statement.rows[1].amount, 0.0001)
    }

    @Test fun ignoresBalanceColumn() {
        val statement = parse(
            """
            Date,Description,Amount,Balance
            2024-01-01,Coffee,-10.00,990.00
            """.trimIndent(),
        )
        assertEquals(-10.0, statement.rows[0].amount, 0.0001)
    }

    @Test fun countsRejectedRowsAndSkipsBlankLines() {
        val statement = parse(
            """
            Date,Description,Amount
            2024-01-01,ok,10.00

            not-a-date,bad,5.00
            2024-01-02,bad amount,abc
            2024-01-03,ok2,20.00
            """.trimIndent(),
        )
        assertEquals(2, statement.rows.size)
        assertEquals(2, statement.rejectedCount)
    }

    @Test fun keepsQuotedFieldWithEmbeddedDelimiter() {
        val statement = parse(
            """
            Date,Description,Amount
            2024-01-01,"Coffee, large",-3.50
            """.trimIndent(),
        )
        assertEquals(1, statement.rows.size)
        assertEquals("Coffee, large", statement.rows[0].description)
        assertEquals(-3.5, statement.rows[0].amount, 0.0001)
        assertEquals(0, statement.rejectedCount)
    }

    @Test fun returnsNullWhenNoHeaderIsPresent() {
        assertEquals(null, BankCsvParser.parseStatement("just some text\nwithout a header"))
        assertNotNull(BankCsvParser.parseStatement("Date,Description,Amount\n2024-01-01,x,1.00"))
    }
}
