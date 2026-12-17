package com.midroid.masarifi.ui.screens

import com.midroid.masarifi.ui.theme.Spacing

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midroid.masarifi.R
import com.midroid.masarifi.data.Account
import com.midroid.masarifi.data.Category
import com.midroid.masarifi.data.TemplateApply
import com.midroid.masarifi.data.TxnTemplate
import com.midroid.masarifi.data.TxnTemplates
import com.midroid.masarifi.data.TxnType
import com.midroid.masarifi.ui.AppViewModel
import com.midroid.masarifi.ui.Fmt
import com.midroid.masarifi.ui.components.AppIcons
import com.midroid.masarifi.ui.components.ConfirmDialog
import com.midroid.masarifi.ui.components.EmptyState
import com.midroid.masarifi.ui.theme.AppTheme
import com.midroid.masarifi.util.Money

/**
 * «قوالب العمليات»: saved expense/income shapes applied with one tap (a transaction dated now).
 * Opened from the More tab. Applying re-checks the account/category still exist; if one is gone,
 * nothing is created and the user is told why.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesScreen(vm: AppViewModel, onBack: () -> Unit) {
    val templates by vm.templates.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val s by vm.settings.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<TxnTemplate?>(null) }
    val appliedFmt = stringResource(R.string.template_applied)
    val accountMissing = stringResource(R.string.template_account_missing)
    val categoryMissing = stringResource(R.string.template_category_missing)

    fun apply(t: TxnTemplate) {
        when (val r = TxnTemplates.apply(t, System.currentTimeMillis(), accounts, categories)) {
            is TemplateApply.Ok -> {
                vm.saveTxn(r.txn, null)
                vm.message(String.format(java.util.Locale.US, appliedFmt, t.name))
            }
            TemplateApply.AccountMissing -> vm.message(accountMissing)
            TemplateApply.CategoryMissing -> vm.message(categoryMissing)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.templates)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { creating = true }) {
                Icon(Icons.Filled.Add, stringResource(R.string.template_new))
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (templates.isEmpty()) EmptyState(stringResource(R.string.templates_empty))
            else LazyColumn(Modifier.fillMaxSize()) {
                items(templates, key = { it.id }) { t ->
                    val account = accounts.firstOrNull { it.id == t.accountId }
                    val category = categories.firstOrNull { it.id == t.categoryId }
                    Row(
                        Modifier.fillMaxWidth().clickable { apply(t) }
                            .padding(start = Spacing.lg, end = Spacing.xs, top = Spacing.sm, bottom = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(AppIcons.Copy, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(Spacing.md))
                        Column(Modifier.weight(1f)) {
                            Text(t.name, style = MaterialTheme.typography.bodyLarge)
                            val detail = listOf(
                                stringResource(if (t.type == TxnType.INCOME) R.string.income else R.string.expense),
                                Fmt.money(t.amount, s),
                                account?.name ?: stringResource(R.string.template_account_gone),
                                when {
                                    t.categoryId == null -> null
                                    category != null -> "${category.emoji} ${category.name(s.arabic)}"
                                    else -> stringResource(R.string.template_category_gone)
                                },
                                t.note.ifBlank { null },
                            ).filterNotNull().joinToString(" · ")
                            Text(detail, style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.muted)
                        }
                        IconButton(onClick = { deleting = t }) {
                            Icon(
                                Icons.Filled.Delete, stringResource(R.string.template_delete_cd, t.name),
                                tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    HorizontalDivider(color = AppTheme.colors.divider)
                }
            }
        }
    }

    if (creating) {
        NewTemplateDialog(
            accounts = accounts.filter { !it.hidden },
            categories = categories,
            currencySymbol = s.currencyInfo.symbol(s.arabic),
            arabic = s.arabic,
            onDismiss = { creating = false },
            onSave = { vm.addTemplate(it) },
        )
    }
    deleting?.let { t ->
        ConfirmDialog(
            stringResource(R.string.template_delete_title),
            stringResource(R.string.template_delete_text, t.name),
            stringResource(R.string.delete),
            { vm.deleteTemplate(t) },
            { deleting = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewTemplateDialog(
    accounts: List<Account>,
    categories: List<Category>,
    currencySymbol: String,
    arabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (TxnTemplate) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableIntStateOf(TxnType.EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var accountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var categoryId by remember { mutableStateOf(categories.firstOrNull { it.type == TxnType.EXPENSE }?.id) }
    var note by remember { mutableStateOf("") }
    val amount = Money.parse(amountText)
    val valid = name.isNotBlank() && amount != null && amount > 0 && accountId != null && categoryId != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.template_new)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    name, { name = it },
                    label = { Text(stringResource(R.string.template_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(Spacing.md))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    FilterChip(
                        selected = type == TxnType.EXPENSE,
                        onClick = {
                            type = TxnType.EXPENSE
                            categoryId = categories.firstOrNull { it.type == TxnType.EXPENSE }?.id
                        },
                        label = { Text(stringResource(R.string.expense)) },
                    )
                    FilterChip(
                        selected = type == TxnType.INCOME,
                        onClick = {
                            type = TxnType.INCOME
                            categoryId = categories.firstOrNull { it.type == TxnType.INCOME }?.id
                        },
                        label = { Text(stringResource(R.string.income)) },
                    )
                }
                Spacer(Modifier.height(Spacing.md))
                OutlinedTextField(
                    amountText, { amountText = it },
                    label = { Text(stringResource(R.string.amount)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    suffix = { Text(currencySymbol) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(Spacing.md))
                Text(stringResource(R.string.account), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    accounts.forEach { a ->
                        FilterChip(
                            selected = accountId == a.id,
                            onClick = { accountId = a.id },
                            label = { Text(a.name) },
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.md))
                Text(stringResource(R.string.category), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    categories.filter { it.type == type }.forEach { c ->
                        FilterChip(
                            selected = categoryId == c.id,
                            onClick = { categoryId = c.id },
                            label = { Text("${c.emoji} ${c.name(arabic)}") },
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.md))
                OutlinedTextField(
                    note, { note = it },
                    label = { Text(stringResource(R.string.note)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        TxnTemplate(
                            name = name.trim(),
                            type = type,
                            amount = amount ?: 0,
                            accountId = accountId ?: 0,
                            categoryId = categoryId,
                            note = note.trim(),
                        ),
                    )
                    onDismiss()
                },
                enabled = valid,
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
