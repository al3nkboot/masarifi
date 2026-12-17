package com.midroid.masarifi.analysis

import com.midroid.masarifi.data.Tag
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.TxnTag
import com.midroid.masarifi.data.TxnType
import org.junit.Assert.assertEquals
import org.junit.Test

class TagStatsTest {

    private fun txn(id: Long, type: Int, amount: Long) =
        Txn(id = id, type = type, amount = amount, accountId = 1, dateTime = 0)

    @Test
    fun compute_sumsByTypeExcludesTransfersAndMissingTxns() {
        val travel = Tag(id = 1, name = "سفر")
        val work = Tag(id = 2, name = "عمل")
        val unused = Tag(id = 3, name = "جديد")
        val txns = listOf(
            txn(10, TxnType.EXPENSE, 5_000),
            txn(11, TxnType.EXPENSE, 2_500),
            txn(12, TxnType.INCOME, 9_000),
            txn(13, TxnType.TRANSFER, 7_000),
            txn(14, TxnType.EXPENSE, 1_000),
        )
        val links = listOf(
            TxnTag(txnId = 10, tagId = 1),
            TxnTag(txnId = 11, tagId = 1),
            TxnTag(txnId = 12, tagId = 1),
            TxnTag(txnId = 13, tagId = 1),
            TxnTag(txnId = 99, tagId = 1), // transaction no longer exists
            TxnTag(txnId = 14, tagId = 2),
            TxnTag(txnId = 10, tagId = 77), // unknown tag
        )

        val stats = TagStats.compute(listOf(work, unused, travel), links, txns)

        assertEquals(listOf(1L, 2L, 3L), stats.map { it.tag.id })
        assertEquals(TagStat(travel, count = 4, expenseTotal = 7_500, incomeTotal = 9_000), stats[0])
        assertEquals(TagStat(work, count = 1, expenseTotal = 1_000, incomeTotal = 0), stats[1])
        assertEquals(TagStat(unused, count = 0, expenseTotal = 0, incomeTotal = 0), stats[2])
    }

    @Test
    fun compute_tiesBreakByName() {
        val b = Tag(id = 1, name = "Beta")
        val a = Tag(id = 2, name = "alpha")
        val txns = listOf(txn(10, TxnType.EXPENSE, 1_000), txn(11, TxnType.EXPENSE, 1_000))
        val links = listOf(TxnTag(10, 1), TxnTag(11, 2))

        val stats = TagStats.compute(listOf(b, a), links, txns)

        assertEquals(listOf("alpha", "Beta"), stats.map { it.tag.name })
    }

    @Test
    fun compute_emptyInputs() {
        assertEquals(emptyList<TagStat>(), TagStats.compute(emptyList(), emptyList(), emptyList()))
    }
}
