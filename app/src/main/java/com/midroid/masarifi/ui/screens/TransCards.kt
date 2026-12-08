package com.midroid.masarifi.ui.screens

// 3.1.0: leaf composables of the Transactions screen, moved out of TransScreen.kt so the screen file
// keeps only the orchestration. Behaviour and test tags are unchanged.

import com.midroid.masarifi.ui.icon
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.runtime.mutableFloatStateOf
import kotlin.math.roundToInt
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midroid.masarifi.R
import com.midroid.masarifi.analysis.SafeToSpend
import com.midroid.masarifi.data.Account
import com.midroid.masarifi.data.AppSettings
import com.midroid.masarifi.data.Category
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.CarryOver
import com.midroid.masarifi.data.TxnType
import com.midroid.masarifi.ui.AppViewModel
import com.midroid.masarifi.ui.Fmt
import com.midroid.masarifi.ui.Route
import com.midroid.masarifi.ui.components.EmptyState
import com.midroid.masarifi.ui.components.MonthSwitcher
import com.midroid.masarifi.ui.components.ProgressBar
import com.midroid.masarifi.ui.components.SummaryRow
import com.midroid.masarifi.ui.components.TxnRow
import com.midroid.masarifi.ui.components.TxnSelection
import com.midroid.masarifi.ui.components.SelectionTopBar
import com.midroid.masarifi.ui.components.SelectionEffects
import com.midroid.masarifi.ui.components.rememberTxnSelection
import com.midroid.masarifi.ui.components.click
import com.midroid.masarifi.ui.theme.AppTheme
import com.midroid.masarifi.ui.theme.Brand
import com.midroid.masarifi.ui.theme.GoldAccent
import com.midroid.masarifi.ui.theme.GoldHeroGradient
import com.midroid.masarifi.ui.theme.LocalGoldTheme
import com.midroid.masarifi.ui.theme.Spacing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun DayHeader(date: LocalDate, list: List<Txn>, s: AppSettings, onClick: (() -> Unit)? = null, carry: Long = 0L) {
    val c = AppTheme.colors
    val inc = list.filter { it.type == TxnType.INCOME }.sumOf { it.amount } + maxOf(carry, 0L)
    val exp = list.filter { it.type == TxnType.EXPENSE }.sumOf { it.amount } + maxOf(-carry, 0L)
    val net = inc - exp
    val today = LocalDate.now()
    val title = when (date) {
        today -> stringResource(R.string.today_label)
        today.minusDays(1) -> stringResource(R.string.yesterday_label)
        else -> "${Fmt.weekdayShort(date.dayOfWeek, s.arabic)} ${date.dayOfMonth}"
    }
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.md, bottom = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = c.muted, modifier = Modifier.weight(1f))
        Text(
            "\u200E" + (if (net > 0) "+" else "") + Fmt.money(net, s, false), style = com.midroid.masarifi.ui.theme.Amount,
            fontSize = 13.sp, color = if (net >= 0) c.income else c.muted,
        )
    }
}

@Composable
fun CarryOverRow(amount: Long, s: AppSettings) {
    val c = AppTheme.colors
    val color = if (amount >= 0) c.income else c.expense
    androidx.compose.material3.ListItem(
        modifier = Modifier.fillMaxWidth().testTag("carry_over_row"),
        colors = androidx.compose.material3.ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = { com.midroid.masarifi.ui.components.CategoryBadge("↩", color) },
        headlineContent = { Text(stringResource(R.string.carry_over_line), style = MaterialTheme.typography.bodyLarge) },
        trailingContent = {
            Text(
                "\u200E" + (if (amount > 0) "+" else "") + Fmt.money(amount, s, false),
                style = com.midroid.masarifi.ui.theme.Amount, color = color,
            )
        },
    )
}

@Composable
fun InfoCard(title: String, content: @Composable () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.xs, vertical = Spacing.sm - Spacing.xxs),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(Spacing.lg)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(Spacing.sm))
            content()
        }
    }
}

@Composable
fun TypeToggle(text: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .border(1.dp, if (selected) color else AppTheme.colors.divider, RoundedCornerShape(6.dp))
            .background(if (selected) color.copy(alpha = 0.12f) else Color.Transparent, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = Spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) color else AppTheme.colors.muted, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

/** Compact one-line home card: net worth (assets - liabilities) and the closest savings goal (2.7.0). */
@Composable
fun HomeOverview(
    netWorth: com.midroid.masarifi.data.NetWorth,
    topGoal: com.midroid.masarifi.data.SavingsGoal?,
    saved: Long,
    s: AppSettings,
    onGoals: () -> Unit,
    expanded: Boolean = true,
    onToggle: () -> Unit = {},
) {
    val c = AppTheme.colors
    val gold = LocalGoldTheme.current
    val shape = MaterialTheme.shapes.medium
    Card(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.md, vertical = Spacing.xxs).testTag("home_overview"),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = if (gold) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        // One tappable line: the net worth stays visible, the goal block folds away.
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.net_worth), style = MaterialTheme.typography.labelSmall, color = if (gold) Color.White.copy(alpha = 0.8f) else c.muted, maxLines = 1)
            Spacer(Modifier.width(Spacing.xs))
            Text(
                "\u200E" + Fmt.money(netWorth.net, s),
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                color = if (gold) Color(0xFFF3E3BC) else if (netWorth.net >= 0) c.income else c.expense, maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            if (topGoal != null) Text(stringResource(R.string.goal_percent, com.midroid.masarifi.data.GoalLogic.percent(saved, topGoal.target)), style = MaterialTheme.typography.labelSmall, color = if (gold) GoldAccent else MaterialTheme.colorScheme.primary)
            Icon(
                if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null, tint = if (gold) Color.White.copy(alpha = 0.8f) else c.muted, modifier = Modifier.size(20.dp),
            )
        }
        if (!expanded) return@Card
        Row(
            Modifier
                .background(if (gold) Brush.linearGradient(GoldHeroGradient) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
                .then(if (gold) Modifier.border(1.dp, GoldAccent.copy(alpha = 0.6f), shape) else Modifier)
                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).clickable(onClick = onGoals).testTag("home_goal")) {
                if (topGoal != null) {
                    val pct = com.midroid.masarifi.data.GoalLogic.percent(saved, topGoal.target)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(topGoal.name, style = MaterialTheme.typography.labelSmall, color = if (gold) Color.White.copy(alpha = 0.8f) else c.muted, maxLines = 1, modifier = Modifier.weight(1f))
                        Text(stringResource(R.string.goal_percent, pct), style = MaterialTheme.typography.labelSmall, color = if (gold) GoldAccent else MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(Spacing.xs))
                    ProgressBar(com.midroid.masarifi.data.GoalLogic.progress(saved, topGoal.target), goal = true)
                } else {
                    Text(stringResource(R.string.goals), style = MaterialTheme.typography.labelSmall, color = if (gold) Color.White.copy(alpha = 0.8f) else c.muted, maxLines = 1)
                    Text("+ " + stringResource(R.string.goal_add), style = MaterialTheme.typography.labelLarge, color = if (gold) GoldAccent else MaterialTheme.colorScheme.primary, maxLines = 1)
                }
            }
        }
    }
}

