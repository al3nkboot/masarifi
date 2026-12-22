package com.midroid.masarifi.ui.screens

import com.midroid.masarifi.ui.theme.Spacing

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midroid.masarifi.BuildConfig
import com.midroid.masarifi.BuildConfigInfo
import com.midroid.masarifi.R
import com.midroid.masarifi.data.AppSettings
import com.midroid.masarifi.data.BankCsvPending
import com.midroid.masarifi.ui.AppViewModel
import com.midroid.masarifi.ui.Fmt
import com.midroid.masarifi.ui.Route
import com.midroid.masarifi.ui.components.AmountInputDialog
import com.midroid.masarifi.ui.components.AppIcons
import com.midroid.masarifi.ui.components.SectionTitle
import com.midroid.masarifi.ui.components.SettingRow
import com.midroid.masarifi.ui.components.SwitchRow
import com.midroid.masarifi.ui.components.floatingNavContentBottomPadding
import com.midroid.masarifi.ui.theme.AppTheme
import com.midroid.masarifi.util.Currencies
import com.midroid.masarifi.util.Money
import com.midroid.masarifi.util.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.time.LocalDate

@Composable
fun MoreScreen(vm: AppViewModel, navigate: (Route) -> Unit, modifier: Modifier, onLanguageChanged: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var dialog by remember { mutableStateOf<String?>(null) }
    var bankPending by remember { mutableStateOf<BankCsvPending?>(null) }
    var updateResult by remember { mutableStateOf<UpdateChecker.CheckResult?>(null) }
    var updateChecking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val exportedFmt = stringResource(R.string.exported_n)
    val importedFmt = stringResource(R.string.imported_n)
    val failed = stringResource(R.string.operation_failed)
    val bankImportedFmt = stringResource(R.string.bank_imported_n)
    val bankImportFailed = stringResource(R.string.bank_import_failed)
    val bottomInset = maxOf(Spacing.fabClearance, floatingNavContentBottomPadding())

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) vm.exportCsv(uri) { n -> if (n < 0) failed else String.format(java.util.Locale.US, exportedFmt, n) }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importCsv(uri) { n -> if (n < 0) failed else String.format(java.util.Locale.US, importedFmt, n) }
    }
    val bankImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.previewBankCsv(uri) { p ->
            if (p == null) vm.message(bankImportFailed) else bankPending = p
        }
    }

    val mmLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.mmPick(uri)
    }

    fun openUrl(url: String) {
        runCatching {
            ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
        }
    }

    fun refreshSafeToSpend() {
        com.midroid.masarifi.work.WorkScheduler.checkSoon(ctx)
        com.midroid.masarifi.widget.BillsWidget.refresh(ctx)
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(stringResource(R.string.tab_more), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(Spacing.lg))

        // Planning: what the money is committed to.
        SectionTitle(stringResource(R.string.section_planning))
        SettingRow(AppIcons.PieChart, stringResource(R.string.goals), stringResource(R.string.goals_sub), onClick = { navigate(Route.Goals) })
        SettingRow(AppIcons.Calendar, stringResource(R.string.trip_budgets), stringResource(R.string.trip_budgets_sub), onClick = { navigate(Route.Trips) })
        SettingRow(AppIcons.Wallet, stringResource(R.string.jamaiya), stringResource(R.string.jamaiya_sub), onClick = { navigate(Route.Jamaiya) })
        SettingRow(AppIcons.Money, stringResource(R.string.installments), stringResource(R.string.installments_sub), onClick = { navigate(Route.Installments) })
        SettingRow(AppIcons.Repeat, stringResource(R.string.subscriptions), stringResource(R.string.subscriptions_sub), onClick = { navigate(Route.Subscriptions) })
        SettingRow(AppIcons.Book, stringResource(R.string.shopping_lists), stringResource(R.string.shopping_lists_sub), onClick = { navigate(Route.ShoppingLists) })
        SettingRow(AppIcons.Wallet, stringResource(R.string.debts), stringResource(R.string.debts_sub), onClick = { navigate(Route.Debts) })
        SettingRow(AppIcons.Repeat, stringResource(R.string.repeating), stringResource(R.string.repeating_sub), onClick = { navigate(Route.Recurring) })
        SettingRow(AppIcons.Copy, stringResource(R.string.templates), stringResource(R.string.templates_sub), onClick = { navigate(Route.Templates) })

        // Cards and messages: the SMS side of the app.
        SectionTitle(stringResource(R.string.section_cards))
        SettingRow(AppIcons.Calendar, stringResource(R.string.card_cycle), stringResource(R.string.card_cycle_sub), onClick = { navigate(Route.CardCycles) })
        if (BuildConfig.SMS_ENABLED) SettingRow(AppIcons.Sms, stringResource(R.string.sms_import), stringResource(if (s.smsEnabled) R.string.enabled else R.string.disabled), onClick = { navigate(Route.SmsSettings) })
        val dupCount = vm.dupGroups.collectAsStateWithLifecycle().value.size
        SettingRow(AppIcons.Copy, stringResource(R.string.dup_review), stringResource(R.string.dup_review_sub) + if (dupCount > 0) " ($dupCount)" else "", onClick = { navigate(Route.Duplicates) })
        SettingRow(AppIcons.Calendar, stringResource(R.string.dup_window), stringResource(R.string.dup_window_value, s.dupWindowHours.toString()), onClick = { dialog = "dupwindow" })

        // The app itself.
        SectionTitle(stringResource(R.string.section_app))
        SettingRow(AppIcons.Category, stringResource(R.string.categories), stringResource(R.string.categories_sub), onClick = { navigate(Route.Categories) })
        SettingRow(AppIcons.Tag, stringResource(R.string.tags), stringResource(R.string.tags_sub), onClick = { navigate(Route.Tags) })
        SettingRow(AppIcons.Shield, stringResource(R.string.warranties), stringResource(R.string.warranties_sub), onClick = { navigate(Route.Warranties) })
        val cur = s.currencyInfo
        SettingRow(AppIcons.Money, stringResource(R.string.currency), "${cur.symbol(s.arabic)} — ${if (s.arabic) cur.nameAr else cur.nameEn}", onClick = { dialog = "currency" })
        SettingRow(AppIcons.Language, stringResource(R.string.language), if (s.arabic) "العربية" else "English", onClick = { dialog = "language" })
        SettingRow(AppIcons.Palette, stringResource(R.string.theme), themeLabel(s.theme), onClick = { dialog = "theme" })
        SwitchRow(AppIcons.Calendar, stringResource(R.string.week_starts_saturday), null, s.weekStartsSaturday) { v -> vm.updateSettings { it.copy(weekStartsSaturday = v) } }
        SwitchRow(AppIcons.Money, stringResource(R.string.carry_over), stringResource(R.string.carry_over_sub), s.carryOver) { v -> vm.updateSettings { it.copy(carryOver = v) } }
        SettingRow(
            AppIcons.Calendar, stringResource(R.string.financial_month_start),
            stringResource(R.string.financial_month_start_sub, s.financialMonthStartDay.toString()),
            onClick = { dialog = "financialmonth" },
        )
        val lockOn by vm.lockEnabled.collectAsStateWithLifecycle()
        SwitchRow(androidx.compose.material.icons.Icons.Filled.Lock, stringResource(R.string.lock_title), stringResource(R.string.lock_sub), lockOn) { v -> if (v) dialog = "lock" else vm.setLockPin(null) }
        if (dialog == "lock") SetPinDialog(onDismiss = { dialog = null }) { pin -> vm.setLockPin(pin); dialog = null }

        SectionTitle(stringResource(R.string.section_alerts))
        SwitchRow(Icons.Filled.Notifications, stringResource(R.string.budget_alerts), stringResource(R.string.budget_alerts_sub), s.budgetAlerts) { v -> vm.updateSettings { it.copy(budgetAlerts = v) } }
        SwitchRow(Icons.Filled.Notifications, stringResource(R.string.spike_alerts), stringResource(R.string.spike_alerts_sub), s.spikeAlerts) { v -> vm.updateSettings { it.copy(spikeAlerts = v) } }
        // Payday drives the safe-to-spend card; this row opens the same picker so it can be changed or cleared here.
        SettingRow(
            AppIcons.Calendar, stringResource(R.string.payday_day),
            if (s.paydayDay == 0) stringResource(R.string.payday_unset) else s.paydayDay.toString(),
            onClick = { dialog = "payday" },
        )
        SettingRow(
            AppIcons.Money, stringResource(R.string.planned_savings), Fmt.money(s.plannedSavings, s),
            onClick = { dialog = "savings" },
        )
        SwitchRow(
            Icons.Filled.Notifications, stringResource(R.string.safe_to_spend_notify), stringResource(R.string.safe_to_spend_notify_sub), s.safeToSpendNotify,
        ) { v -> vm.updateSettings { it.copy(safeToSpendNotify = v) }; refreshSafeToSpend() }

        SectionTitle(stringResource(R.string.section_backup))
        SettingRow(AppIcons.Upload, stringResource(R.string.set_backup_restore), stringResource(R.string.set_backup_restore_sub), onClick = { navigate(Route.Backup) })
        SettingRow(Icons.Filled.Refresh, stringResource(R.string.set_sync), stringResource(R.string.device_sync_sub), onClick = { navigate(Route.Sync) })
        SettingRow(AppIcons.Book, stringResource(R.string.set_import_export), stringResource(R.string.set_import_export_sub), onClick = { navigate(Route.ImportExport) })
        SettingRow(AppIcons.Upload, stringResource(R.string.bank_import_title), stringResource(R.string.bank_import_sub), onClick = { bankImportLauncher.launch(arrayOf("text/csv", "text/plain")) })
        RelinkRow(vm, onlyWhenNeeded = true)

        SectionTitle(stringResource(R.string.about))
        SettingRow(Icons.Filled.Info, stringResource(R.string.app_name), "${stringResource(R.string.version)} ${BuildConfigInfo.versionName(ctx)} • com.midroid.masarifi")
        if (!BuildConfig.PLAY_STORE) SettingRow(
            Icons.Filled.Refresh,
            stringResource(R.string.check_updates),
            stringResource(R.string.check_updates_sub),
            onClick = {
                updateChecking = true
                updateResult = null
                dialog = "update"
                scope.launch {
                    val current = BuildConfig.VERSION_NAME
                    val result = withContext(Dispatchers.IO) {
                        UpdateChecker.fetchAndCompare(current, BuildConfig.SMS_ENABLED)
                    }
                    updateResult = result
                    updateChecking = false
                }
            },
        )
        if (!BuildConfig.PLAY_STORE) SettingRow(
            AppIcons.Link,
            stringResource(R.string.app_page),
            stringResource(R.string.app_page_sub),
            onClick = { openUrl(UpdateChecker.RELEASES_PAGE) },
        )
        // Play build: no external payment link (Play payments policy); other editions keep it.
        if (!BuildConfig.PLAY_STORE) SettingRow(
            AppIcons.Money,
            stringResource(R.string.support_paypal),
            stringResource(R.string.support_paypal_sub),
            onClick = { openUrl("https://paypal.me/Midroid5G") },
        )
        SettingRow(
            AppIcons.Shield,
            stringResource(R.string.privacy_policy),
            stringResource(R.string.privacy_policy_sub),
            onClick = { openUrl("https://al3nkboot.github.io/masarifi/privacy-policy.html") },
        )
        SettingRow(
            Icons.Filled.Info,
            stringResource(R.string.developer_x),
            "x.com/midroid5G",
            onClick = { openUrl("https://x.com/midroid5G") },
        )
        HorizontalDivider(color = AppTheme.colors.divider)
        androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = bottomInset))
    }

    MmImportDialogs(vm)

    bankPending?.let { pending ->
        BankImportPreviewDialog(
            pending = pending,
            settings = s,
            onDismiss = { bankPending = null },
            onConfirm = {
                bankPending = null
                vm.importBankCsv(pending.statement) { r ->
                    if (r == null) bankImportFailed else String.format(java.util.Locale.US, bankImportedFmt, r.imported, r.skipped)
                }
            },
        )
    }

    when (dialog) {
        "currency" -> ChoiceDialog(
            stringResource(R.string.currency),
            Currencies.all.map { it.code to "${it.symbol(s.arabic)}  ${if (s.arabic) it.nameAr else it.nameEn} (${it.code})" },
            s.currency,
            onDismiss = { dialog = null },
        ) { code -> vm.updateSettings { it.copy(currency = code) } }
        "language" -> ChoiceDialog(stringResource(R.string.language), listOf("ar" to "العربية", "en" to "English"), s.language, onDismiss = { dialog = null }) { lang ->
            if (lang != s.language) { vm.updateSettings { it.copy(language = lang) }; onLanguageChanged() }
        }
        "dupwindow" -> ChoiceDialog(
            stringResource(R.string.dup_window),
            com.midroid.masarifi.data.dup.DuplicateDetector.WINDOW_CHOICES.map { it.toString() to stringResource(R.string.dup_window_value, it.toString()) },
            s.dupWindowHours.toString(), onDismiss = { dialog = null },
        ) { v -> vm.updateSettings { it.copy(dupWindowHours = v.toInt()) } }
        "theme" -> ChoiceDialog(
            stringResource(R.string.theme), listOf("dark" to themeLabel("dark"), "gold" to themeLabel("gold"), "light" to themeLabel("light"), "system" to themeLabel("system")), s.theme,
            onDismiss = { dialog = null },
        ) { t -> vm.updateSettings { it.copy(theme = t) } }
        "financialmonth" -> ChoiceDialog(
            stringResource(R.string.financial_month_start),
            listOf("1" to stringResource(R.string.financial_month_calendar)) + (2..31).map { it.toString() to it.toString() },
            s.financialMonthStartDay.toString(),
            onDismiss = { dialog = null },
        ) { v ->
            vm.updateSettings { it.copy(financialMonthStartDay = v.toInt()) }
            vm.month.value = com.midroid.masarifi.data.FinancialMonth.label(LocalDate.now(), v.toInt())
            com.midroid.masarifi.work.WorkScheduler.checkSoon(ctx)
        }
        "payday" -> ChoiceDialog(
            stringResource(R.string.payday_day),
            listOf("0" to stringResource(R.string.payday_unset)) + (1..31).map { it.toString() to it.toString() },
            s.paydayDay.toString(),
            onDismiss = { dialog = null },
        ) { v -> vm.updateSettings { it.copy(paydayDay = v.toInt()) }; refreshSafeToSpend() }
        "savings" -> AmountInputDialog(
            stringResource(R.string.planned_savings), s.plannedSavings, s,
            onDismiss = { dialog = null },
            onSave = { v -> vm.updateSettings { it.copy(plannedSavings = v) }; refreshSafeToSpend() },
        )
        "update" -> UpdateCheckDialog(
            checking = updateChecking,
            result = updateResult,
            onDismiss = { dialog = null; updateResult = null; updateChecking = false },
            onOpen = ::openUrl,
        )
    }
}

