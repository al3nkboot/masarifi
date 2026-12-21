package com.midroid.masarifi.widget

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class WidgetPrefsTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()

    @Before fun clearPrefs() {
        ctx.getSharedPreferences("masarifi_widget_settings", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test fun defaultsKeepExistingWidgetBehaviour() {
        val config = WidgetPrefs.load(ctx, 42)
        assertEquals(ALL_ACCOUNTS, config.accountId)
        assertEquals(WidgetPeriod.FINANCIAL_MONTH, config.period)
    }

    @Test fun choicesRoundTripPerWidgetAndClearBackToDefaults() {
        WidgetPrefs.save(ctx, 1, WidgetConfig(accountId = 7, period = WidgetPeriod.LAST_MONTH))
        WidgetPrefs.save(ctx, 2, WidgetConfig(accountId = 9, period = WidgetPeriod.THIS_MONTH))

        assertEquals(WidgetConfig(7, WidgetPeriod.LAST_MONTH), WidgetPrefs.load(ctx, 1))
        assertEquals(WidgetConfig(9, WidgetPeriod.THIS_MONTH), WidgetPrefs.load(ctx, 2))

        WidgetPrefs.clear(ctx, 1)
        assertEquals(WidgetConfig(), WidgetPrefs.load(ctx, 1))
        assertEquals(WidgetConfig(9, WidgetPeriod.THIS_MONTH), WidgetPrefs.load(ctx, 2))
    }

    @Test fun periodsFollowTheFinancialMonthStartDay() {
        val today = LocalDate.of(2026, 12, 10)

        val financial = WidgetPrefs.periodFor(today, 25, WidgetPeriod.FINANCIAL_MONTH)
        assertEquals(LocalDate.of(2026, 11, 25), financial.start)
        assertEquals(LocalDate.of(2026, 12, 25), financial.endExclusive)

        val thisMonth = WidgetPrefs.periodFor(today, 25, WidgetPeriod.THIS_MONTH)
        assertEquals(LocalDate.of(2026, 12, 1), thisMonth.start)
        assertEquals(LocalDate.of(2027, 1, 1), thisMonth.endExclusive)

        val lastMonth = WidgetPrefs.periodFor(today, 25, WidgetPeriod.LAST_MONTH)
        assertEquals(LocalDate.of(2026, 11, 1), lastMonth.start)
        assertEquals(LocalDate.of(2026, 12, 1), lastMonth.endExclusive)
    }

    @Test fun financialMonthWithStartDayOneIsTheCalendarMonth() {
        val today = LocalDate.of(2026, 12, 10)
        assertEquals(
            WidgetPrefs.periodFor(today, 1, WidgetPeriod.THIS_MONTH),
            WidgetPrefs.periodFor(today, 1, WidgetPeriod.FINANCIAL_MONTH),
        )
    }
}
