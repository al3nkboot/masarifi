package com.midroid.masarifi.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.midroid.masarifi.analysis.BudgetStatus
import com.midroid.masarifi.analysis.Insights
import com.midroid.masarifi.analysis.SubscriptionInference
import com.midroid.masarifi.app
import com.midroid.masarifi.data.TxnType
import com.midroid.masarifi.util.Money
import java.time.LocalDate
import java.time.ZoneId

/**
 * Daily (and on-change) check: repeating transactions, budget 80%/100% alerts, spending spikes,
 * and one smart tip per day.
 */
class DailyCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val app = ctx.app
        val repo = app.repository
        val settings = app.settings
        val s = settings.current
        val ar = s.arabic
        val res = LocalizedRes.of(ctx, ar)
        val cur = s.currencyInfo
        val fmt: (Long) -> String = { Money.format(it, cur, ar) }
        val isQuick = tags.contains(TAG_QUICK)

        runCatching { repo.ensureDefaults(); if (!isQuick) repo.processRecurring() }

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        // Budgets follow the user's financial month (start day 1 = the calendar month).
        val period = com.midroid.masarifi.data.FinancialMonth.periodOf(today, s.financialMonthStartDay)
        val month = period.label
        val monthStart = period.start.atStartOfDay(zone).toInstant().toEpochMilli()
        val monthEnd = period.endExclusive.atStartOfDay(zone).toInstant().toEpochMilli()
        val expenses = repo.txnDao.between(monthStart, monthEnd).filter { it.type == TxnType.EXPENSE }
        // Alert flags keep their pre-3.2.0 shape for the calendar month, so nobody is re-alerted after updating.
        val flagMonth = if (s.financialMonthStartDay == 1) "$month" else "${month}_s${s.financialMonthStartDay}"
        val cats = repo.categoryDao.all().associateBy { it.id }

        // ---- budgets ----
        if (s.budgetAlerts) {
            val budgets = repo.budgetDao.all()
            for (b in budgets) {
                val spent = if (b.categoryId == 0L) expenses.sumOf { it.amount } else expenses.filter { it.categoryId == b.categoryId }.sumOf { it.amount }
                val name = if (b.categoryId == 0L) res.getString(com.midroid.masarifi.R.string.overall_budget) else cats[b.categoryId]?.name(ar) ?: continue
                val status = BudgetStatus(b.categoryId, name, b.amount, spent)
                val threshold = Insights.budgetThreshold(status) ?: continue
                val key = "budget_${flagMonth}_${b.categoryId}_$threshold"
                if (settings.flag(key)) continue
                settings.setFlag(key)
                if (threshold == 100) settings.setFlag("budget_${flagMonth}_${b.categoryId}_80")
                val title = res.getString(if (threshold == 100) com.midroid.masarifi.R.string.budget_exceeded_title else com.midroid.masarifi.R.string.budget_80_title)
                val text = res.getString(com.midroid.masarifi.R.string.budget_alert_text, name, fmt(spent), fmt(b.amount), (status.ratio * 100).toInt())
                Notifier.show(ctx, Notifier.CH_BUDGET, (2000 + b.categoryId * 2 + if (threshold == 100) 1 else 0).toInt(), title, text)
            }
        }

        // ---- spending spike (once per day) ----
        if (s.spikeAlerts && settings.lastSpikeCheckDay != today.toString()) {
            val from = today.minusDays(30).atStartOfDay(zone).toInstant().toEpochMilli()
            val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
            val tomorrowStart = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val recent = repo.txnDao.between(from, tomorrowStart).filter { it.type == TxnType.EXPENSE }
            val byDay = recent.filter { it.dateTime < todayStart }.groupBy {
                java.time.Instant.ofEpochMilli(it.dateTime).atZone(zone).toLocalDate()
            }
            val daily = (1..30).map { d -> byDay[today.minusDays(d.toLong())]?.sumOf { it.amount } ?: 0L }
            val todayTotal = recent.filter { it.dateTime >= todayStart }.sumOf { it.amount }
            if (recent.size >= 10 && Insights.isSpike(daily, todayTotal)) {
                settings.lastSpikeCheckDay = today.toString()
                Notifier.show(
                    ctx, Notifier.CH_INSIGHTS, 3001,
                    res.getString(com.midroid.masarifi.R.string.spike_title),
                    res.getString(com.midroid.masarifi.R.string.spike_text, fmt(todayTotal), fmt(daily.average().toLong())),
                )
            }
        }
        // ---- inferred subscription price rises (once per merchant + latest charge date) ----
        val subscriptions = SubscriptionInference.infer(repo.txnDao.all().map { SubscriptionInference.Charge.of(it) })
        for (sub in subscriptions) {
            if (!sub.risen) continue
            val key = "sub_rise_${sub.name.lowercase()}_${sub.lastDate}"
            if (settings.flag(key)) continue
            settings.setFlag(key)
            Notifier.show(
                ctx, Notifier.CH_INSIGHTS, 4200 + (sub.name.lowercase().hashCode() and 0x3FF),
                res.getString(com.midroid.masarifi.R.string.subs_alert_title),
                res.getString(com.midroid.masarifi.R.string.subs_alert_text, sub.name, fmt(sub.previousAmount), fmt(sub.latestAmount)),
            )
        }
        runCatching { refreshSafeToSpendNotification(ctx) }
        return Result.success()
    }

    companion object {
        const val TAG_QUICK = "quick_check"

        /** Posts / updates the optional pinned safe-to-spend line; cancels it when off or payday is unset. */
        suspend fun refreshSafeToSpendNotification(ctx: Context) {
            val app = ctx.app
            val s = app.settings.current
            if (!s.safeToSpendNotify || s.paydayDay < 1) {
                Notifier.cancel(ctx, Notifier.ID_SAFE)
                return
            }
            val plan = app.repository.safeToSpendPlan()
            if (!plan.enabled) {
                Notifier.cancel(ctx, Notifier.ID_SAFE)
                return
            }
            val res = LocalizedRes.of(ctx, s.arabic)
            Notifier.showOngoing(
                ctx, Notifier.CH_SAFE, Notifier.ID_SAFE,
                res.getString(com.midroid.masarifi.R.string.safe_to_spend_today),
                res.getString(
                    com.midroid.masarifi.R.string.safe_to_spend_notify_text,
                    Money.format(plan.daily, s.currencyInfo, s.arabic), plan.daysLeft,
                ),
            )
        }
    }
}
