package com.midroid.masarifi.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.midroid.masarifi.ui.theme.AppTheme

/** Space the bar takes above the system navigation inset: 80dp bar + 2 × 12dp outer padding. */
val FloatingNavContentInset = 104.dp

/** Bottom padding for scrollable home content: clears the floating nav and the system navigation bar. */
@Composable
fun floatingNavContentBottomPadding(): Dp =
    FloatingNavContentInset + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

/**
 * Scroll direction tracker for the floating bottom nav: scrolling down hides it, scrolling up
 * brings it back. Small movements accumulate until they pass [thresholdPx], so a finger resting
 * or jittering on a list does not flicker the bar. Pure logic, unit-tested.
 *
 * Deltas follow Compose nested-scroll signs: negative = content moving up (scrolling down).
 */
class FloatingNavScroll(private val thresholdPx: Float) {
    // Backed by a Compose state so the nav and the FAB read one observable source of truth.
    private val visibleState = androidx.compose.runtime.mutableStateOf(true)
    var visible: Boolean
        get() = visibleState.value
        private set(value) { visibleState.value = value }
    private var accumulated: Float = 0f

    /** Feeds one consumed scroll delta; returns the (possibly unchanged) visibility. */
    fun onScroll(deltaY: Float): Boolean {
        if (deltaY == 0f) return visible
        // Direction change starts a fresh accumulation.
        if ((deltaY < 0f) != (accumulated < 0f)) accumulated = 0f
        accumulated += deltaY
        when {
            visible && accumulated <= -thresholdPx -> { visible = false; accumulated = 0f }
            !visible && accumulated >= thresholdPx -> { visible = true; accumulated = 0f }
        }
        return visible
    }

    fun show() { visible = true; accumulated = 0f }
}

/**
 * Material 3 bottom navigation floating above the content in a rounded surface.
 * Row order follows the layout direction, so Arabic RTL mirrors it automatically.
 */
@Composable
fun FloatingBottomNav(
    visible: Boolean,
    selected: Int,
    items: List<Pair<Int, ImageVector>>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(tween(260, easing = FastOutSlowInEasing), initialOffsetY = { it + 48 }) + fadeIn(tween(200)),
        exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing), targetOffsetY = { it + 48 }) + fadeOut(tween(180)),
        modifier = modifier,
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth().testTag("floating_nav"),
            ) {
                NavigationBar(containerColor = Color.Transparent, tonalElevation = 0.dp, windowInsets = WindowInsets(0, 0, 0, 0)) {
                    items.forEachIndexed { i, (label, icon) ->
                        NavigationBarItem(
                            selected = selected == i,
                            onClick = { onSelect(i) },
                            icon = { Icon(icon, null) },
                            label = { Text(stringResource(label), maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = AppTheme.colors.muted,
                                unselectedTextColor = AppTheme.colors.muted,
                            ),
                            modifier = Modifier.testTag("nav_$i"),
                        )
                    }
                }
            }
        }
    }
}