@Composable
private fun themeLabel(t: String) = stringResource(themeLabelRes(t))

internal fun themeLabelRes(t: String) = when (t) {
    "gold" -> R.string.theme_gold
    "light" -> R.string.theme_light
    "system" -> R.string.theme_system
    else -> R.string.theme_dark
}

@Composable
fun ChoiceDialog(title: String, options: List<Pair<String, String>>, selected: String, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { (k, label) ->
                    Row(Modifier.fillMaxWidth().clickable { onSelect(k); onDismiss() }.padding(vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = k == selected, onClick = { onSelect(k); onDismiss() })
                        Text(label)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** «معاينة قبل التأكيد»: shows what a bank CSV import would do before touching the database. */
@Composable
private fun BankImportPreviewDialog(
    pending: BankCsvPending,
    settings: AppSettings,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val preview = pending.preview
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.bank_preview_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.bank_preview_rows, preview.total, preview.importable, preview.skipped))
                if (preview.sample.isNotEmpty()) {
                    HorizontalDivider(color = AppTheme.colors.divider, modifier = Modifier.padding(vertical = Spacing.sm))
                    preview.sample.forEach { row ->
                        val amount = Fmt.money(Money.fromBigDecimal(BigDecimal.valueOf(row.amount)), settings)
                        Text(
                            "${row.date} • ${row.description.shortened()} • $amount",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = Spacing.xs),
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.bank_preview_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.bank_preview_cancel)) } },
    )
}

