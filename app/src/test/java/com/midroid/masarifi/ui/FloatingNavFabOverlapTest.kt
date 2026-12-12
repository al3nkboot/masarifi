package com.midroid.masarifi.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.masarifi.MainActivity
import com.midroid.masarifi.app
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.TxnType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.YearMonth
import java.time.ZoneId

/** 3.2.1: after the nav hides on scroll down and returns on scroll up, the FAB must sit fully above it. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xhdpi")
class FloatingNavFabOverlapTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun fabBottom() = rule.onNodeWithTag("home_fab").getUnclippedBoundsInRoot().bottom
    private fun navTop() = rule.onNodeWithTag("floating_nav").getUnclippedBoundsInRoot().top

    private fun assertFabAboveNav(where: String) {
        rule.waitForIdle()
        val fab = fabBottom()
        val nav = navTop()
        assertTrue("$where: FAB bottom $fab must be <= nav top $nav", fab <= nav)
    }

    @Test fun fabReturnsAboveNavAfterHideAndShow() {
        val app = rule.activity.app
        runBlocking {
            val repo = app.repository
            repo.ensureDefaults()
            repo.txnDao.all().forEach { repo.txnDao.delete(it) }
            val cash = repo.accountDao.all().first().id
            val food = repo.categoryDao.all().first { it.key == "food" }.id
            val start = YearMonth.now().atDay(1).atTime(9, 0)
            val zone = ZoneId.systemDefault()
            repeat(60) { i ->
                repo.txnDao.insert(
                    Txn(
                        type = TxnType.EXPENSE, amount = 1000L + i, accountId = cash, categoryId = food,
                        note = "row $i",
                        dateTime = start.plusMinutes(i.toLong()).atZone(zone).toInstant().toEpochMilli(),
                    ),
                )
            }
        }
        rule.waitUntil(20_000) { rule.onAllNodesWithTag("trans_daily_list").fetchSemanticsNodes().isNotEmpty() }
        assertFabAboveNav("initially")
        val fabWhenVisible = fabBottom()
        val navTopWhenVisible = navTop()

        // Swipe along the side, away from the centred FAB, so the gesture reaches the list.
        fun swipeContent(up: Boolean) = rule.onNodeWithTag("trans_daily_list").performTouchInput {
            val x = width * 0.9f
            // Stay above the floating nav so the gesture reaches the list, not the pill.
            swipe(
                start = Offset(x, if (up) height * 0.7f else height * 0.1f),
                end = Offset(x, if (up) height * 0.1f else height * 0.7f),
                durationMillis = 200,
            )
        }
        repeat(3) {
            swipeContent(up = true)
            rule.waitForIdle()
        }
        assertTrue(
            "nav should hide after scrolling down",
            rule.onAllNodesWithTag("floating_nav").fetchSemanticsNodes().isEmpty(),
        )
        rule.waitForIdle()
        val fabWhenHidden = fabBottom()
        assertTrue("FAB should lower when the nav hides", fabWhenHidden > fabWhenVisible)
        assertTrue(
            "hidden FAB should sit below the line where the nav was",
            fabWhenHidden > navTopWhenVisible,
        )

        swipeContent(up = false)
        rule.waitUntil(20_000) { rule.onAllNodesWithTag("floating_nav").fetchSemanticsNodes().isNotEmpty() }
        assertFabAboveNav("after nav returns")
    }
}
