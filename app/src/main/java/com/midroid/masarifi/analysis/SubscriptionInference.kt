package com.midroid.masarifi.analysis

import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.TxnType

/**
 * Finds likely subscriptions in the user's expense history: the same merchant (or note when the merchant is
 * blank) charged at least 3 times at a roughly weekly, monthly or yearly rhythm.
 * Pure Kotlin so it can be unit-tested; amounts are milli-units like everywhere else.
 */
object SubscriptionInference {
    const val WEEKLY = 0
    const val MONTHLY = 1
    const val YEARLY = 2

    private const val DAY_MS = 86_400_000L

    /** One expense charge (a subset of [Txn] so tests do not need the database entity). */
    data class Charge(
        val amount: Long,
        val dateTime: Long,
        val merchant: String? = null,
        val note: String = "",
        val categoryId: Long? = null,
        val type: Int = TxnType.EXPENSE,
    ) {
        companion object {
            fun of(t: Txn) = Charge(t.amount, t.dateTime, t.merchant, t.note, t.categoryId, t.type)
        }
    }

    data class Subscription(
        val name: String,
        val interval: Int,
        val yearlyCost: Long,
        val latestAmount: Long,
        val previousAmount: Long,
        val risen: Boolean,
        val lastDate: Long,
        val count: Int,
    )

    fun infer(charges: List<Charge>): List<Subscription> {
        val groups = linkedMapOf<String, MutableList<Charge>>()
        for (c in charges) {
            if (c.type != TxnType.EXPENSE || c.amount <= 0) continue
            val merchant = c.merchant?.trim().orEmpty()
            val name = merchant.ifBlank { c.note.trim() }
            if (name.isBlank()) continue
            groups.getOrPut(name.lowercase()) { mutableListOf() }.add(c)
        }
        return groups.values.mapNotNull { group ->
            if (group.size < 3) return@mapNotNull null
            val sorted = group.sortedBy { it.dateTime }
            val gaps = sorted.zipWithNext { a, b ->
                (Math.floorDiv(b.dateTime, DAY_MS) - Math.floorDiv(a.dateTime, DAY_MS)).toInt()
            }.sorted()
            val interval = intervalOf(gaps) ?: return@mapNotNull null
            val latest = sorted.last()
            val previous = sorted[sorted.size - 2]
            val name = sorted.first().merchant?.trim().orEmpty().ifBlank { sorted.first().note.trim() }
            val multiplier = when (interval) {
                WEEKLY -> 52
                MONTHLY -> 12
                else -> 1
            }
            Subscription(
                name = name,
                interval = interval,
                yearlyCost = latest.amount * multiplier,
                latestAmount = latest.amount,
                previousAmount = previous.amount,
                risen = latest.amount > previous.amount,
                lastDate = latest.dateTime,
                count = sorted.size,
            )
        }.sortedWith(compareByDescending<Subscription> { it.yearlyCost }.thenBy { it.name.lowercase() })
    }

    /**
     * The interval whose range contains the median gap, or null. The extra "most gaps in range" check stops an
     * even-sized group whose two middle gaps average into a range (e.g. 2 and 58 days) from counting as a rhythm.
     */
    private fun intervalOf(sortedGaps: List<Int>): Int? {
        val mid = sortedGaps.size / 2
        val median = if (sortedGaps.size % 2 == 1) sortedGaps[mid] else (sortedGaps[mid - 1] + sortedGaps[mid]) / 2
        val interval = when (median) {
            in 6..8 -> WEEKLY
            in 25..35 -> MONTHLY
            in 350..380 -> YEARLY
            else -> return null
        }
        val range = when (interval) {
            WEEKLY -> 6..8
            MONTHLY -> 25..35
            else -> 350..380
        }
        return interval.takeIf { sortedGaps.count { g -> g in range } * 2 >= sortedGaps.size }
    }
}