private fun String.shortened(max: Int = 32): String =
    if (length <= max) this else take(max).trimEnd() + "…"

@Composable
fun UpdateCheckDialog(
    checking: Boolean,
    result: UpdateChecker.CheckResult?,
    onDismiss: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val title = stringResource(R.string.check_updates)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            when {
                checking || result == null -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(Spacing.lg)) {
                        CircularProgressIndicator()
                        Text(stringResource(R.string.update_checking), modifier = Modifier.padding(top = Spacing.md))
                    }
                }
                result is UpdateChecker.CheckResult.UpToDate -> {
                    Text(stringResource(R.string.update_up_to_date, result.current.ifBlank { result.latest }))
                }
                result is UpdateChecker.CheckResult.UpdateAvailable -> {
                    Column {
                        Text(stringResource(R.string.update_available, result.release.version, result.current))
                        val notes = UpdateChecker.notesSnippet(result.release.body)
                        if (notes.isNotBlank()) {
                            Text(notes, style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.muted, modifier = Modifier.padding(top = Spacing.sm))
                        }
                    }
                }
                result is UpdateChecker.CheckResult.Error -> {
                    Text(
                        when (result.kind) {
                            UpdateChecker.CheckResult.Error.Kind.NETWORK -> stringResource(R.string.update_err_network)
                            UpdateChecker.CheckResult.Error.Kind.RATE_LIMIT -> stringResource(R.string.update_err_rate)
                            else -> stringResource(R.string.update_err_other, result.detail ?: result.kind.name)
                        },
                    )
                }
            }
        },
        confirmButton = {
            when (val r = result) {
                is UpdateChecker.CheckResult.UpdateAvailable -> {
                    val url = r.assetUrl ?: r.release.htmlUrl
                    TextButton(onClick = { onOpen(url); onDismiss() }) {
                        Text(stringResource(if (r.assetUrl != null) R.string.update_download else R.string.update_open_page))
                    }
                }
                else -> TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) }
            }
        },
        dismissButton = {
            if (result is UpdateChecker.CheckResult.UpdateAvailable) {
                TextButton(onClick = { onOpen(result.release.htmlUrl); onDismiss() }) {
                    Text(stringResource(R.string.update_open_page))
                }
            } else if (!checking) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}


