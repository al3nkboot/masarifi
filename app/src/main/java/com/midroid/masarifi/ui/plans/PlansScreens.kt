package com.midroid.masarifi.ui.plans

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midroid.masarifi.R
import com.midroid.masarifi.data.Account
import com.midroid.masarifi.data.AccountGroup
import com.midroid.masarifi.data.AppSettings
import com.midroid.masarifi.data.CardCycle
import com.midroid.masarifi.data.InstallmentPlan
import com.midroid.masarifi.data.Installments
import com.midroid.masarifi.data.Jamaiya
import com.midroid.masarifi.data.JamaiyaLogic
import com.midroid.masarifi.ui.AppViewModel
import com.midroid.masarifi.ui.Fmt
import com.midroid.masarifi.ui.components.ConfirmDialog
import com.midroid.masarifi.ui.components.EmptyState
import com.midroid.masarifi.ui.theme.AppTheme
import com.midroid.masarifi.util.Money
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardCyclesScreen(vm: AppViewModel, onBack: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val txns by vm.txns.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    val cards = accounts.filter {
        (it.groupType == AccountGroup.CARD || it.groupType == AccountGroup.LOAN) && CardCycle.enabled(it.statementDay, it.dueDay)
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.card_cycle)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        if (cards.isEmpty()) {
            EmptyState(stringResource(R.string.card_cycle_empty), Modifier.padding(padding).testTag("card_cycles"))
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize().testTag("card_cycles"),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(cards, key = { it.id }) { account ->
                    CardCycleRow(account, txns, s, today)
                }
            }
        }
    }
}

@Composable
private fun CardCycleRow(account: Account, txns: List<com.midroid.masarifi.data.Txn>, s: AppSettings, today: LocalDate) {
    val cycle = CardCycle.cycle(today, account.statementDay, account.dueDay) ?: return
    val total = CardCycle.total(txns, account.id, cycle)
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(account.name, style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.card_cycle_range, Fmt.dateLabel(Fmt.startOf(cycle.start), s.arabic), Fmt.dateLabel(Fmt.startOf(cycle.end), s.arabic)),
                style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.muted,
            )
            Text(stringResource(R.string.card_cycle_total) + ": " + Fmt.money(total, s), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.card_cycle_due) + ": " + Fmt.dateLabel(Fmt.startOf(cycle.due), s.arabic),
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallmentsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val plans by vm.installmentPlans.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<InstallmentPlan?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.installments)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = { FloatingActionButton(onClick = { creating = true }) { Icon(Icons.Filled.Add, stringResource(R.string.installment_add)) } },
    ) { padding ->
        if (plans.isEmpty()) {
            EmptyState(stringResource(R.string.installment_empty), Modifier.padding(padding).testTag("installments"))
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize().testTag("installments"),
                contentPadding = PaddingValues(bottom = 96.dp),
            ) {
                items(plans, key = { it.id }) { plan ->
                    InstallmentCard(plan, s, onPay = { vm.payInstallment(plan) }, onDelete = { deleting = plan })
                }
            }
        }
    }
    if (creating) InstallmentDialog(s, onDismiss = { creating = false }) { name, total, monthly, months ->
        vm.saveInstallment(InstallmentPlan(name = name, total = total, monthlyAmount = monthly, months = months, startDate = LocalDate.now().toEpochDay()))
        creating = false
    }
    deleting?.let { plan ->
        ConfirmDialog(
            stringResource(R.string.installment_delete_title),
            stringResource(R.string.installment_delete_text, plan.name),
            stringResource(R.string.delete),
            onConfirm = { vm.deleteInstallment(plan) },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun InstallmentCard(plan: InstallmentPlan, s: AppSettings, onPay: () -> Unit, onDelete: () -> Unit) {
    val remainingMonths = Installments.remainingMonths(plan.months, plan.paidCount)
    val remainingAmount = Installments.remainingAmount(plan.total, plan.monthlyAmount, plan.paidCount)
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(plan.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = onDelete, modifier = Modifier.height(32.dp)) {
                    Icon(Icons.Filled.Delete, stringResource(R.string.delete), modifier = Modifier.height(18.dp))
                }
            }
            Text(stringResource(R.string.installment_monthly) + ": " + Fmt.money(plan.monthlyAmount, s), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.installment_total) + ": " + Fmt.money(plan.total, s), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.installment_remaining_months) + ": " + remainingMonths +
                    "  ·  " + stringResource(R.string.installment_remaining_amount) + ": " + Fmt.money(remainingAmount, s),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(stringResource(R.string.installment_paid_of, plan.paidCount, plan.months), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.muted)
            if (remainingMonths > 0) {
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onPay) { Text(stringResource(R.string.installment_record_payment)) }
            }
        }
    }
}

