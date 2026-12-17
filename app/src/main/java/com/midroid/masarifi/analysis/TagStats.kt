package com.midroid.masarifi.analysis

import com.midroid.masarifi.data.Tag
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.TxnTag
import com.midroid.masarifi.data.TxnType

/** Per-tag totals. Amounts are milli-units of the currency, like [Txn.amount]. */
data class TagStat(
    val tag: Tag,
    /** Linked transactions that still exist, transfers included. */
    val count: Int,
    val expenseTotal: Long,
    val incomeTotal: Long,
)

object TagStats {
    /**
     * One row per tag (unused tags included with zeros), sorted by expense total
     * descending, then by name. Transfers count toward [TagStat.count] but not
     * toward either total. Links to transactions that no longer exist are ignored.
     */
    fun compute(tags: List<Tag>, links: List<TxnTag>, txns: List<Txn>): List<TagStat> {
        val txnById = txns.associateBy { it.id }
        val byTag = links.groupBy { it.tagId }
        return tags.map { tag ->
            var count = 0
            var expense = 0L
            var income = 0L
            for (link in byTag[tag.id].orEmpty()) {
                val txn = txnById[link.txnId] ?: continue
                count++
                when (txn.type) {
                    TxnType.EXPENSE -> expense += txn.amount
                    TxnType.INCOME -> income += txn.amount
                }
            }
            TagStat(tag, count, expense, income)
        }.sortedWith(compareByDescending<TagStat> { it.expenseTotal }.thenBy { it.tag.name.lowercase() })
    }
}