/** «إصلاح الفئات المفقودة»: re-links uncategorized transactions from a backup file of the other phone (1.7.1). */
@Composable
fun RelinkRow(vm: AppViewModel, onlyWhenNeeded: Boolean = false) {
    val count by vm.uncategorizedCount.collectAsStateWithLifecycle()
    val plan by vm.relinkUi.collectAsStateWithLifecycle()
    val error by vm.relinkError.collectAsStateWithLifecycle()
    var intro by remember { mutableStateOf(false) }
    val doneFmt = stringResource(R.string.relink_done)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) { intro = false; vm.relinkPlan(uri) } }
    if (!onlyWhenNeeded || count > 0) SettingRow(AppIcons.Category, stringResource(R.string.relink_title),
        if (count > 0) stringResource(R.string.relink_sub_count, count) else stringResource(R.string.relink_sub), onClick = { intro = true })
    if (intro) AlertDialog(
        onDismissRequest = { intro = false },
        title = { Text(stringResource(R.string.relink_title)) },
        text = { Text(stringResource(R.string.relink_intro)) },
        confirmButton = { TextButton(onClick = { launcher.launch(arrayOf("application/json", "application/octet-stream", "*/*")) }) { Text(stringResource(R.string.relink_pick)) } },
        dismissButton = { TextButton(onClick = { intro = false; vm.relinkPlan(null) }) { Text(stringResource(R.string.relink_rules_only)) } },
    )
    if (error) AlertDialog(onDismissRequest = { vm.relinkDismiss() }, text = { Text(stringResource(R.string.restore_error_invalid)) },
        confirmButton = { TextButton(onClick = { vm.relinkDismiss() }) { Text(stringResource(R.string.ok)) } })
    plan?.let { p ->
        AlertDialog(
            onDismissRequest = { vm.relinkDismiss() },
            title = { Text(stringResource(R.string.relink_title)) },
            text = {
                Text(stringResource(R.string.relink_preview, p.uncategorized, p.fromBackup.size, p.fromRules.size, p.newCategories.size, p.remaining) +
                    if (p.total == 0) "\n\n" + stringResource(R.string.relink_nothing) else "")
            },
            confirmButton = { if (p.total > 0) TextButton(onClick = { vm.relinkApply { n -> String.format(java.util.Locale.US, doneFmt, n) } }) { Text(stringResource(R.string.relink_apply)) } },
            dismissButton = { TextButton(onClick = { vm.relinkDismiss() }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}


/** «استيراد وتصدير»: Money Manager import, CSV export (Excel / Sheets) and CSV import. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ImportExportScreen(vm: AppViewModel, onBack: () -> Unit, snackbar: androidx.compose.material3.SnackbarHostState) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val exportedFmt = stringResource(R.string.exported_n)
    val importedFmt = stringResource(R.string.imported_n)
    val failed = stringResource(R.string.operation_failed)
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) vm.exportCsv(uri) { n -> if (n < 0) failed else String.format(java.util.Locale.US, exportedFmt, n) }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importCsv(uri) { n -> if (n < 0) failed else String.format(java.util.Locale.US, importedFmt, n) }
    }
    val mmLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.mmPick(uri) }
    androidx.compose.material3.Scaffold(
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbar) },
        topBar = {
            androidx.compose.material3.TopAppBar(
                title = { Text(stringResource(R.string.set_import_export)) },
                navigationIcon = { androidx.compose.material3.IconButton(onClick = onBack) { androidx.compose.material3.Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
            SettingRow(AppIcons.Book, stringResource(R.string.mm_import), stringResource(R.string.mm_import_sub), onClick = {
                mmLauncher.launch(arrayOf(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/vnd.ms-excel",
                    "text/csv", "text/comma-separated-values", "text/tab-separated-values", "application/csv", "text/plain",
                    "application/octet-stream", "application/zip",
                ))
            })
            SettingRow(AppIcons.Download, stringResource(R.string.export_csv), stringResource(R.string.export_csv_sub), onClick = { exportLauncher.launch("masarifi-${LocalDate.now()}.csv") })
            SettingRow(AppIcons.Upload, stringResource(R.string.import_csv), stringResource(R.string.import_csv_sub), onClick = { importLauncher.launch(arrayOf("text/*", "text/csv", "text/comma-separated-values", "application/csv", "application/vnd.ms-excel")) })
        }
    }
    MmImportDialogs(vm)
}
