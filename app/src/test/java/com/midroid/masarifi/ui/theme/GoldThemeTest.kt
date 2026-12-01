package com.midroid.masarifi.ui.theme

import androidx.compose.ui.graphics.Color
import com.midroid.masarifi.R
import com.midroid.masarifi.ui.screens.themeLabelRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoldThemeTest {
    @Test
    fun goldThemeUsesWarmDarkGoldPalette() {
        assertTrue(isGoldTheme("gold"))
        assertFalse(isGoldTheme("system"))
        assertEquals(Color(0xFFD4B26A), GoldScheme.primary)
        assertEquals(Color(0xFF14110D), GoldScheme.background)
        assertEquals(Color(0xFF1E1A14), GoldScheme.surfaceContainer)
    }

    @Test
    fun goldThemeHasItsOwnLabel() {
        assertEquals(R.string.theme_gold, themeLabelRes("gold"))
        assertEquals(R.string.theme_dark, themeLabelRes("dark"))
        assertEquals(R.string.theme_light, themeLabelRes("light"))
        assertEquals(R.string.theme_system, themeLabelRes("system"))
    }
}
