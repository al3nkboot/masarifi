package com.midroid.masarifi.ui.screens

import com.midroid.masarifi.ui.icon

import androidx.compose.material3.SegmentedButton

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.midroid.masarifi.R
import com.midroid.masarifi.analysis.AmountCalculator
import com.midroid.masarifi.analysis.CurrencyConvert
import com.midroid.masarifi.analysis.ReceiptOcr
import com.midroid.masarifi.analysis.ReceiptOcrScanner
import com.midroid.masarifi.data.Account
import com.midroid.masarifi.data.Category
import com.midroid.masarifi.data.Repeat
import com.midroid.masarifi.data.Tag
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.TxnType
import com.midroid.masarifi.ui.AppViewModel
import com.midroid.masarifi.ui.Fmt
import com.midroid.masarifi.ui.Route
import com.midroid.masarifi.ui.components.Chip
import com.midroid.masarifi.ui.components.ConfirmDialog
import com.midroid.masarifi.ui.theme.AppTheme
import com.midroid.masarifi.util.Currencies
import com.midroid.masarifi.util.Money
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AddEditScreen(vm: AppViewModel, route: Route.Edit, onBack: () -> Unit, onEditCategories: () -> Unit, onOpenTxn: (Long) -> Unit = {}) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val trips by vm.trips.collectAsStateWithLifecycle()
    val txns by vm.txns.collectAsStateWithLifecycle()
    val tags by vm.tags.collectAsStateWithLifecycle()
    val c = AppTheme.colors

    val existing: Txn? = remember(route.txnId, txns) { route.txnId?.let { id -> txns.firstOrNull { it.id == id } } }
    var loaded by rememberSaveable { mutableStateOf(route.txnId == null) }
    fun foreignCodeFor(a: Account?): String {
        val code = a?.currency.orEmpty().trim()
        return if (code.isNotEmpty() && !code.equals(s.currency, ignoreCase = true)) code else ""
    }

    var type by rememberSaveable { mutableIntStateOf(route.type) }
    var dateTime by rememberSaveable { mutableLongStateOf(route.date ?: System.currentTimeMillis()) }
    var accountId by rememberSaveable { mutableStateOf<Long?>(null) }
    var toAccountId by rememberSaveable { mutableStateOf<Long?>(null) }
    var categoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var tripId by rememberSaveable { mutableStateOf<Long?>(null) }
    var amountText by rememberSaveable { mutableStateOf("") }
    /** Foreign-currency mode: the account currency when it differs from the base currency; "" = base behaviour. */
    var fxCurrency by rememberSaveable { mutableStateOf("") }
    var fxRateText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var repeat by rememberSaveable { mutableIntStateOf(Repeat.NONE) }
    /** For existing rows: the current repetition is read from the linked repeat rule before it can be changed. */
    var repeatLoaded by rememberSaveable { mutableStateOf(route.txnId == null) }
    LaunchedEffect(existing?.id) {
        if (!repeatLoaded && existing != null) { repeat = vm.repeatOf(existing); repeatLoaded = true }
    }
    /** Chosen tags; for existing rows they are loaded from txn_tags before saving can replace them. */
    var selectedTagIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    var tagsLoaded by rememberSaveable { mutableStateOf(route.txnId == null) }
    LaunchedEffect(existing?.id) {
        val id = existing?.id
        if (!tagsLoaded && id != null) { selectedTagIds = vm.tagIdsOf(id); tagsLoaded = true }
    }
    var newTagText by rememberSaveable { mutableStateOf("") }
    val tagScope = androidx.compose.runtime.rememberCoroutineScope()
    fun addTag() {
        val name = newTagText.trim()
        if (name.isEmpty()) return
        tagScope.launch {
            vm.ensureTag(name)?.let { t ->
                if (t.id !in selectedTagIds) selectedTagIds = selectedTagIds + t.id
                newTagText = ""
            }
        }
    }

    LaunchedEffect(existing) {
        if (!loaded && existing != null) {
            type = existing.type; dateTime = existing.dateTime; accountId = existing.accountId; toAccountId = existing.toAccountId
            categoryId = existing.categoryId; note = existing.note
            if (existing.origCurrency.isNotEmpty()) {
                fxCurrency = existing.origCurrency
                amountText = CurrencyConvert.formatAmount(existing.origAmount, existing.origCurrency)
                fxRateText = CurrencyConvert.formatRate(existing.fxRate)
            } else {
                amountText = Money.toInput(existing.amount, s.currencyInfo)
                fxCurrency = foreignCodeFor(accounts.firstOrNull { it.id == existing.accountId })
                fxRateText = ""
            }
            description = existing.description; tripId = existing.tripId; loaded = true
        }
    }
    LaunchedEffect(accounts) {
        if (accountId == null && route.txnId == null) {
            val a = accounts.firstOrNull { !it.hidden } ?: accounts.firstOrNull()
            accountId = a?.id
            fxCurrency = foreignCodeFor(a)
        }
    }

    var picker by remember { mutableStateOf<String?>(null) } // "date","time","account","to","category"
    // 2.9.0: a new row gets its uuid up front so a receipt photo can be attached before saving
    var draftUuid by rememberSaveable { mutableStateOf(com.midroid.masarifi.data.newUuid()) }
    val txnUuid = existing?.uuid ?: draftUuid
    var splitOn by rememberSaveable { mutableStateOf(false) }
    val parts = remember { androidx.compose.runtime.mutableStateListOf<Pair<Long?, String>>() }
    var partPick by remember { mutableStateOf<Int?>(null) }
    val canSplit = existing == null && type != TxnType.TRANSFER && fxCurrency.isEmpty()
    val errSplit = stringResource(R.string.split_invalid)
    fun pickCategory(id: Long) { val i = partPick; if (i != null) { parts[i] = id to parts[i].second; partPick = null } else categoryId = id; picker = null }
    var confirmDelete by remember { mutableStateOf(false) }
    var showCalc by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    /** Possible duplicate found when saving a new transaction: (draft, existing matches, "continue" mode). */
    var dupWarning by remember { mutableStateOf<Triple<Txn, List<Txn>, Boolean>?>(null) }
    val labels = rememberLabels(vm)
    val splitDone = stringResource(R.string.dup_split_done)

    val typeColor = when (type) { TxnType.INCOME -> c.income; TxnType.EXPENSE -> c.expense; else -> c.transfer }
    val accountName = accounts.firstOrNull { it.id == accountId }?.name ?: ""
    val toAccountName = accounts.firstOrNull { it.id == toAccountId }?.name ?: ""
    val cat = categories.firstOrNull { it.id == categoryId }
    val errAmount = stringResource(R.string.err_amount)
    val errAccount = stringResource(R.string.err_account)
    val errSame = stringResource(R.string.err_same_account)
    val errRate = stringResource(R.string.fx_rate_invalid)
    val activeCurrencyInfo = if (fxCurrency.isNotEmpty()) Currencies.of(fxCurrency) else s.currencyInfo

    fun buildTxn(): Txn? {
        val acc = accountId ?: run { error = errAccount; return null }
        if (type == TxnType.TRANSFER) {
            if (toAccountId == null) { error = errAccount; return null }
            if (toAccountId == acc) { error = errSame; return null }
        }
        val selected = accounts.firstOrNull { it.id == acc }
        val foreign = fxCurrency.ifEmpty { foreignCodeFor(selected) }
        val amount: Long
        val origAmount: Long
        val rate: Double
        if (foreign.isNotEmpty()) {
            val orig = Money.parse(amountText)
            if (orig == null || orig <= 0) { error = errAmount; return null }
            val r = CurrencyConvert.parseRate(fxRateText) ?: run { error = errRate; return null }
            val converted = CurrencyConvert.toBase(orig, r)
            if (converted <= 0) { error = errAmount; return null }
            amount = converted; origAmount = orig; rate = r
        } else {
            val base = Money.parse(amountText)
            if (base == null || base <= 0) { error = errAmount; return null }
            amount = base; origAmount = 0; rate = 0.0
        }
        val base = existing ?: Txn(type = type, amount = amount, accountId = acc, dateTime = dateTime, uuid = draftUuid)
        return base.copy(
            type = type, amount = amount, accountId = acc,
            toAccountId = if (type == TxnType.TRANSFER) toAccountId else null,
            categoryId = if (type == TxnType.TRANSFER) null else categoryId?.takeIf { id -> categories.any { it.id == id && it.type == type } },
            note = note.trim(), description = description.trim(), dateTime = dateTime,
            tripId = tripId?.takeIf { id -> trips.any { it.id == id } },
            origCurrency = if (foreign.isNotEmpty()) foreign else "",
            origAmount = origAmount,
            fxRate = rate,
        )
    }

    fun resetForNext() { amountText = ""; fxRateText = ""; note = ""; description = ""; error = null; repeat = Repeat.NONE; dupWarning = null; draftUuid = com.midroid.masarifi.data.newUuid(); splitOn = false; parts.clear(); selectedTagIds = emptyList(); newTagText = "" }
    fun doSave(t: Txn, continueMode: Boolean) {
        vm.saveTxn(t, if (repeatLoaded) repeat else null, if (tagsLoaded) selectedTagIds else null)
        if (continueMode) resetForNext() else onBack()
    }
    fun attemptSave(continueMode: Boolean) {
        val t = buildTxn() ?: return
        if (splitOn && canSplit) {
            val ps = parts.map { (cat, txt) -> cat?.takeIf { id -> categories.any { it.id == id && it.type == type } } to Money.parse(txt) }
            if (!com.midroid.masarifi.analysis.SplitLogic.isValid(t.amount, ps)) { error = errSplit; return }
            vm.saveSplit(t, ps.map { it.first!! to it.second!! }, if (tagsLoaded) selectedTagIds else null)
            if (continueMode) resetForNext() else onBack()
            return
        }
        if (existing == null) {
            val conflicts = vm.conflictsFor(t)
            if (conflicts.isNotEmpty()) { dupWarning = Triple(t, conflicts, continueMode); return }
        }
        doSave(t, continueMode)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(when (type) { TxnType.INCOME -> R.string.income; TxnType.EXPENSE -> R.string.expense; else -> R.string.transfer }),
                    )
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
                actions = {
                    if (existing != null) {
                        val dupMsg = stringResource(R.string.txn_duplicated)
                        IconButton(onClick = { vm.duplicateTxn(existing) { newId -> vm.message(dupMsg); onOpenTxn(newId) } }, modifier = Modifier.testTag("txn_duplicate")) {
                            Icon(com.midroid.masarifi.ui.components.AppIcons.Copy, stringResource(R.string.txn_duplicate))
                        }
                    }
                    if (existing != null) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, stringResource(R.string.delete)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        // Save stays reachable however long the form grows (the tag picker pushed it off-screen).
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().imePadding().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { attemptSave(continueMode = false) },
                    modifier = Modifier.weight(2f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(8.dp),
                ) { Text(stringResource(R.string.save), color = Color.White) }
                if (existing == null) {
                    OutlinedButton(
                        onClick = { attemptSave(continueMode = true) },
                        modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(8.dp),
                    ) { Text(stringResource(R.string.continue_add)) }
                }
            }
        },
    ) { padding ->
        // No imePadding here: the bottom bar already carries it, and Scaffold's padding
        // includes that bar's full height. Padding the content for the IME a second time
        // collapsed the form to a blank strip above the keyboard (note field invisible
        // while typing). The scrollable column now fills the space above Save, and
        // focus bring-into-view scrolls the edited field into it.
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
            androidx.compose.material3.SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                val opts = listOf(TxnType.EXPENSE to R.string.expense, TxnType.INCOME to R.string.income, TxnType.TRANSFER to R.string.transfer)
                opts.forEachIndexed { i, (t, label) ->
                    val col = when (t) { TxnType.INCOME -> c.income; TxnType.EXPENSE -> c.expense; else -> MaterialTheme.colorScheme.secondary }
                    SegmentedButton(
                        selected = type == t,
                        onClick = { type = t; if (categories.none { it.id == categoryId && it.type == t }) categoryId = null },
                        shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(i, opts.size),
                        colors = androidx.compose.material3.SegmentedButtonDefaults.colors(activeContainerColor = col.copy(alpha = 0.18f), activeContentColor = col),
                    ) { Text(stringResource(label), maxLines = 1) }
                }
            }
            // Large amount entry (in the account currency when it is foreign)
            TextField(
                value = amountText, onValueChange = { amountText = it }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = MaterialTheme.typography.displaySmall.copy(color = typeColor, fontFeatureSettings = "tnum", textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                placeholder = { Text("0.000", style = MaterialTheme.typography.displaySmall, color = c.muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                supportingText = { Text(stringResource(R.string.amount) + " · " + activeCurrencyInfo.symbol(s.arabic), modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center) },
                trailingIcon = {
                    IconButton(onClick = { showCalc = true }, modifier = Modifier.testTag("amount_calculator")) {
                        Icon(com.midroid.masarifi.ui.components.AppIcons.Calculator, stringResource(R.string.calc_title), tint = typeColor)
                    }
                },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = typeColor, unfocusedIndicatorColor = c.divider,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp),
            )
            if (fxCurrency.isNotEmpty()) {
                val orig = Money.parse(amountText)
                val rate = CurrencyConvert.parseRate(fxRateText)
                if (orig != null && rate != null) {
                    Text(
                        CurrencyConvert.formatLine(orig, rate, fxCurrency, s.currency, s.arabic),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).testTag("fx_converted"),
                    )
                }
                OutlinedTextField(
                    value = fxRateText, onValueChange = { fxRateText = it },
                    label = { Text(stringResource(R.string.fx_rate)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp).testTag("fx_rate_input"),
                )
            }

            FieldRow(stringResource(R.string.date)) {
                Text(Fmt.dateTimeLabel(dateTime, s.arabic), Modifier.clickable { picker = "date" }.padding(vertical = 4.dp))
            }
            if (type == TxnType.TRANSFER) {
                FieldRow(stringResource(R.string.from)) { ValueText(accountName) { picker = "account" } }
                FieldRow(stringResource(R.string.to)) { ValueText(toAccountName) { picker = "to" } }
            } else {
                FieldRow(stringResource(R.string.account)) { ValueText(accountName) { picker = "account" } }
                if (canSplit) com.midroid.masarifi.ui.components.SwitchRow(null, stringResource(R.string.split), null, splitOn) { v ->
                    splitOn = v
                    if (v && parts.isEmpty()) { parts += categoryId to amountText; parts += (null as Long?) to "" }
                }
                if (splitOn && canSplit) {
                    SplitEditor(parts, categories, s, total = Money.parse(amountText) ?: 0L, onPick = { i -> partPick = i; picker = "category" })
                } else {
                    FieldRow(stringResource(R.string.category)) { ValueText(cat?.let { it.icon + " " + it.name(s.arabic) } ?: "") { picker = "category" } }
                }
                if (existing?.splitGroup != null) Text(stringResource(R.string.split_part_of), color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            }
            FieldRow(stringResource(R.string.trip)) {
                var open by remember { mutableStateOf(false) }
                val tripName = trips.firstOrNull { it.id == tripId }?.name ?: stringResource(R.string.trip_none)
                Box {
                    ValueText(tripName) { open = true }
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.trip_none)) },
                            onClick = { tripId = null; open = false },
                        )
                        trips.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t.name) },
                                onClick = { tripId = t.id; open = false },
                            )
                        }
                    }
                }
            }
            FieldRow(stringResource(R.string.note)) { PlainField(note, { note = it }, KeyboardType.Text) }
            FieldRow(stringResource(R.string.description)) { PlainField(description, { description = it }, KeyboardType.Text, singleLine = false) }
            ReceiptField(vm, txnUuid) { result ->
                result.amountMilli?.let { amountText = Money.toInput(it, activeCurrencyInfo) }
                result.dateMillis?.let { dateTime = it }
                if (note.isBlank()) result.merchant?.let { note = it }
            }
            // Always shown — new, edited, SMS-linked and imported rows alike (1.3.0 fix: it was hidden when editing).
            if (!(splitOn && canSplit)) run {
                FieldRow(stringResource(R.string.repeat)) {
                    var open by remember { mutableStateOf(false) }
                    Box {
                        ValueText(repeatLabel(repeat)) { open = true }
                        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                            Repeat.all.forEach { r -> DropdownMenuItem(text = { Text(repeatLabel(r)) }, onClick = { repeat = r; open = false }) }
                        }
                    }
                }
                if (existing?.recurringId != null && repeat != Repeat.NONE) {
                    Text(stringResource(R.string.part_of_repeat), color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                }
            }
            TagField(
                tags = tags,
                selected = selectedTagIds.toSet(),
                newTag = newTagText,
                onNewTagChange = { newTagText = it },
                onToggle = { id -> selectedTagIds = if (id in selectedTagIds) selectedTagIds - id else selectedTagIds + id },
                onAdd = { addTag() },
            )
            if (existing?.isAuto == true) {
                Column(Modifier.padding(16.dp).fillMaxWidth().background(c.card, RoundedCornerShape(8.dp)).padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Chip("SMS"); Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.auto_recorded_info), fontSize = 12.sp, color = c.muted)
                    }
                }
            }
            if (existing?.smsLinked == true) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().background(c.card, RoundedCornerShape(8.dp)).padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Chip("SMS"); Spacer(Modifier.width(6.dp))
                        Icon(com.midroid.masarifi.ui.components.AppIcons.Link, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.dup_linked_info), fontSize = 12.sp, color = c.muted)
                    }
                    TextButton(onClick = { vm.splitLinked(existing.id, splitDone); onBack() }) { Text(stringResource(R.string.dup_split)) }
                }
            }
            if (existing?.possibleDupOf != null) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Chip(stringResource(R.string.dup_possible_badge), bg = com.midroid.masarifi.ui.theme.Brand.Orange.copy(alpha = 0.25f))
                    Spacer(Modifier.width(8.dp))
                    existing.possibleDupOf.split(',').firstNotNullOfOrNull { it.trim().toLongOrNull() }?.let { other ->
                        TextButton(onClick = { onOpenTxn(other) }) { Text(stringResource(R.string.dup_open_existing)) }
                    }
                }
            }
            dupWarning?.let { (draft, conflicts, continueMode) ->
                val first = conflicts.first()
                val smsMatch = conflicts.firstOrNull { com.midroid.masarifi.data.dup.DuplicateDetector.isSms(it) }
                Column(
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth()
                        .border(1.dp, com.midroid.masarifi.ui.theme.Brand.Orange, RoundedCornerShape(8.dp))
                        .background(com.midroid.masarifi.ui.theme.Brand.Orange.copy(alpha = 0.10f), RoundedCornerShape(8.dp)).padding(12.dp),
                ) {
                    Text(
                        "⚠️ " + stringResource(R.string.dup_warn_title, Fmt.dateTimeLabel(first.dateTime, s.arabic).let { d -> if (s.arabic) "\u2067$d\u2069" else ltr(d) }),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    com.midroid.masarifi.ui.components.TxnRow(first, labels.category(first), labels.account(first), s, onClick = { onOpenTxn(first.id) }, showDate = true)
                    if (conflicts.size > 1) Text(stringResource(R.string.dup_warn_more, (conflicts.size - 1).toString()), fontSize = 12.sp, color = c.muted)
                    if (smsMatch != null) Text(stringResource(R.string.dup_merge_hint), fontSize = 12.sp, color = c.muted)
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (smsMatch != null) {
                            Button(onClick = {
                                vm.mergeIntoExisting(smsMatch.id, draft)
                                if (continueMode) resetForNext() else onBack()
                            }) { Text(stringResource(R.string.dup_merge)) }
                        }
                        OutlinedButton(onClick = { dupWarning = null; doSave(draft, continueMode) }) { Text(stringResource(R.string.dup_save_anyway)) }
                        TextButton(onClick = { onOpenTxn(first.id) }) { Text(stringResource(R.string.dup_open_existing)) }
                        TextButton(onClick = { dupWarning = null }) { Text(stringResource(R.string.cancel)) }
                    }
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp)) }
            Spacer(Modifier.height(24.dp))
        }
    }

    when (picker) {
        "date" -> {
            val initialUtc = Fmt.toDate(dateTime).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
            val state = rememberDatePickerState(initialSelectedDateMillis = initialUtc)
            DatePickerDialog(
                onDismissRequest = { picker = null },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { sel ->
                            val d = Instant.ofEpochMilli(sel).atZone(ZoneOffset.UTC).toLocalDate()
                            dateTime = Fmt.toMillis(LocalDateTime.of(d, Fmt.toDateTime(dateTime).toLocalTime()))
                        }
                        picker = "time"
                    }) { Text(stringResource(R.string.ok)) }
                },
                dismissButton = { TextButton(onClick = { picker = null }) { Text(stringResource(R.string.cancel)) } },
            ) { DatePicker(state = state) }
        }
        "time" -> {
            val cur = Fmt.toDateTime(dateTime)
            val state = rememberTimePickerState(initialHour = cur.hour, initialMinute = cur.minute, is24Hour = true)
            AlertDialog(
                onDismissRequest = { picker = null },
                confirmButton = {
                    TextButton(onClick = {
                        dateTime = Fmt.toMillis(LocalDateTime.of(cur.toLocalDate(), LocalTime.of(state.hour, state.minute)))
                        picker = null
                    }) { Text(stringResource(R.string.ok)) }
                },
                dismissButton = { TextButton(onClick = { picker = null }) { Text(stringResource(R.string.cancel)) } },
                text = { TimePicker(state = state) },
            )
        }
        "account", "to" -> {
            val isTo = picker == "to"
            PickerSheet(stringResource(R.string.account), onDismiss = { picker = null }) {
                LazyVerticalGrid(GridCells.Fixed(3), Modifier.heightIn(max = 420.dp)) {
                    items(accounts.filter { !it.hidden || it.id == accountId || it.id == toAccountId }) { a ->
                        GridCell(a.name, selected = (if (isTo) toAccountId else accountId) == a.id) {
                            if (isTo) {
                                toAccountId = a.id
                            } else {
                                val newForeign = foreignCodeFor(a)
                                if (newForeign.isEmpty() && fxCurrency.isNotEmpty()) {
                                    val orig = Money.parse(amountText)
                                    val rate = CurrencyConvert.parseRate(fxRateText)
                                    if (orig != null && rate != null) {
                                        amountText = Money.toInput(CurrencyConvert.toBase(orig, rate), s.currencyInfo)
                                    }
                                }
                                accountId = a.id
                                fxCurrency = newForeign
                                if (newForeign.isEmpty()) fxRateText = ""
                            }
                            picker = null
                        }
                    }
                }
            }
        }
        "category" -> {
            val list = categories.filter { it.type == type }
            val parents = list.filter { it.parentId == null }
            val childrenOf = list.filter { it.parentId != null }.groupBy { it.parentId }
            PickerSheet(stringResource(R.string.category), onDismiss = { picker = null; partPick = null }, action = {
                TextButton(onClick = { picker = null; onEditCategories() }) {
                    Icon(Icons.Filled.Edit, null); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.edit))
                }
            }) {
                LazyColumn(Modifier.heightIn(max = 460.dp)) {
                    parents.forEach { parent ->
                        val subs = childrenOf[parent.id].orEmpty()
                        item(key = parent.id) {
                            CategoryPickRow(
                                label = parent.icon + "  " + parent.name(s.arabic),
                                selected = (partPick?.let { parts.getOrNull(it)?.first } ?: categoryId) == parent.id,
                                indented = false,
                            ) { pickCategory(parent.id) }
                        }
                        subs.forEach { sub ->
                            item(key = sub.id) {
                                CategoryPickRow(
                                    label = sub.icon + "  " + sub.name(s.arabic),
                                    selected = (partPick?.let { parts.getOrNull(it)?.first } ?: categoryId) == sub.id,
                                    indented = true,
                                ) { pickCategory(sub.id) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            stringResource(R.string.delete), stringResource(R.string.confirm_delete_txn), stringResource(R.string.delete),
            onConfirm = { vm.deleteTxn(existing); onBack() }, onDismiss = { confirmDelete = false },
        )
    }
    if (showCalc) {
        AmountCalculatorDialog(
            initial = amountText,
            currency = activeCurrencyInfo,
            arabic = s.arabic,
            onDismiss = { showCalc = false },
            onUse = { milli -> amountText = Money.toInput(milli, activeCurrencyInfo); showCalc = false },
        )
    }
}

@Composable
fun repeatLabel(r: Int): String = stringResource(
    when (r) {
        Repeat.DAILY -> R.string.repeat_daily
        Repeat.WEEKLY -> R.string.repeat_weekly
        Repeat.MONTHLY -> R.string.repeat_monthly
        Repeat.YEARLY -> R.string.repeat_yearly
        else -> R.string.repeat_none
    },
)

@Composable
private fun FieldRow(label: String, content: @Composable () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = AppTheme.colors.muted, modifier = Modifier.width(90.dp), fontSize = 14.sp)
            Box(Modifier.weight(1f)) { content() }
        }
        HorizontalDivider(Modifier.padding(start = 16.dp, end = 16.dp), color = AppTheme.colors.divider)
    }
}

