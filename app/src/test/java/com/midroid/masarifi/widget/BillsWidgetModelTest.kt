package com.midroid.masarifi.widget

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.masarifi.R
import com.midroid.masarifi.util.Currencies
import com.midroid.masarifi.util.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class BillsWidgetModelTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private val fmt: (Long) -> String = { Money.format(it, Currencies.of("OMR"), arabic = false) }

    @Test fun safeLineIsHiddenWithoutAPaydayAmount() {
        val data = BillsWidgetModel.build(ctx, emptyList(), LocalDate.of(2026, 3, 10), null, fmt)
        assertNull(data.safeLine)
    }

    @Test fun safeLineShowsTheDailyAmountWhenProvided() {
        val amount = 1_234L
        val data = BillsWidgetModel.build(ctx, emptyList(), LocalDate.of(2026, 3, 10), amount, fmt)
        assertEquals(ctx.getString(R.string.widget_safe_to_spend, fmt(amount)), data.safeLine)
    }
}
