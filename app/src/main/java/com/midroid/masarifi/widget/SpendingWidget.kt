package com.midroid.masarifi.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.midroid.masarifi.MainActivity
import com.midroid.masarifi.R
import com.midroid.masarifi.app
import com.midroid.masarifi.data.FinancialMonth
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.TxnType
import com.midroid.masarifi.util.Money
import com.midroid.masarifi.work.LocalizedRes
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Pure spending totals (amounts in thousandths, like [Txn.amount]). */
data class SpendingTotals(val monthExpense: Long, val todayExpense: Long, val monthCount: Int)

object SpendingWidgetModel {
    /** Expense-only totals for [period] and [today]; income and transfers never count. */
    fun totals(
        txns: List<Txn>,
        period: FinancialMonth.Period,
        today: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
    ): SpendingTotals {
        var month = 0L
        var todayTotal = 0L
        var count = 0
        for (t in txns) {
            if (t.type != TxnType.EXPENSE) continue
            val date = Instant.ofEpochMilli(t.dateTime).atZone(zone).toLocalDate()
            if (date !in period) continue
            month += t.amount
            count++
            if (date == today) todayTotal += t.amount
        }
        return SpendingTotals(month, todayTotal, count)
    }
}

/** Home-screen widget «مصروفاتي» (plain RemoteViews, no extra libraries). */
class SpendingWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        context.app.appScope.launch {
            try { update(context, manager, ids) } finally { pending.finish() }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetPrefs.clear(context, it) }
    }

    companion object {
        suspend fun update(context: Context, manager: AppWidgetManager, ids: IntArray) {
            if (ids.isEmpty()) return
            val app = context.app
            val s = app.settings.current
            val res = LocalizedRes.of(context, s.arabic)
            val today = LocalDate.now()
            val zone = ZoneId.systemDefault()
            val fmt = { v: Long -> Money.format(v, s.currencyInfo, s.arabic) }
            val open = PendingIntent.getActivity(
                context, 8,
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            for (id in ids) {
                // Each placed widget has its own account / period choice; defaults are all accounts + financial month.
                val config = WidgetPrefs.load(context, id)
                val period = WidgetPrefs.periodFor(today, s.financialMonthStartDay, config.period)
                val from = period.start.atStartOfDay(zone).toInstant().toEpochMilli()
                val to = period.endExclusive.atStartOfDay(zone).toInstant().toEpochMilli()
                val txns = app.repository.txnDao.between(from, to).let { list ->
                    if (config.accountId == ALL_ACCOUNTS) list else list.filter { it.accountId == config.accountId }
                }
                val totals = SpendingWidgetModel.totals(txns, period, today, zone)
                val v = RemoteViews(context.packageName, R.layout.widget_spending)
                // Direction follows the app language (s.arabic), not the phone locale: the texts
                // above come from LocalizedRes.of(context, s.arabic), so an English phone with an
                // Arabic app must still lay the widget out right-to-left.
                v.setInt(R.id.sp_root, "setLayoutDirection", if (s.arabic) android.view.View.LAYOUT_DIRECTION_RTL else android.view.View.LAYOUT_DIRECTION_LTR)
                v.setTextViewText(R.id.sp_title, res.getString(R.string.spending_widget_title))
                v.setTextViewText(
                    R.id.sp_month_label,
                    res.getString(
                        when (config.period) {
                            WidgetPeriod.FINANCIAL_MONTH -> R.string.spending_widget_month
                            WidgetPeriod.THIS_MONTH -> R.string.widget_period_this
                            WidgetPeriod.LAST_MONTH -> R.string.widget_period_last
                        },
                    ),
                )
                v.setTextViewText(R.id.sp_month, fmt(totals.monthExpense))
                v.setTextViewText(R.id.sp_today, res.getString(R.string.spending_widget_today, fmt(totals.todayExpense)))
                v.setTextViewText(R.id.sp_count, res.getString(R.string.spending_widget_count, totals.monthCount))
                v.setOnClickPendingIntent(R.id.sp_root, open)
                manager.updateAppWidget(id, v)
            }
        }

        /** Re-renders all placed widgets (after transaction changes). */
        fun refresh(context: Context) {
            runCatching {
                val m = AppWidgetManager.getInstance(context) ?: return
                val ids = m.getAppWidgetIds(ComponentName(context, SpendingWidget::class.java))
                if (ids.isNotEmpty()) context.app.appScope.launch { runCatching { update(context, m, ids) } }
            }
        }
    }
}
