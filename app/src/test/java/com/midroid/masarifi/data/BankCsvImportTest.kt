package com.midroid.masarifi.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class BankCsvImportTest {

    @Test fun previewCountsImportableDuplicatesZerosAndRejected() {
        val statement = BankStatement(
            rows = listOf(
                BankRow(LocalDate.of(2024, 1, 1), "Coffee", -2.5),
                BankRow(LocalDate.of(2024, 1, 2), "Coffee", -2.5),
                BankRow(LocalDate.of(2024, 1, 2), "Coffee", -2.5),
                BankRow(LocalDate.of(2024, 1, 3), "Zero", 0.0),
                BankRow(LocalDate.of(2024, 1, 4), "Salary", 100.0),
            ),
            rejectedCount = 1,
        )
        val existing = setOf(Triple(LocalDate.of(2024, 1, 1), "Coffee", 2500L))

        val preview = BankCsvImport.preview(statement, existing)

        assertEquals(6, preview.total)
        assertEquals(2, preview.importable)
        assertEquals(4, preview.skipped)
        assertEquals(5, preview.sample.size)
        assertEquals("Coffee", preview.sample.first().description)
    }
}