/** Tag picker for the add/edit screen: existing tags as toggleable chips plus a field for a new tag. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun TagField(
    tags: List<Tag>,
    selected: Set<Long>,
    newTag: String,
    onNewTagChange: (String) -> Unit,
    onToggle: (Long) -> Unit,
    onAdd: () -> Unit,
) {
    val c = AppTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Text(stringResource(R.string.tags), color = c.muted, fontSize = 14.sp)
        if (tags.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.testTag("tag_picker"),
            ) {
                tags.forEach { tag ->
                    FilterChip(
                        selected = tag.id in selected,
                        onClick = { onToggle(tag.id) },
                        label = { Text(tag.name) },
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newTag,
                onValueChange = onNewTagChange,
                singleLine = true,
                placeholder = { Text(stringResource(R.string.tag_new_hint)) },
                modifier = Modifier.weight(1f).testTag("tag_input"),
            )
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onAdd, enabled = newTag.isNotBlank(), modifier = Modifier.testTag("tag_add")) {
                Text(stringResource(R.string.tag_add))
            }
        }
    }
    HorizontalDivider(Modifier.padding(start = 16.dp, end = 16.dp), color = c.divider)
}

@Composable
private fun ValueText(text: String, onClick: () -> Unit) {
    Text(
        text.ifBlank { " " }, Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp), fontSize = 16.sp,
    )
}

@Composable
private fun PlainField(value: String, onChange: (String) -> Unit, keyboard: KeyboardType, suffix: String? = null, color: Color = Color.Unspecified, singleLine: Boolean = true) {
    TextField(
        value = value, onValueChange = onChange, singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onBackground else color, fontWeight = if (suffix != null) FontWeight.SemiBold else FontWeight.Normal),
        suffix = suffix?.let { { Text(it) } },
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = MaterialTheme.colorScheme.primary, unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickerSheet(title: String, onDismiss: () -> Unit, action: (@Composable () -> Unit)? = null, content: @Composable () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            action?.invoke()
        }
        Spacer(Modifier.height(8.dp))
        content()
        Spacer(Modifier.height(24.dp))
    }
}


@Composable
private fun CategoryPickRow(label: String, selected: Boolean, indented: Boolean, onClick: () -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent
    Row(
        Modifier.fillMaxWidth().background(bg).clickable(onClick = onClick)
            .padding(start = if (indented) 36.dp else 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun GridCell(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .padding(0.5.dp)
            .border(0.5.dp, AppTheme.colors.divider)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent)
            .clickable(onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, textAlign = TextAlign.Center, fontSize = 14.sp, maxLines = 3) }
}

/** 2.9.0: parts of a split purchase (category + amount each), with what is still unassigned of the total. */
@Composable
private fun SplitEditor(parts: MutableList<Pair<Long?, String>>, categories: List<Category>, s: com.midroid.masarifi.data.AppSettings, total: Long, onPick: (Int) -> Unit) {
    val c = AppTheme.colors
    Column(Modifier.padding(horizontal = 16.dp).testTag("split_editor")) {
        parts.forEachIndexed { i, (catId, txt) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                val cat = categories.firstOrNull { it.id == catId }
                Text(
                    cat?.let { it.icon + " " + it.name(s.arabic) } ?: stringResource(R.string.category),
                    color = if (cat == null) c.muted else Color.Unspecified, maxLines = 1,
                    modifier = Modifier.weight(1f).clickable { onPick(i) }.padding(vertical = 12.dp),
                )
                Box(Modifier.width(130.dp)) { PlainField(txt, { v -> parts[i] = catId to v }, KeyboardType.Decimal, suffix = s.currencyInfo.symbol(s.arabic)) }
                if (parts.size > 2) IconButton(onClick = { parts.removeAt(i) }) { Icon(Icons.Filled.Delete, stringResource(R.string.delete)) }
            }
            HorizontalDivider(color = c.divider)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { parts += (null as Long?) to "" }) { Text(stringResource(R.string.split_add_part)) }
            Spacer(Modifier.weight(1f))
            val left = com.midroid.masarifi.analysis.SplitLogic.remaining(total, parts.map { Money.parse(it.second) })
            Text(stringResource(R.string.split_remaining, Fmt.money(left, s)), fontSize = 13.sp, color = if (left == 0L) c.income else c.expense)
        }
    }
}

