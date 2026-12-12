package com.midroid.masarifi.ui.bills

import com.midroid.masarifi.ui.theme.Spacing

import com.midroid.masarifi.ui.icon

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midroid.masarifi.R
import com.midroid.masarifi.bills.Bill
import com.midroid.masarifi.bills.BillLogic
import com.midroid.masarifi.bills.BillPayment
import com.midroid.masarifi.bills.BillState
import com.midroid.masarifi.data.AppSettings
import com.midroid.masarifi.data.Category
import com.midroid.masarifi.ui.AppViewModel
import com.midroid.masarifi.ui.Fmt
import com.midroid.masarifi.ui.Route
import com.midroid.masarifi.ui.components.ConfirmDialog
import com.midroid.masarifi.ui.components.EmptyState
import com.midroid.masarifi.ui.components.MonthSwitcher
import com.midroid.masarifi.ui.components.SectionTitle
import com.midroid.masarifi.ui.components.floatingNavContentBottomPadding
import com.midroid.masarifi.ui.theme.AppTheme
import com.midroid.masarifi.ui.theme.Brand
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
/** «الفواتير» tab: list (overdue / soon / upcoming), calendar and payment history. */
@Composable
fun BillsScreen(vm: AppViewModel, navigate: (Route) -> Unit, modifier: Modifier) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val bills by vm.bills.collectAsStateWithLifecycle()
    val payments by vm.billPayments.collectAsStateWithLifecycle()
    val cats by vm.categories.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var paying by remember { mutableStateOf<Bill?>(null) }
    var menu by remember { mutableStateOf(false) }
    val today = vm.today()
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.importMi5g(uri) }

    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = Spacing.lg, end = Spacing.xs, top = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.tab_bills), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.bill_menu)) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.bill_import_mi5g)) }, onClick = { menu = false; importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) })
                }
            }
        }
        val month = remember(bills, today) { BillLogic.upcomingInMonth(bills, today, YearMonth.from(today)) }
        val overdue = month.filter { it.date.isBefore(today) }
        BillsSummaryCard(month.sumOf { it.amount }, month.size, overdue.sumOf { it.amount }, overdue.size, s)
        val tabs = listOf(R.string.bill_tab_list, R.string.bill_tab_calendar, R.string.bill_tab_history)
        androidx.compose.material3.PrimaryTabRow(selectedTabIndex = tab, containerColor = Color.Transparent, divider = { HorizontalDivider(color = AppTheme.colors.divider) }) {
            tabs.forEachIndexed { i, res ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(stringResource(res), maxLines = 1) },
                    selectedContentColor = MaterialTheme.colorScheme.primary, unselectedContentColor = AppTheme.colors.muted)
            }
        }
        when (tab) {
            0 -> BillList(bills, cats, s, today, onOpen = { navigate(Route.BillEdit(it.id)) }, onPay = { paying = it })
            1 -> BillCalendar(bills, payments, s, today, onOpen = { navigate(Route.BillEdit(it.id)) }, onPay = { paying = it })
            else -> PaymentHistory(vm, bills, payments, s)
        }
    }
    paying?.let { b -> PayBillDialog(vm, b, onDismiss = { paying = null }) }
}

@Composable
private fun BillsSummaryCard(monthTotal: Long, monthCount: Int, overdue: Long, overdueCount: Int, s: AppSettings) {
    val c = AppTheme.colors
    com.midroid.masarifi.ui.components.SummaryCard(
        listOf(
            Triple(stringResource(R.string.bill_due_this_month) + " (" + monthCount + ")", Fmt.money(monthTotal, s, false), c.expense),
            Triple(stringResource(R.string.bill_overdue) + " (" + overdueCount + ")", Fmt.money(overdue, s, false), if (overdueCount > 0) c.negative else c.muted),
        ),
        footer = if (s.arabic) s.currencyInfo.nameAr else s.currencyInfo.nameEn,
    )
}

@Composable
fun stateLabel(b: Bill, today: LocalDate): Pair<String, Color> {
    val d = BillLogic.daysLeft(b, today)
    val c = AppTheme.colors
    return when (BillLogic.state(b, today)) {
        BillState.OVERDUE -> stringResource(R.string.bill_overdue_days, -d) to c.negative
        BillState.DUE_TODAY -> stringResource(R.string.bill_due_today) to c.warning
        BillState.SOON -> stringResource(R.string.bill_in_days, d) to c.warning
        BillState.UPCOMING -> stringResource(R.string.bill_in_days, d) to c.muted
        BillState.INACTIVE -> stringResource(R.string.bill_inactive) to c.muted
    }
}

