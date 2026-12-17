package com.midroid.masarifi.analysis

import com.midroid.masarifi.data.Category
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.TxnType
import org.junit.Assert.assertEquals
import org.junit.Test

class BulkEditTest {

    private fun txn(id: Long, type: Int, categoryId: Long? = null) =
        Txn(id = id, type = type, amount = 1_000, accountId = 1, categoryId = categoryId, dateTime = 0)

    private fun cat(id: Long, type: Int) = Category(id = id, type = type, nameAr = "تصنيف", nameEn = "Cat", emoji = "")

    @Test
    fun categoryPlan_onlySameTypeChanges_transfersAndAlreadyThereSkip() {
        val food = cat(5, TxnType.EXPENSE)
        val txns = listOf(
            txn(1, TxnType.EXPENSE, categoryId = 9), // changes
            txn(2, TxnType.EXPENSE, categoryId = null), // changes (uncategorized)
            txn(3, TxnType.EXPENSE, categoryId = 5), // already there: skipped
            txn(4, TxnType.INCOME, categoryId = 7), // other type: skipped
            txn(5, TxnType.TRANSFER), // transfer: skipped
        )
        assertEquals(BulkEdit.Plan(listOf(1L, 2L), skipped = 3), BulkEdit.categoryPlan(txns, food))
    }

    @Test
    fun categoryPlan_incomeCategoryOnlyTouchesIncome() {
        val salary = cat(3, TxnType.INCOME)
        val txns = listOf(
            txn(1, TxnType.INCOME, categoryId = 8),
            txn(2, TxnType.EXPENSE, categoryId = 8),
            txn(3, TxnType.TRANSFER),
        )
        assertEquals(BulkEdit.Plan(listOf(1L), skipped = 2), BulkEdit.categoryPlan(txns, salary))
    }

    @Test
    fun tagPlan_appliesToAllIncludingTransfers_exceptAlreadyTagged() {
        val txns = listOf(
            txn(1, TxnType.EXPENSE),
            txn(2, TxnType.INCOME),
            txn(3, TxnType.TRANSFER),
            txn(4, TxnType.EXPENSE), // already has the tag
        )
        assertEquals(BulkEdit.Plan(listOf(1L, 2L, 3L), skipped = 1), BulkEdit.tagPlan(txns, alreadyTagged = setOf(4L)))
    }

    @Test
    fun plans_emptySelection() {
        assertEquals(BulkEdit.Plan(emptyList(), 0), BulkEdit.categoryPlan(emptyList(), cat(5, TxnType.EXPENSE)))
        assertEquals(BulkEdit.Plan(emptyList(), 0), BulkEdit.tagPlan(emptyList(), emptySet()))
    }
}