/** 2.9.0: one receipt photo per transaction, stored as files/receipts/<uuid>.jpg (camera or gallery, downscaled). */
@Composable
private fun ReceiptField(vm: AppViewModel, txnUuid: String, onParsed: (ReceiptOcr.Result) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val version by vm.receiptVersion.collectAsStateWithLifecycle()
    val file = vm.receiptFile(txnUuid)
    val has = remember(version, txnUuid) { file.isFile }
    val scanner = remember { ReceiptOcrScanner() }
    var viewing by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var reading by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf<String?>(null) }
    fun readReceipt() {
        if (reading) return
        reading = true
        hint = null
        scope.launch {
            val outcome = runCatching { scanner.recognize(file) }
            val text = outcome.getOrNull()
            if (text == null) {
                hint = ctx.getString(
                    if (ReceiptOcrScanner.isModelProblem(outcome.exceptionOrNull())) R.string.receipt_ocr_needs_play
                    else R.string.receipt_ocr_failed,
                )
            } else {
                val r = ReceiptOcr.parse(text)
                if (r.amountMilli == null && r.dateMillis == null && r.merchant == null) {
                    hint = ctx.getString(R.string.receipt_ocr_empty)
                } else {
                    onParsed(r)
                }
            }
            reading = false
        }
    }
    fun attach(uri: android.net.Uri?) { if (uri != null) scope.launch { vm.attachReceipt(txnUuid, uri) } }
    val gallery = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { attach(it) }
    var camUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val camera = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.TakePicture()) { ok ->
        val u = camUri
        if (ok && u != null) scope.launch { vm.attachReceipt(txnUuid, u); runCatching { ctx.contentResolver.delete(u, null, null) } }
    }
    FieldRow(stringResource(R.string.receipt)) {
        if (has) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val bmp = androidx.compose.runtime.key(version) { com.midroid.masarifi.ui.warranty.rememberImage(file, 320) }
                    Box(Modifier.width(72.dp).height(72.dp).background(AppTheme.colors.card, RoundedCornerShape(8.dp)).clickable { viewing = true }.testTag("receipt_thumb")) {
                        bmp?.let { androidx.compose.foundation.Image(it, stringResource(R.string.receipt), Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { confirm = true }) { Text(stringResource(R.string.receipt_delete)) }
                }
                OutlinedButton(
                    onClick = { readReceipt() },
                    enabled = !reading,
                    modifier = Modifier.testTag("receipt_ocr"),
                ) { Text(stringResource(if (reading) R.string.receipt_ocr_reading else R.string.receipt_ocr)) }
                hint?.let { Text(it, color = AppTheme.colors.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)) }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    runCatching {
                        val f = java.io.File(ctx.cacheDir, "camera").apply { mkdirs() }.let { java.io.File(it, "receipt_${System.currentTimeMillis()}.jpg") }
                        val u = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
                        camUri = u; camera.launch(u)
                    }
                }) { Text(stringResource(R.string.warranty_take_photo)) }
                OutlinedButton(onClick = { gallery.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Text(stringResource(R.string.warranty_from_gallery))
                }
            }
        }
    }
    if (viewing) com.midroid.masarifi.ui.warranty.ZoomImageDialog(file) { viewing = false }
    if (confirm) ConfirmDialog(
        stringResource(R.string.receipt_delete), stringResource(R.string.receipt_confirm_delete), stringResource(R.string.delete),
        onConfirm = { vm.deleteReceipt(txnUuid); confirm = false }, onDismiss = { confirm = false },
    )
}