@Composable
private fun BillList(bills: List<Bill>, cats: List<Category>, s: AppSettings, today: LocalDate, onOpen: (Bill) -> Unit, onPay: (Bill) -> Unit) {
    val groups = remember(bills, today) {
        bills.groupBy { BillLogic.state(it, today).let { st -> if (st == BillState.DUE_TODAY) BillState.SOON else st } }
    }
    val bottomInset = maxOf(Spacing.fabClearance, floatingNavContentBottomPadding())
    LazyColumn(Modifier.fillMaxSize(), state = com.midroid.masarifi.ui.components.rememberFabAwareListState()) {
        if (bills.isEmpty()) item { EmptyState(stringResource(R.string.bill_empty)) }
        listOf(BillState.OVERDUE to R.string.bill_sec_overdue, BillState.SOON to R.string.bill_sec_soon, BillState.UPCOMING to R.string.bill_sec_upcoming, BillState.INACTIVE to R.string.bill_sec_inactive)
            .forEach { (st, title) ->
                val l = groups[st].orEmpty()
                if (l.isNotEmpty()) {
                    item(key = "h$st") { SectionTitle(stringResource(title) + " (${l.size})") }
                    items(l, key = { it.id }) { b -> BillRow(b, cats.firstOrNull { it.id == b.categoryId }, s, today, { onOpen(b) }, { onPay(b) }) }
                }
            }
        item { Spacer(Modifier.height(bottomInset)) }
    }
}

@Composable
fun BillRow(b: Bill, cat: Category?, s: AppSettings, today: LocalDate, onClick: () -> Unit, onPay: () -> Unit) {
    val c = AppTheme.colors
    val (label, color) = stateLabel(b, today)
    androidx.compose.material3.ListItem(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = androidx.compose.material3.ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = { com.midroid.masarifi.ui.components.CategoryBadge(cat?.icon ?: (com.midroid.masarifi.ui.CategoryIcons.guess(b.name) ?: "🧾"), color.takeIf { it != c.muted } ?: c.expense) },
        headlineContent = { Text(b.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
        supportingContent = {
            Column {
                Text(
                    (cat?.name(s.arabic)?.let { "$it • " } ?: "") + recurrenceLabel(b) + " • " + dateLabel(b.dueDate, s.arabic),
                    style = MaterialTheme.typography.bodySmall, color = c.muted, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = com.midroid.masarifi.ui.theme.Spacing.xs)) {
                    // «تم الدفع» sits on the start side, away from the end-aligned FAB.
                    if (b.active) androidx.compose.material3.FilledTonalButton(
                        onClick = onPay, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = com.midroid.masarifi.ui.theme.Spacing.md),
                        modifier = Modifier.height(32.dp),
                    ) { Text(stringResource(R.string.bill_paid_btn), style = MaterialTheme.typography.labelMedium, maxLines = 1) }
                    Spacer(Modifier.width(com.midroid.masarifi.ui.theme.Spacing.sm))
                    Text(label, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1)
                }
            }
        },
        trailingContent = {
            Text(Fmt.money(b.amount, s, false), style = com.midroid.masarifi.ui.theme.Amount, fontSize = 15.sp, color = c.expense, maxLines = 1)
        },
    )
}

fun dateLabel(d: LocalDate, ar: Boolean): String = d.format(DateTimeFormatter.ofPattern("d MMM yyyy", Fmt.locale(ar)))

