package com.midroid.masarifi.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.masarifi.analysis.SafeToSpend
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * PR #4 review, item A1: payday must be settable, changeable and clearable from «المزيد».
 *
 * The row lost its click handler, so the only way in was a strip that hides once safe-to-spend is
 * on. These tests pin the whole path the row drives: write the day, read it back after a restart,
 * edit it, clear it, and the safe-to-spend plan following each step.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class PaydaySettingsTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private val today = LocalDate.of(2026, 12, 8)

    private fun planFor(day: Int) = SafeToSpend.compute(
        current = 300_000, rules = emptyList(), unpaidBills = 0, plannedSavings = 0,
        paydayDay = day, today = today, now = 0L, advance = { balance, _ -> balance },
    )

    @Test
    fun paydayIsSetThenEditedThenClearedFromOnePlace() {
        // Set: the same call the «المزيد» row makes through the payday dialog.
        SettingsStore(ctx).update { it.copy(paydayDay = 25) }
        var stored = SettingsStore(ctx).current // a restart reads the saved value back
        assertEquals(25, stored.paydayDay)
        var plan = planFor(stored.paydayDay)
        assertTrue(plan.enabled)
        assertEquals(LocalDate.of(2026, 12, 25), plan.payday)

        // Edit.
        SettingsStore(ctx).update { it.copy(paydayDay = 28) }
        stored = SettingsStore(ctx).current
        assertEquals(28, stored.paydayDay)
        plan = planFor(stored.paydayDay)
        assertTrue(plan.enabled)
        assertEquals(LocalDate.of(2026, 12, 28), plan.payday)

        // Clear (0 = unset, the «غير محدد» choice in the dialog).
        SettingsStore(ctx).update { it.copy(paydayDay = 0) }
        stored = SettingsStore(ctx).current
        assertEquals(0, stored.paydayDay)
        assertFalse("clearing payday turns safe-to-spend off", planFor(stored.paydayDay).enabled)
    }
}