/** Calculator for the amount field: type or tap an expression, preview the result, then use it. */
@Composable
private fun AmountCalculatorDialog(
    initial: String,
    currency: com.midroid.masarifi.util.CurrencyInfo,
    arabic: Boolean,
    onDismiss: () -> Unit,
    onUse: (Long) -> Unit,
) {
    var expression by rememberSaveable { mutableStateOf(initial) }
    val result = remember(expression) { AmountCalculator.evaluate(expression) }
    val backspaceLabel = stringResource(R.string.calc_backspace)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.calc_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                // Arithmetic reads left-to-right even in the Arabic (RTL) UI.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column {
                        OutlinedTextField(
                            value = expression,
                            onValueChange = { expression = it },
                            singleLine = true,
                            label = { Text(stringResource(R.string.calc_expression)) },
                            placeholder = { Text(stringResource(R.string.calc_hint)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                            modifier = Modifier.fillMaxWidth().testTag("calc_expression"),
                        )
                        Spacer(Modifier.height(8.dp))
                        when {
                            result != null -> Text(
                                stringResource(R.string.calc_result, Money.format(result, currency, arabic)),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            expression.isNotBlank() -> Text(
                                stringResource(R.string.calc_invalid),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            else -> Text(
                                stringResource(R.string.calc_hint),
                                color = AppTheme.colors.muted,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        val rows = listOf(
                            listOf("7", "8", "9", "÷"),
                            listOf("4", "5", "6", "×"),
                            listOf("1", "2", "3", "-"),
                            listOf("0", ".", "(", ")"),
                            listOf("+", "⌫"),
                        )
                        rows.forEach { row ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                row.forEach { key ->
                                    OutlinedButton(
                                        onClick = {
                                            expression = if (key == "⌫") expression.dropLast(1) else expression + key
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                            .then(if (key == "⌫") Modifier.semantics { contentDescription = backspaceLabel } else Modifier),
                                    ) { Text(key, fontSize = 18.sp) }
                                }
                                if (row.size < 4) {
                                    OutlinedButton(
                                        onClick = { expression = "" },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(2f).height(48.dp),
                                    ) { Text(stringResource(R.string.calc_clear)) }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { result?.takeIf { it > 0 }?.let(onUse) },
                enabled = result != null && result > 0,
                modifier = Modifier.testTag("calc_use"),
            ) { Text(stringResource(R.string.calc_use)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
