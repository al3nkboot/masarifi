package com.midroid.masarifi.ui

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.masarifi.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * PR #4 review, item A1: the «يوم الراتب» row in «المزيد» must open its picker.
 *
 * The row had lost its click handler, so the day could only be changed from a strip that hides once
 * safe-to-spend is on. With the dialog open the title appears twice (the row and the dialog).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PaydayRowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun thePaydayRowOpensItsPicker() {
        val title = "يوم الراتب في الشهر"
        rule.waitUntil(20_000) { rule.onAllNodesWithText("المزيد").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("المزيد").performClick()

        rule.onNodeWithText(title).performScrollTo().performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText(title).fetchSemanticsNodes().size >= 2 }
        // The dialog lists every day plus «غير محدد», so the day 31 option only exists once it is open.
        org.junit.Assert.assertTrue("the day options are listed", rule.onAllNodesWithText("31").fetchSemanticsNodes().isNotEmpty())
    }
}
