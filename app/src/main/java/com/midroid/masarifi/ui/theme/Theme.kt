package com.midroid.masarifi.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

object Brand {
    val Coral = Color(0xFFF25C54)
    val CoralDark = Color(0xFFD9443D)
    val Blue = Color(0xFF4A90E2)
    val Orange = Color(0xFFF5A623)
    val Green = Color(0xFF3DBE7A)
    val Red = Color(0xFFEF5350)
    val Amber = Color(0xFFE6A23C)
    val ErrorDark = Color(0xFFFFB4AB)
    val ErrorLight = Color(0xFFBA1A1A)
    val Chart = listOf(
        Color(0xFFF25C54), Color(0xFFF5A623), Color(0xFFF8D347), Color(0xFF7ED321), Color(0xFF3DBE7A),
        Color(0xFF4A90E2), Color(0xFF7B61FF), Color(0xFFBD10E0), Color(0xFFFF7AA2), Color(0xFF50E3C2),
        Color(0xFF9B9B9B), Color(0xFFB8860B),
    )
}

data class ExtraColors(
    val income: Color,
    val expense: Color,
    val transfer: Color,
    val muted: Color,
    val divider: Color,
    val card: Color,
    val chip: Color,
    val positive: Color = Brand.Green,
    val negative: Color = Brand.Red,
    val warning: Color = Brand.Amber,
    val chart: List<Color> = Brand.Chart,
)

val LocalExtraColors = staticCompositionLocalOf {
    ExtraColors(Brand.Blue, Brand.Coral, Color.White, Color.Gray, Color.DarkGray, Color.DarkGray, Color.DarkGray)
}

private val DarkScheme = darkColorScheme(
    primary = Brand.Coral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A2422),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Brand.Blue,
    onSecondary = Color.White,
    background = Color(0xFF1E1F22),
    onBackground = Color(0xFFECECEE),
    surface = Color(0xFF1E1F22),
    onSurface = Color(0xFFECECEE),
    surfaceVariant = Color(0xFF2B2C30),
    onSurfaceVariant = Color(0xFFA3A4AA),
    surfaceContainer = Color(0xFF26272B),
    surfaceContainerHigh = Color(0xFF2E2F33),
    surfaceContainerHighest = Color(0xFF36373C),
    surfaceContainerLow = Color(0xFF232427),
    surfaceContainerLowest = Color(0xFF18191B),
    outline = Color(0xFF4A4B50),
    outlineVariant = Color(0xFF34353A),
    error = Brand.ErrorDark,
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    secondaryContainer = Color(0xFF233A57),
    onSecondaryContainer = Color(0xFFD3E4FF),
)

private val LightScheme = lightColorScheme(
    primary = Brand.Coral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD6),
    onPrimaryContainer = Color(0xFF410002),
    secondary = Brand.Blue,
    background = Color(0xFFF6F6F8),
    surface = Color(0xFFF6F6F8),
    surfaceVariant = Color(0xFFE9E9EE),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF0F0F3),
    surfaceContainerHighest = Color(0xFFE6E6EA),
    surfaceContainerLow = Color(0xFFFFFFFF),
    error = Brand.ErrorLight,
    errorContainer = Color(0xFFFFDAD6),
    secondaryContainer = Color(0xFFD3E4FF),
    onSecondaryContainer = Color(0xFF001C38),
)

/** Gold theme palette, reused from مواقيتي 2 ("dark gold"): warm near-black, gold accent, hairline borders. */
val GoldAccent = Color(0xFFD4B26A)
val GoldBg = Color(0xFF14110D)
val GoldHairline = Color(0xFF3A3226)

/** Navy cover used by مواقيتي's home hero card (its Fajr gradient). */
val GoldHeroGradient = listOf(Color(0xFF1B2350), Color(0xFF34488A))

internal val GoldScheme = darkColorScheme(
    primary = GoldAccent, onPrimary = Color(0xFF2A1F05), primaryContainer = Color(0xFF3D3220), onPrimaryContainer = Color(0xFFF3E3BC),
    secondary = GoldAccent, onSecondary = Color(0xFF2A1F05), secondaryContainer = Color(0xFF3D3220), onSecondaryContainer = Color(0xFFF3E3BC),
    background = GoldBg, onBackground = Color(0xFFEDE6D8), surface = GoldBg, onSurface = Color(0xFFEDE6D8),
    surfaceVariant = Color(0xFF2A241C), onSurfaceVariant = Color(0xFFB5AA95), outline = GoldHairline, outlineVariant = GoldHairline,
    surfaceContainerLowest = Color(0xFF100D0A), surfaceContainerLow = Color(0xFF1A1611), surfaceContainer = Color(0xFF1E1A14),
    surfaceContainerHigh = Color(0xFF221D17), surfaceContainerHighest = Color(0xFF26211A),
)

/** True inside the gold theme; the home overview/safe-to-spend use it for the navy hero card. */
val LocalGoldTheme = staticCompositionLocalOf { false }

/** Resolves the stored theme string; "gold" is always the gold dark look (never follows the system). */
internal fun isGoldTheme(theme: String) = theme == "gold"

@Composable
fun MasarifiTheme(theme: String, content: @Composable () -> Unit) {
    if (isGoldTheme(theme)) {
        val extra = ExtraColors(
            income = Color(0xFF9CCF8F), expense = Color(0xFFE0846F), transfer = Color(0xFFEDE6D8),
            muted = Color(0xFFB5AA95), divider = GoldHairline, card = Color(0xFF1E1A14), chip = Color(0xFF2A241C),
            positive = Color(0xFF9CCF8F), negative = Color(0xFFE0846F), warning = Color(0xFFE9B949),
            chart = listOf(
                GoldAccent, Color(0xFFE9B949), Color(0xFFC9A227), Color(0xFF9CCF8F), Color(0xFF6FA8DC),
                Color(0xFFD98E73), Color(0xFFB5AA95), Color(0xFF8E7CC3), Color(0xFF76A5AF), Color(0xFFF3E3BC),
            ),
        )
        CompositionLocalProvider(LocalExtraColors provides extra, LocalGoldTheme provides true) {
            MaterialTheme(colorScheme = GoldScheme, typography = GoldTypography, shapes = AppShapes, content = content)
        }
        return
    }
    val dark = when (theme) {
        "light" -> false
        "system" -> isSystemInDarkTheme()
        else -> true
    }
    val extra = if (dark) {
        ExtraColors(Brand.Blue, Brand.Coral, Color(0xFFECECEE), Color(0xFF8E8F95), Color(0xFF303135), Color(0xFF26272B), Color(0xFF3A3B40), positive = Color(0xFF4CAF50), negative = Brand.Red, warning = Brand.Amber)
    } else {
        ExtraColors(Color(0xFF2F7BD6), Brand.CoralDark, Color(0xFF222222), Color(0xFF7A7A80), Color(0xFFE2E2E6), Color.White, Color(0xFFE6E6EA), positive = Color(0xFF2E7D32), negative = Color(0xFFC62828), warning = Color(0xFFB26A00))
    }
    CompositionLocalProvider(LocalExtraColors provides extra) {
        MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme, typography = AppTypography, shapes = AppShapes, content = content)
    }
}

object AppTheme {
    val colors: ExtraColors
        @Composable get() = LocalExtraColors.current
}