@Composable
private fun InstallmentDialog(s: AppSettings, onDismiss: () -> Unit, onSave: (String, Long, Long, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var totalText by remember { mutableStateOf("") }
    var monthlyText by remember { mutableStateOf("") }
    var monthsText by remember { mutableStateOf("") }
    val total = Money.parse(totalText)
    val monthly = Money.parse(monthlyText)
    val months = monthsText.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.installment_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.installment_name)) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(totalText, { totalText = it }, label = { Text(stringResource(R.string.installment_total)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth(),
                    suffix = { Text(s.currencyInfo.symbol(s.arabic)) })
                OutlinedTextField(monthlyText, { monthlyText = it }, label = { Text(stringResource(R.string.installment_monthly)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth(),
                    suffix = { Text(s.currencyInfo.symbol(s.arabic)) })
                OutlinedTextField(monthsText, { monthsText = it }, label = { Text(stringResource(R.string.installment_months)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && total != null && total > 0 && monthly != null && monthly > 0 && months != null && months > 0,
                onClick = { onSave(name.trim(), total ?: 0L, monthly ?: 0L, months ?: 0) },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JamaiyaScreen(vm: AppViewModel, onBack: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val circles by vm.jamaiya.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Jamaiya?>(null) }
    var paying by remember { mutableStateOf<Pair<Jamaiya, Int>?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.jamaiya)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = { FloatingActionButton(onClick = { creating = true }) { Icon(Icons.Filled.Add, stringResource(R.string.jamaiya_add)) } },
    ) { padding ->
        if (circles.isEmpty()) {
            EmptyState(stringResource(R.string.jamaiya_empty), Modifier.padding(padding).testTag("jamaiya"))
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize().testTag("jamaiya"),
                contentPadding = PaddingValues(bottom = 96.dp),
            ) {
                items(circles, key = { it.id }) { circle ->
                    JamaiyaCard(circle, s, onPay = { index -> paying = circle to index }, onDelete = { deleting = circle })
                }
            }
        }
    }
    if (creating) JamaiyaDialog(onDismiss = { creating = false }) { name, monthly, members, turn ->
        val now = YearMonth.now()
        vm.saveJamaiya(Jamaiya(name = name, monthlyAmount = monthly, memberCount = members, userTurn = turn, startYearMonth = now.year * 100 + now.monthValue))
        creating = false
    }
    deleting?.let { circle ->
        ConfirmDialog(
            stringResource(R.string.jamaiya_delete_title),
            stringResource(R.string.jamaiya_delete_text, circle.name),
            stringResource(R.string.delete),
            onConfirm = { vm.deleteJamaiya(circle) },
            onDismiss = { deleting = null },
        )
    }
    paying?.let { (circle, index) ->
        JamaiyaPayDialog(
            month = JamaiyaLogic.month(circle.startYearMonth).plusMonths(index.toLong()), s = s,
            onDismiss = { paying = null },
            onConfirm = { withExpense -> vm.payJamaiya(circle, index, withExpense); paying = null },
        )
    }
}

@Composable
private fun JamaiyaCard(circle: Jamaiya, s: AppSettings, onPay: (Int) -> Unit, onDelete: () -> Unit) {
    val status = JamaiyaLogic.status(YearMonth.now(), circle.startYearMonth, circle.userTurn, circle.paidMonths)
    val payout = JamaiyaLogic.payoutMonth(circle.startYearMonth, circle.userTurn)
    val next = JamaiyaLogic.nextUnpaid(circle.paidMonths, circle.memberCount)
    val nextMonth = JamaiyaLogic.nextUnpaidMonth(circle.startYearMonth, circle.paidMonths, circle.memberCount)
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(circle.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = onDelete, modifier = Modifier.height(32.dp)) {
                    Icon(Icons.Filled.Delete, stringResource(R.string.delete), modifier = Modifier.height(18.dp))
                }
            }
            Text(stringResource(R.string.jamaiya_monthly) + ": " + Fmt.money(circle.monthlyAmount, s), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.jamaiya_total_due) + ": " + Fmt.money(JamaiyaLogic.totalDue(circle.monthlyAmount, circle.memberCount), s), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.jamaiya_payout) + ": " + Fmt.monthTitle(payout, s.arabic) + "  ·  " +
                    stringResource(R.string.jamaiya_turn, circle.userTurn, circle.memberCount),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(R.string.jamaiya_status) + ": " + stringResource(
                    when (status) {
                        JamaiyaLogic.Status.RECEIVED -> R.string.jamaiya_received
                        JamaiyaLogic.Status.THIS_MONTH -> R.string.jamaiya_now
                        else -> R.string.jamaiya_upcoming
                    },
                ),
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
            )
            val paidCount = JamaiyaLogic.paid(circle.paidMonths).count { it < circle.memberCount }
            Text(stringResource(R.string.jamaiya_paid_of, paidCount, circle.memberCount), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.muted)
            if (next != null && nextMonth != null) {
                Text(
                    stringResource(R.string.jamaiya_next) + ": " + Fmt.monthTitle(nextMonth, s.arabic),
                    style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.muted,
                )
                TextButton(onClick = { onPay(next) }) { Text(stringResource(R.string.jamaiya_mark_paid)) }
            }
        }
    }
}

@Composable
private fun JamaiyaDialog(onDismiss: () -> Unit, onSave: (String, Long, Int, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var monthlyText by remember { mutableStateOf("") }
    var membersText by remember { mutableStateOf("") }
    var turnText by remember { mutableStateOf("1") }
    val monthly = Money.parse(monthlyText)
    val members = membersText.toIntOrNull()
    val turn = turnText.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.jamaiya_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.jamaiya_name)) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(monthlyText, { monthlyText = it }, label = { Text(stringResource(R.string.jamaiya_monthly)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(membersText, { membersText = it }, label = { Text(stringResource(R.string.jamaiya_members)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(turnText, { turnText = it }, label = { Text(stringResource(R.string.jamaiya_turn_field)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth(),
                    supportingText = { Text(stringResource(R.string.jamaiya_turn_hint)) })
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && monthly != null && monthly > 0 && members != null && members > 0 &&
                    turn != null && turn in 1..members,
                onClick = { onSave(name.trim(), monthly ?: 0L, members ?: 0, turn ?: 1) },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun JamaiyaPayDialog(month: YearMonth, s: AppSettings, onDismiss: () -> Unit, onConfirm: (Boolean) -> Unit) {
    var withExpense by remember { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.jamaiya_mark_paid)) },
        text = {
            Column {
                Text(stringResource(R.string.jamaiya_pay_text, Fmt.monthTitle(month, s.arabic)))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(withExpense, { withExpense = it })
                    Text(stringResource(R.string.jamaiya_record_expense))
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(withExpense) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
