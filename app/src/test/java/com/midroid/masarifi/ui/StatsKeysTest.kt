package com.midroid.masarifi.ui

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.masarifi.data.AppSettings
import com.midroid.masarifi.data.Category
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.TxnType
import com.midroid.masarifi.ui.screens.sliceKey
import com.midroid.masarifi.ui.screens.slices
import com.midroid.masarifi.ui.screens.trendKey
import com.midroid.masarifi.ui.screens.trendRows
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * PR #4 review, item A2: the statistics tabs must never key their rows by a label.
 *
 * Two categories can share a name, every deleted or unknown category falls back to the same
 * «no category» label, and rows without a category all share null. A duplicate key makes
 * LazyColumn throw, so these tests pin one unique key per row for exactly that data.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class StatsKeysTest {
    private val s = AppSettings(language = "ar")

    private fun cat(id: Long, name: String) = Category(id = id, type = TxnType.EXPENSE, nameAr = name, nameEn = name, emoji = "🍽")

    private fun txn(categoryId: Long?, amount: Long) =
        Txn(type = TxnType.EXPENSE, amount = amount, accountId = 1L, categoryId = categoryId, dateTime = 0L)

    // Two categories with the same name, one row with no category, and two ids of deleted categories (98, 99).
    private val cats = listOf(cat(1, "طعام"), cat(2, "طعام"))
    private val rows = listOf(txn(1, 100_000), txn(2, 200_000), txn(null, 300_000), txn(99, 400_000), txn(98, 500_000))

    @Test
    fun trendRowsAreKeyedUniquelyWhenNamesRepeatAndCategoriesAreGone() {
        val trend = trendRows(rows, emptyList(), cats, s, noCat = "بدون فئة")

        assertEquals(5, trend.size)
        assertEquals("the two same-named categories keep their own rows", 2, trend.count { it.label == "🍽 طعام" })
        assertEquals("no category and both deleted ids share one label", 3, trend.count { it.label == "بدون فئة" })
        assertEquals("every trend row has its own key", trend.size, trend.map(::trendKey).toSet().size)
    }

    @Test
    fun pieRowsAreKeyedUniquelyForTheSameData() {
        val pie = slices(rows, cats, TxnType.EXPENSE, s, noCat = "بدون فئة")

        assertEquals(5, pie.size)
        assertEquals("every pie row has its own key", pie.size, pie.map(::sliceKey).toSet().size)
        // A deleted category keeps its own id, so it does not collapse into the real "no category" bucket.
        assertEquals(3, pie.count { it.label == "بدون فئة" })
    }
}
