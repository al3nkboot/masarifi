package com.midroid.masarifi.widget

import android.content.Context
import com.midroid.masarifi.data.FinancialMonth
import java.time.LocalDate
import java.time.YearMonth

/** Sentinel account id meaning "every account". Real account ids are auto-generated from 1. */
const val ALL_ACCOUNTS = 0L

/** Which month a spending widget shows. [FINANCIAL_MONTH] keeps the app's existing behaviour. */
enum class WidgetPeriod { FINANCIAL_MONTH, THIS_MONTH, LAST_MONTH }

/** Per-widget choices; [ALL_ACCOUNTS] and [WidgetPeriod.FINANCIAL_MONTH] are the defaults. */
data class WidgetConfig(
    val accountId: Long = ALL_ACCOUNTS,
    val period: WidgetPeriod = WidgetPeriod.FINANCIAL_MONTH,
)

/** Device-local widget options, one entry per placed widget id (never synced or backed up). */
object WidgetPrefs {
    private const val PREFS = "masarifi_widget_settings"

    private fun key(id: Int, name: String) = "widget_${id}_$name"

    fun load(context: Context, widgetId: Int): WidgetConfig {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val period = p.getString(key(widgetId, "period"), null)
            ?.let { runCatching { WidgetPeriod.valueOf(it) }.getOrNull() }
            ?: WidgetPeriod.FINANCIAL_MONTH
        return WidgetConfig(
            accountId = p.getLong(key(widgetId, "account"), ALL_ACCOUNTS),
            period = period,
        )
    }

    fun save(context: Context, widgetId: Int, config: WidgetConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(key(widgetId, "account"), config.accountId)
            .putString(key(widgetId, "period"), config.period.name)
            .apply()
    }

    fun clear(context: Context, widgetId: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(key(widgetId, "account"))
            .remove(key(widgetId, "period"))
            .apply()
    }

    /**
     * The month shown by [period]. [WidgetPeriod.THIS_MONTH] / [WidgetPeriod.LAST_MONTH] are calendar
     * months; [WidgetPeriod.FINANCIAL_MONTH] respects [financialMonthStartDay] via [FinancialMonth].
     */
    fun periodFor(today: LocalDate, financialMonthStartDay: Int, period: WidgetPeriod): FinancialMonth.Period =
        when (period) {
            WidgetPeriod.FINANCIAL_MONTH -> FinancialMonth.periodOf(today, financialMonthStartDay)
            WidgetPeriod.THIS_MONTH -> FinancialMonth.period(YearMonth.from(today), 1)
            WidgetPeriod.LAST_MONTH -> FinancialMonth.period(YearMonth.from(today).minusMonths(1), 1)
        }
}
