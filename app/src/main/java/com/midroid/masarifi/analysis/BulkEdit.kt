package com.midroid.masarifi.analysis

import com.midroid.masarifi.data.Category
import com.midroid.masarifi.data.Txn

/**
 * Pure apply/skip decisions for bulk edit over the multi-selection (3.3.0).
 * The caller runs the actual writes for [Plan.applyIds] and reports
 * `applyIds.size` changed and [Plan.skipped] skipped.
 */
object BulkEdit {
    data class Plan(val applyIds: List<Long>, val skipped: Int)

    /**
     * Changing the category to [category]: only transactions of the category's
     * own type change (an expense category never lands on income, and transfers
     * have no category). Rows already in [category] are skipped, not rewritten,
     * so their sync version is not bumped for a no-op.
     */
    fun categoryPlan(txns: List<Txn>, category: Category): Plan {
        val apply = txns.filter { it.type == category.type && it.categoryId != category.id }
        return Plan(apply.map { it.id }, txns.size - apply.size)
    }

    /**
     * Adding one tag: every selected transaction gets it (transfers included,
     * like tag stats) except those already carrying it ([alreadyTagged] ids);
     * their other tags are untouched either way.
     */
    fun tagPlan(txns: List<Txn>, alreadyTagged: Set<Long>): Plan {
        val apply = txns.filter { it.id !in alreadyTagged }
        return Plan(apply.map { it.id }, txns.size - apply.size)
    }
}