@Composable
private fun BillCalendar(bills: List<Bill>, payments: List<BillPayment>, s: AppSettings, today: LocalDate, onOpen: (Bill) -> Unit, onPay: (Bill) -> Unit) {
    val c = AppTheme.colors
    var ym by rememberSaveable { mutableStateOf(YearMonth.from(today)) }
    var sel by rememberSaveable { mutableStateOf(today) }
    val items = remember(bills, payments, ym) { BillLogic.calendar(bills, payments, ym) }
    val first = if (s.weekStartsSaturday) DayOfWeek.SATURDAY else DayOfWeek.SUNDAY
    val cells = remember(ym, first) { BillLogic.monthGrid(ym, first) }
    val bottomInset = maxOf(Spacing.fabClearance, floatingNavContentBottomPadding())
    LazyColumn(Modifier.fillMaxSize(), state = com.midroid.masarifi.ui.components.rememberFabAwareListState()) {
        item {
            MonthSwitcher(Fmt.monthTitle(ym, s.arabic), { ym = ym.minusMonths(1) }, { ym = ym.plusMonths(1) }, Modifier.fillMaxWidth(), onLabelClick = { ym = YearMonth.from(today) })
            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.sm)) {
                (0L until 7L).map { first.plus(it) }.forEach { d ->
                    Text(Fmt.weekdayNarrow(d, s.arabic), Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = c.muted, maxLines = 1)
                }
            }
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.sm)) {
                    week.forEach { d ->
                        Box(Modifier.weight(1f).aspectRatio(1f).padding(Spacing.xxs)) {
                            if (d != null) {
                                val list = items[d].orEmpty()
                                val unpaid = list.filter { !it.paid }
                                val bg = when {
                                    d == sel -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                    d == today -> c.chip
                                    else -> Color.Transparent
                                }
                                Column(
                                    Modifier.fillMaxSize().background(bg, RoundedCornerShape(8.dp)).clickable { sel = d },
                                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(d.dayOfMonth.toString(), style = MaterialTheme.typography.bodyMedium)
                                    Row {
                                        if (unpaid.isNotEmpty()) Dot(if (d.isBefore(today)) c.negative else c.warning)
                                        if (list.any { it.paid }) Dot(c.positive)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.padding(horizontal = Spacing.lg, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Dot(c.warning); Text(" " + stringResource(R.string.bill_legend_due) + "   ", style = MaterialTheme.typography.labelSmall, color = c.muted)
                Dot(c.negative); Text(" " + stringResource(R.string.bill_overdue) + "   ", style = MaterialTheme.typography.labelSmall, color = c.muted)
                Dot(c.positive); Text(" " + stringResource(R.string.bill_legend_paid), style = MaterialTheme.typography.labelSmall, color = c.muted)
            }
            HorizontalDivider(color = c.divider)
            SectionTitle(dateLabel(sel, s.arabic))
        }
        val day = items[sel].orEmpty()
        if (day.isEmpty()) item { EmptyState(stringResource(R.string.bill_none_day)) }
        items(day, key = { "${it.bill.id}-${it.date}-${it.paid}" }) { o ->
            Row(Modifier.fillMaxWidth().clickable { onOpen(o.bill) }.padding(horizontal = Spacing.lg, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(o.bill.name, Modifier.weight(1f))
                Text(Fmt.money(o.amount, s), color = if (o.paid) c.positive else c.expense)
                Spacer(Modifier.width(Spacing.sm))
                if (o.paid) Text(stringResource(R.string.bill_legend_paid), style = MaterialTheme.typography.bodySmall, color = c.positive)
                else if (o.date == o.bill.dueDate && o.bill.active) TextButton(onClick = { onPay(o.bill) }) { Text(stringResource(R.string.bill_paid_btn)) }
            }
            HorizontalDivider(color = c.divider)
        }
        item { Spacer(Modifier.height(bottomInset)) }
    }
}

@Composable
private fun Dot(color: Color) = Box(Modifier.padding(1.dp).size(6.dp).background(color, CircleShape))

@Composable
private fun PaymentHistory(vm: AppViewModel, bills: List<Bill>, payments: List<BillPayment>, s: AppSettings) {
    val c = AppTheme.colors
    val byId = bills.associateBy { it.id }
    var deleting by remember { mutableStateOf<BillPayment?>(null) }
    val bottomInset = maxOf(Spacing.fabClearance, floatingNavContentBottomPadding())
    LazyColumn(Modifier.fillMaxSize()) {
        if (payments.isEmpty()) item { EmptyState(stringResource(R.string.bill_no_history)) }
        payments.groupBy { YearMonth.from(Fmt.toDate(it.paidAt)) }.forEach { (ym, list) ->
            item(key = "m$ym") { SectionTitle(Fmt.monthTitle(ym, s.arabic) + " • " + Fmt.money(list.sumOf { it.amount }, s)) }
            items(list, key = { it.id }) { p -> PaymentRow(p, byId[p.billId]?.name ?: "—", s) { deleting = p } }
        }
        item { Spacer(Modifier.height(bottomInset)) }
    }
    deleting?.let { p ->
        ConfirmDialog(stringResource(R.string.delete), stringResource(R.string.bill_confirm_delete_payment), stringResource(R.string.delete), { vm.deleteBillPayment(p) }, { deleting = null })
    }
}

@Composable
fun PaymentRow(p: BillPayment, name: String, s: AppSettings, onDelete: () -> Unit) {
    val c = AppTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
        Text("✅", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.bill_paid_on, Fmt.dateLabel(p.paidAt, s.arabic)) + " • " + stringResource(R.string.bill_for_due, dateLabel(LocalDate.ofEpochDay(p.dueDate), s.arabic)) +
                    if (p.txnUuid == null) " • " + stringResource(R.string.bill_no_txn) else "",
                fontSize = 11.sp, color = c.muted,
            )
        }
        Text(Fmt.money(p.amount, s), color = c.expense, style = MaterialTheme.typography.bodyMedium)
        IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, stringResource(R.string.delete), tint = c.muted) }
    }
    HorizontalDivider(color = c.divider)
}
