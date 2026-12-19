package com.midroid.masarifi.widget

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.masarifi.R
import com.midroid.masarifi.util.Currencies
import com.midroid.masarifi.util.Money
import com.midroid.masarifi.work.LocalizedRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    /** Inflates the widget layout in the given app language and lays it out at a fixed size. */
    private fun inflatedWidget(arabic: Boolean): View {
        val root = LayoutInflater.from(LocalizedRes.of(ctx, arabic)).inflate(R.layout.widget_bills, null, false)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 1080, 1920)
        return root
    }

    private fun leftInRoot(root: View, v: View): Int {
        var x = v.left
        var p = v.parent
        while (p != null && p !== root) {
            val pv = p as View
            x += pv.left
            p = pv.parent
        }
        return x
    }

    @Test fun widgetLayoutResolvesRtlInArabic() {
        val root = inflatedWidget(arabic = true)
        assertEquals(View.LAYOUT_DIRECTION_RTL, root.layoutDirection)
        // RTL: the amount sits at the end side, left of the bill name.
        assertTrue(leftInRoot(root, root.findViewById(R.id.w_amount1)) < leftInRoot(root, root.findViewById(R.id.w_name1)))
    }

    @Test fun widgetLayoutResolvesLtrInEnglish() {
        val root = inflatedWidget(arabic = false)
        assertEquals(View.LAYOUT_DIRECTION_LTR, root.layoutDirection)
        assertTrue(leftInRoot(root, root.findViewById(R.id.w_amount1)) > leftInRoot(root, root.findViewById(R.id.w_name1)))
    }
}
