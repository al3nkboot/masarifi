package com.midroid.masarifi.data

/**
 * Pure planning of a repeating rule's occurrences, kept out of the DB layer so it is unit-testable without Android.
 */
object RecurringLogic {
    /**
     * Occurrence dates to materialize for [rule] at [now], and the rule's next date afterwards.
     * A frozen (paused) rule is skipped entirely: nothing is generated and [Recurring.nextDate] does not move,
     * so unfreezing resumes from the same date (an overdue gap is not caught up).
     */
    fun occurrences(rule: Recurring, now: Long, advance: (Long, Int) -> Long): Pair<List<Long>, Long> {
        if (rule.frozen) return emptyList<Long>() to rule.nextDate
        var next = rule.nextDate
        val dates = ArrayList<Long>()
        var guard = 0
        while (next <= now && guard < 400) {
            dates += next
            guard++
            next = advance(next, rule.frequency)
        }
        return dates to next
    }
}
