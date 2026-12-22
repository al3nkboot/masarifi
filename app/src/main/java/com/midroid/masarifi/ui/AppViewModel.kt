package com.midroid.masarifi.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.midroid.masarifi.app
import com.midroid.masarifi.data.Account
import com.midroid.masarifi.data.AppSettings
import com.midroid.masarifi.data.BankCsvImport
import com.midroid.masarifi.data.BankCsvParser
import com.midroid.masarifi.data.BankCsvPending
import com.midroid.masarifi.data.BankImportResult
import com.midroid.masarifi.data.BankStatement
import com.midroid.masarifi.data.Budget
import com.midroid.masarifi.data.Category
import com.midroid.masarifi.data.CsvBackup
import com.midroid.masarifi.data.Debt
import com.midroid.masarifi.data.DebtDirection
import com.midroid.masarifi.data.DebtLogic
import com.midroid.masarifi.data.DebtSettlement
import com.midroid.masarifi.data.GoalContribution
import com.midroid.masarifi.data.InstallmentPlan
import com.midroid.masarifi.data.Installments
import com.midroid.masarifi.data.Jamaiya
import com.midroid.masarifi.data.JamaiyaLogic
import com.midroid.masarifi.data.MerchantRule
import com.midroid.masarifi.data.Recurring
import com.midroid.masarifi.data.SavingsGoal
import com.midroid.masarifi.data.ShoppingItem
import com.midroid.masarifi.data.ShoppingList
import com.midroid.masarifi.data.ShoppingTotals
import com.midroid.masarifi.data.Trip
import com.midroid.masarifi.data.Tag
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.TxnTag
import com.midroid.masarifi.data.TxnTemplate
import com.midroid.masarifi.data.TxnType
import com.midroid.masarifi.analysis.SubscriptionInference
import com.midroid.masarifi.data.backup.BackupCodec
import com.midroid.masarifi.data.backup.BackupData
import com.midroid.masarifi.data.backup.BackupFormatException
import com.midroid.masarifi.data.backup.BackupService
import com.midroid.masarifi.data.backup.BackupState
import com.midroid.masarifi.data.mm.MmFormatException
import com.midroid.masarifi.data.mm.MmImportResult
import com.midroid.masarifi.data.mm.MmPlan
import com.midroid.masarifi.data.mm.MoneyManagerImporter
import com.midroid.masarifi.data.mm.MoneyManagerParser
import com.midroid.masarifi.data.dup.DupGroup
import com.midroid.masarifi.data.dup.DuplicateDetector
import com.midroid.masarifi.sms.SmsImporter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import com.midroid.masarifi.work.BackupWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.YearMonth
import java.time.ZoneId

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application.app
    val repo = app.repository
    private val settingsStore = app.settings
    private val tagDao = repo.database.tagDao()
    private val txnTagDao = repo.database.txnTagDao()

    val settings: StateFlow<AppSettings> = settingsStore.state

    val txns: StateFlow<List<Txn>> = repo.txnDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    /** Subscriptions inferred from the expense history (read-only; see [SubscriptionInference]). */
    val subscriptions: StateFlow<List<SubscriptionInference.Subscription>> =
        txns.map { list -> SubscriptionInference.infer(list.map { SubscriptionInference.Charge.of(it) }) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    /** Every account, including soft-deleted ones (needed so transaction labels keep the original name). */
    val allAccounts: StateFlow<List<Account>> = repo.accountDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    /** Active accounts (not in the deleted bin). Hidden accounts stay in this list. */
    val accounts: StateFlow<List<Account>> = allAccounts.map { list -> list.filter { it.deletedAt == null } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val deletedAccounts: StateFlow<List<Account>> = allAccounts.map { list -> list.filter { it.deletedAt != null } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val categories: StateFlow<List<Category>> = repo.categoryDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    /** User tags shown as choices in the add/edit screen (3.3.0). */
    val tags: StateFlow<List<Tag>> = tagDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    /** Transaction↔tag links, used to filter lists by tag (3.3.0). */
    val txnTags: StateFlow<List<TxnTag>> = txnTagDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    /** Renames a tag; blank names and names already used by another tag are ignored (the name column is unique). */
    fun renameTag(tag: Tag, name: String) = viewModelScope.launch(Dispatchers.IO) {
        val n = name.trim()
        if (n.isEmpty() || n == tag.name) return@launch
        if (tagDao.all().any { it.id != tag.id && it.name.equals(n, ignoreCase = true) }) return@launch
        tagDao.update(tag.copy(name = n))
    }
    /** Deletes a tag; its links go through the txn_tags FK cascade, the transactions themselves stay. */
    fun deleteTag(tag: Tag) = viewModelScope.launch(Dispatchers.IO) { tagDao.delete(tag) }
    val budgets: StateFlow<List<Budget>> = repo.budgetDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recurring: StateFlow<List<Recurring>> = repo.recurringDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val merchantRules: StateFlow<List<MerchantRule>> = repo.merchantRuleDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val smsImportedCount: StateFlow<Int> = repo.smsLogDao.observeImportedCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Financial month currently shown on Transactions/Stats, labelled by [com.midroid.masarifi.data.FinancialMonth]. */
    val month = MutableStateFlow(com.midroid.masarifi.data.FinancialMonth.label(java.time.LocalDate.now(), settings.value.financialMonthStartDay))

    fun currentFinancialMonth(): YearMonth =
        com.midroid.masarifi.data.FinancialMonth.label(today(), settings.value.financialMonthStartDay)

    // ---------------- warranties («الضمانات», 2.5.0) ----------------
    val warranties: StateFlow<List<com.midroid.masarifi.warranty.Warranty>> = repo.warrantyDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val warrantyImages: com.midroid.masarifi.warranty.WarrantyImages get() = getApplication<android.app.Application>().app.warrantyImages
    fun saveWarranty(w: com.midroid.masarifi.warranty.Warranty, removedImages: List<String> = emptyList()) = viewModelScope.launch(Dispatchers.IO) {
        val x = w.copy(updatedAt = System.currentTimeMillis())
        if (x.id == 0L) repo.warrantyDao.insert(x) else repo.warrantyDao.update(x)
        warrantyImages.delete(removedImages - x.imageList.toSet())
    }
    fun deleteWarranty(w: com.midroid.masarifi.warranty.Warranty) = viewModelScope.launch(Dispatchers.IO) {
        repo.warrantyDao.delete(w.id); warrantyImages.delete(w.imageList)
    }
    suspend fun importWarrantyImage(uri: Uri): String? = withContext(Dispatchers.IO) { warrantyImages.import(getApplication(), uri) }
    fun discardWarrantyImages(names: List<String>) = viewModelScope.launch(Dispatchers.IO) { warrantyImages.delete(names) }

    // ---------------- receipts, split purchases, forecast (2.9.0) ----------------
    val receipts: com.midroid.masarifi.warranty.WarrantyImages get() = getApplication<android.app.Application>().app.receipts
    /** Bumped when a receipt file changes so screens re-read it. */
    val receiptVersion = MutableStateFlow(0)
    fun receiptFile(txnUuid: String) = receipts.file(com.midroid.masarifi.data.backup.receiptName(txnUuid))
    suspend fun attachReceipt(txnUuid: String, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        receipts.import(getApplication(), uri, 1600, com.midroid.masarifi.data.backup.receiptName(txnUuid)) != null
    }.also { receiptVersion.value++ }
    fun deleteReceipt(txnUuid: String) = viewModelScope.launch(Dispatchers.IO) {
        receipts.delete(listOf(com.midroid.masarifi.data.backup.receiptName(txnUuid))); receiptVersion.value++
    }
    /** Saves one purchase as one row per part (same date / account / note, shared splitGroup); the first part keeps [base]'s uuid (and receipt). */
    fun saveSplit(base: Txn, parts: List<Pair<Long, Long>>, tagIds: Collection<Long>? = null) = viewModelScope.launch(Dispatchers.IO) {
        val group = com.midroid.masarifi.data.newUuid()
        val ids = repo.inTransaction {
            parts.mapIndexed { i, (cat, amt) ->
                repo.saveTxn(base.copy(id = 0, amount = amt, categoryId = cat, splitGroup = group, uuid = if (i == 0) base.uuid else com.midroid.masarifi.data.newUuid()))
            }
        }
        if (tagIds != null) ids.forEach { txnTagDao.replaceForTxn(it, tagIds) }
        txnsChanged()
    }
    fun advance(time: Long, frequency: Int) = repo.advance(time, frequency)
    private val appLock = com.midroid.masarifi.data.AppLock(application)
    val lockEnabled = MutableStateFlow(appLock.enabled)
    /** null = turn the lock off. */
    fun setLockPin(pin: String?) { if (pin == null) appLock.disable() else appLock.enable(pin); lockEnabled.value = appLock.enabled }

    // ---------------- savings goals & debts (2.7.0) ----------------
    private val goalDao = repo.database.goalDao()
    private val debtDao = repo.database.debtDao()

    val goals: StateFlow<List<SavingsGoal>> = goalDao.observeGoals().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val goalContributions: StateFlow<List<GoalContribution>> = goalDao.observeContributions().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val debts: StateFlow<List<Debt>> = debtDao.observeDebts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val debtSettlements: StateFlow<List<DebtSettlement>> = debtDao.observeSettlements().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveGoal(g: SavingsGoal) = viewModelScope.launch(Dispatchers.IO) {
        val x = g.copy(updatedAt = System.currentTimeMillis())
        if (x.id == 0L) goalDao.insertGoal(x) else goalDao.updateGoal(x)
    }
    fun deleteGoal(g: SavingsGoal) = viewModelScope.launch(Dispatchers.IO) {
        goalDao.deleteContributionsOf(g.id)
        goalDao.deleteGoal(g.id)
    }
    fun addContribution(goalId: Long, amount: Long, note: String) = viewModelScope.launch(Dispatchers.IO) {
        goalDao.insertContribution(GoalContribution(goalId = goalId, amount = amount, date = java.time.LocalDate.now().toEpochDay(), note = note))
    }
    fun deleteContribution(c: GoalContribution) = viewModelScope.launch(Dispatchers.IO) {
        goalDao.deleteContribution(c.id)
    }

    // ---------------- shopping lists (feature b, local only) ----------------
    val shoppingLists: StateFlow<List<ShoppingList>> = repo.shoppingDao.observeLists().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun shoppingItems(listId: Long): Flow<List<ShoppingItem>> = repo.shoppingDao.observeItems(listId)

    fun saveShoppingList(l: ShoppingList) = viewModelScope.launch(Dispatchers.IO) {
        if (l.id == 0L) repo.shoppingDao.insertList(l) else repo.shoppingDao.updateList(l)
    }
    fun deleteShoppingList(l: ShoppingList) = viewModelScope.launch(Dispatchers.IO) { repo.shoppingDao.deleteList(l.id) }
    fun saveShoppingItem(i: ShoppingItem) = viewModelScope.launch(Dispatchers.IO) {
        if (i.id == 0L) repo.shoppingDao.insertItem(i) else repo.shoppingDao.updateItem(i)
    }
    fun deleteShoppingItem(i: ShoppingItem) = viewModelScope.launch(Dispatchers.IO) { repo.shoppingDao.deleteItem(i) }

    // ---------------- trip budgets («ميزانيات السفر», feature 2) ----------------
    val trips: StateFlow<List<Trip>> = repo.tripDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun saveTrip(t: Trip) = viewModelScope.launch(Dispatchers.IO) {
        if (t.id == 0L) repo.tripDao.insert(t) else repo.tripDao.update(t)
    }
    fun deleteTrip(t: Trip) = viewModelScope.launch(Dispatchers.IO) {
        repo.inTransaction { repo.tripDao.clearTransactions(t.id); repo.tripDao.delete(t.id) }
    }

    // ---------------- installments + جمعية (feature 1) ----------------
    val installmentPlans: StateFlow<List<InstallmentPlan>> =
        repo.installmentDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val jamaiya: StateFlow<List<Jamaiya>> =
        repo.jamaiyaDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveInstallment(p: InstallmentPlan) = viewModelScope.launch(Dispatchers.IO) {
        if (p.id == 0L) repo.installmentDao.insert(p) else repo.installmentDao.update(p)
    }
    fun deleteInstallment(p: InstallmentPlan) = viewModelScope.launch(Dispatchers.IO) { repo.installmentDao.delete(p.id) }

    /** Records one monthly EXPENSE payment on the plan's account (or the first active account) and advances [InstallmentPlan.paidCount]. */
    fun payInstallment(p: InstallmentPlan) = viewModelScope.launch(Dispatchers.IO) {
        repo.inTransaction {
            val plan = repo.installmentDao.get(p.id) ?: return@inTransaction
            if (!Installments.canPay(plan)) return@inTransaction
            val accounts = repo.accountDao.all().filter { it.deletedAt == null }
            val accountId = plan.accountId?.takeIf { id -> accounts.any { it.id == id } }
                ?: accounts.firstOrNull { !it.hidden }?.id ?: accounts.firstOrNull()?.id ?: return@inTransaction
            repo.saveTxn(
                Txn(type = TxnType.EXPENSE, amount = plan.monthlyAmount, accountId = accountId, categoryId = plan.categoryId,
                    note = plan.name, dateTime = System.currentTimeMillis()),
            )
            repo.installmentDao.update(plan.copy(paidCount = plan.paidCount + 1))
        }
    }

    fun saveJamaiya(j: Jamaiya) = viewModelScope.launch(Dispatchers.IO) {
        if (j.id == 0L) repo.jamaiyaDao.insert(j) else repo.jamaiyaDao.update(j)
    }
    fun deleteJamaiya(j: Jamaiya) = viewModelScope.launch(Dispatchers.IO) { repo.jamaiyaDao.delete(j.id) }

    /** Marks one contribution month paid, optionally recording it as an EXPENSE on the first active account. */
    fun payJamaiya(j: Jamaiya, monthIndex: Int, withExpense: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        repo.inTransaction {
            val row = repo.jamaiyaDao.get(j.id) ?: return@inTransaction
            if (JamaiyaLogic.isPaid(row.paidMonths, monthIndex)) return@inTransaction
            if (withExpense) {
                val account = repo.accountDao.all().firstOrNull { it.deletedAt == null && !it.hidden }
                    ?: repo.accountDao.all().firstOrNull { it.deletedAt == null } ?: return@inTransaction
                repo.saveTxn(
                    Txn(type = TxnType.EXPENSE, amount = row.monthlyAmount, accountId = account.id,
                        note = row.name, dateTime = System.currentTimeMillis()),
                )
            }
            repo.jamaiyaDao.update(row.copy(paidMonths = JamaiyaLogic.markPaid(row.paidMonths, monthIndex)))
        }
    }

    /** Records the list total as one expense, then empties the list (the list itself stays). */
    fun saveShoppingAsExpense(list: ShoppingList, categoryId: Long?, accountId: Long) = viewModelScope.launch(Dispatchers.IO) {
        val res = com.midroid.masarifi.work.LocalizedRes.of(getApplication(), settings.value.arabic)
        val total = ShoppingTotals.expense(repo.shoppingDao.items(list.id))
        if (total <= 0) {
            message(res.getString(com.midroid.masarifi.R.string.shopping_nothing_to_save))
            return@launch
        }
        repo.saveTxn(
            Txn(type = TxnType.EXPENSE, amount = total, accountId = accountId, categoryId = categoryId, note = list.name, dateTime = System.currentTimeMillis()),
            null,
        )
        repo.shoppingDao.clearItems(list.id)
        message(res.getString(com.midroid.masarifi.R.string.shopping_saved))
    }

    fun saveDebt(d: Debt) = viewModelScope.launch(Dispatchers.IO) {
        val x = d.copy(updatedAt = System.currentTimeMillis())
        if (x.id == 0L) debtDao.insertDebt(x) else debtDao.updateDebt(x)
    }
    fun deleteDebt(d: Debt) = viewModelScope.launch(Dispatchers.IO) {
        debtDao.deleteSettlementsOf(d.id)
        debtDao.deleteDebt(d.id)
    }
    fun settleDebt(d: Debt, amount: Long, accountId: Long?) = viewModelScope.launch(Dispatchers.IO) {
        val paid = amount.coerceAtMost(DebtLogic.remaining(d, debtSettlements.value))
        if (paid <= 0) return@launch
        val txnId = if (accountId != null) {
            repo.saveTxn(Txn(
                type = if (d.direction == DebtDirection.LENT) TxnType.INCOME else TxnType.EXPENSE,
                amount = paid,
                accountId = accountId,
                note = d.person,
                description = d.note,
                dateTime = System.currentTimeMillis(),
            ), null)
        } else {
            null
        }
        debtDao.insertSettlement(DebtSettlement(
            debtId = d.id,
            amount = paid,
            dateTime = System.currentTimeMillis(),
            txnId = txnId,
        ))
    }
    fun splitExpense(total: Long, people: List<String>, note: String, accountId: Long?, categoryId: Long?) = viewModelScope.launch(Dispatchers.IO) {
        val shares = DebtLogic.split(total, people.size + 1)
        val txnId = if (accountId != null) {
            repo.saveTxn(Txn(
                type = TxnType.EXPENSE,
                amount = total,
                accountId = accountId,
                categoryId = categoryId,
                note = note,
                dateTime = System.currentTimeMillis(),
            ), null)
        } else {
            null
        }
        people.forEachIndexed { i, name ->
            debtDao.insertDebt(Debt(
                person = name.trim(),
                direction = DebtDirection.LENT,
                amount = shares[i + 1],
                dateTime = System.currentTimeMillis(),
                note = note,
                splitTxnId = txnId,
            ))
        }
    }
    fun duplicateTxn(t: Txn, onDone: (Long) -> Unit) = viewModelScope.launch {
        val id = withContext(Dispatchers.IO) {
            repo.saveTxn(t.copy(
                id = 0,
                dateTime = System.currentTimeMillis(),
                uuid = com.midroid.masarifi.data.newUuid(),
                smsHash = null,
                smsLinked = false,
                possibleDupOf = null,
                isAuto = false,
                recurringId = null,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
            ), null)
        }
        onDone(id)
    }

    // ---------------- bills («الفواتير», 2.1.0) ----------------

    /** Set by the widget / a bill notification: switch to the bills tab. */
    val openBills = MutableStateFlow(false)

    /** Set by the Quick Settings tile: open the one-sentence quick add sheet. */
    val openQuickAdd = MutableStateFlow(false)

    val bills: StateFlow<List<com.midroid.masarifi.bills.Bill>> = repo.billDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val billPayments: StateFlow<List<com.midroid.masarifi.bills.BillPayment>> = repo.billDao.observePayments().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** "Today" for bill states (overridable by screenshot tests). */
    var todayOverride: java.time.LocalDate? = null
    fun today(): java.time.LocalDate = todayOverride ?: java.time.LocalDate.now()

    data class BillUndo(val message: String, val result: com.midroid.masarifi.bills.PayResult)
    private val _billUndo = MutableSharedFlow<BillUndo>(extraBufferCapacity = 4)
    val billUndo: SharedFlow<BillUndo> = _billUndo

    private fun billsChanged() { com.midroid.masarifi.widget.BillsWidget.refresh(getApplication()) }
    private fun txnsChanged() { com.midroid.masarifi.widget.SpendingWidget.refresh(getApplication()) }

    fun saveBill(b: com.midroid.masarifi.bills.Bill) = viewModelScope.launch(Dispatchers.IO) { repo.bills.save(b); billsChanged() }
    fun deleteBill(b: com.midroid.masarifi.bills.Bill) = viewModelScope.launch(Dispatchers.IO) { repo.bills.delete(b.id); billsChanged() }
    suspend fun billSmsMatches(amount: Long): List<Txn> = withContext(Dispatchers.IO) { repo.bills.smsMatches(amount, System.currentTimeMillis()) }

    fun payBill(b: com.midroid.masarifi.bills.Bill, amount: Long, accountId: Long, categoryId: Long?, linkTxnId: Long?) = viewModelScope.launch(Dispatchers.IO) {
        val r = repo.bills.pay(b.id, amount, accountId, categoryId, System.currentTimeMillis(), linkTxnId) ?: return@launch
        val res = com.midroid.masarifi.work.LocalizedRes.of(getApplication(), settings.value.arabic)
        val msg = when {
            !r.createdTxn -> res.getString(com.midroid.masarifi.R.string.bill_paid_merged, b.name)
            r.flaggedDup -> res.getString(com.midroid.masarifi.R.string.bill_paid_flagged, b.name)
            else -> res.getString(com.midroid.masarifi.R.string.bill_paid_done, b.name)
        }
        _billUndo.tryEmit(BillUndo(msg, r))
        billsChanged()
    }

    fun undoBillPayment(r: com.midroid.masarifi.bills.PayResult) = viewModelScope.launch(Dispatchers.IO) { repo.bills.undoPay(r); billsChanged() }
    fun deleteBillPayment(p: com.midroid.masarifi.bills.BillPayment) = viewModelScope.launch(Dispatchers.IO) { repo.bills.deletePayment(p.id); billsChanged() }

    fun importMi5g(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        val res = com.midroid.masarifi.work.LocalizedRes.of(getApplication(), settings.value.arabic)
        val msg = try {
            val text = BackupService.readFrom(getApplication<Application>().contentResolver, uri)
            val r = repo.bills.importMi5g(text, settings.value.currency)
            res.getString(com.midroid.masarifi.R.string.bill_import_done, r.first, r.second)
        } catch (e: com.midroid.masarifi.bills.Mi5gImportException) {
            res.getString(if (e.code == "encrypted") com.midroid.masarifi.R.string.bill_import_encrypted else com.midroid.masarifi.R.string.bill_import_invalid)
        } catch (e: Exception) {
            res.getString(com.midroid.masarifi.R.string.bill_import_invalid)
        }
        message(msg)
        billsChanged()
    }

    /** Day selected in the calendar view (used as default date when adding). */
    /** True while a transaction list is in multi-select mode (hides the add FAB). */
    var selectionActive by androidx.compose.runtime.mutableStateOf(false)
    var selectedDay: java.time.LocalDate? = null

    fun selectedDayForAdd(): Long {
        val now = java.time.LocalDateTime.now()
        val period = com.midroid.masarifi.data.FinancialMonth.period(month.value, settings.value.financialMonthStartDay)
        val day = selectedDay?.takeIf { it in period }
            ?: if (now.toLocalDate() in period) now.toLocalDate() else period.start
        return Fmt.toMillis(day.atTime(now.toLocalTime().withSecond(0).withNano(0)))
    }

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages

    val scanning = MutableStateFlow(false)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repo.ensureDefaults()
            // 2.6.2: one-time move of pre-2.6.1 Money Manager rows onto their subcategories (undoable from Repair).
            val moved = runCatching { repo.repairImportedSubcategoriesOnce() }.getOrDefault(0)
            if (moved > 0) {
                val res = com.midroid.masarifi.work.LocalizedRes.of(getApplication(), settings.value.arabic)
                val text = res.getString(com.midroid.masarifi.R.string.subcat_repair_done, moved)
                // messages has no replay: wait (briefly) for the UI to subscribe so the notice is not dropped.
                viewModelScope.launch {
                    kotlinx.coroutines.withTimeoutOrNull(15_000) { _messages.subscriptionCount.first { it > 0 } }
                    message(text)
                }
            }
            repo.processRecurring()
        }
    }

    fun message(text: String) { _messages.tryEmit(text) }

    fun updateSettings(block: (AppSettings) -> AppSettings) = settingsStore.update(block)

    /** Transaction templates (device-only JSON in settings; not backed up or synced). */
    val templates: StateFlow<List<TxnTemplate>> = settingsStore.templates
    fun addTemplate(t: TxnTemplate) = settingsStore.saveTemplates(settingsStore.templates.value + t)
    fun deleteTemplate(t: TxnTemplate) = settingsStore.saveTemplates(settingsStore.templates.value.filterNot { it.id == t.id })

    /** Home overview fold state, kept across restarts (per device). */
    val homeOverviewOpen: Boolean get() = settingsStore.homeOverviewOpen
    fun setHomeOverviewOpen(open: Boolean) { settingsStore.homeOverviewOpen = open }

    /** [repeat] null = keep the existing repeat rule unchanged. [tagIds] null = leave the transaction's tags unchanged. */
    fun saveTxn(txn: Txn, repeat: Int?, tagIds: Collection<Long>? = null) = viewModelScope.launch(Dispatchers.IO) {
        val id = repo.saveTxn(txn, repeat)
        if (tagIds != null) txnTagDao.replaceForTxn(id, tagIds)
        txnsChanged()
    }
    /** Tag ids of one transaction (loaded when an existing row is opened for editing). */
    suspend fun tagIdsOf(txnId: Long): List<Long> = withContext(Dispatchers.IO) { txnTagDao.tagIdsForTxn(txnId) }
    /** Returns the tag with [name] (case-insensitive), inserting a new one with a fresh uuid when needed. */
    suspend fun ensureTag(name: String): Tag? = withContext(Dispatchers.IO) {
        tagDao.all().firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?: tagDao.get(tagDao.insert(Tag(name = name, uuid = com.midroid.masarifi.data.newUuid())))
    }
    suspend fun repeatOf(txn: Txn): Int = withContext(Dispatchers.IO) { repo.repeatOf(txn) }
    fun deleteTxn(txn: Txn) = viewModelScope.launch(Dispatchers.IO) { repo.deleteTxn(txn); txnsChanged() }
    fun saveAccount(a: Account) = viewModelScope.launch(Dispatchers.IO) { repo.saveAccount(a) }
    fun reorderAccounts(ids: List<Long>) = viewModelScope.launch(Dispatchers.IO) { repo.reorderAccounts(ids) }
    fun moveAccount(a: Account, toId: Long) = viewModelScope.launch(Dispatchers.IO) { repo.removeAccount(a, com.midroid.masarifi.data.Repository.AccountRemoval.MOVE, toId) }
    fun softDeleteAccount(a: Account) = viewModelScope.launch(Dispatchers.IO) { repo.removeAccount(a, com.midroid.masarifi.data.Repository.AccountRemoval.SOFT) }
    fun wipeAccount(a: Account) = viewModelScope.launch(Dispatchers.IO) { repo.removeAccount(a, com.midroid.masarifi.data.Repository.AccountRemoval.WIPE) }
    fun restoreAccount(a: Account) = viewModelScope.launch(Dispatchers.IO) { repo.restoreAccount(a) }
    fun mergeAccounts(source: Account, target: Account) = viewModelScope.launch(Dispatchers.IO) { repo.mergeAccounts(source, target) }
    fun saveCategory(c: Category) = viewModelScope.launch(Dispatchers.IO) { repo.saveCategory(c) }
    fun deleteCategory(c: Category) = viewModelScope.launch(Dispatchers.IO) { repo.deleteCategory(c) }
    fun reorderCategories(orderedIds: List<Long>) = viewModelScope.launch(Dispatchers.IO) { repo.reorderCategories(orderedIds) }
    fun setBudget(categoryId: Long, amount: Long) = viewModelScope.launch(Dispatchers.IO) { repo.setBudget(categoryId, amount) }
    fun setRecurringActive(r: Recurring, active: Boolean) = viewModelScope.launch(Dispatchers.IO) { repo.recurringDao.update(r.copy(active = active)) }
    fun setRecurringFrozen(id: Long, frozen: Boolean) = viewModelScope.launch(Dispatchers.IO) { repo.setRecurringFrozen(id, frozen) }
    fun deleteRecurring(r: Recurring) = viewModelScope.launch(Dispatchers.IO) { repo.recurringDao.delete(r.id) }
    fun deleteMerchantRule(r: MerchantRule) = viewModelScope.launch(Dispatchers.IO) { repo.merchantRuleDao.delete(r.merchantKey) }

    // ---------------- Money Manager import ----------------

    val mmUi = MutableStateFlow<MmUi?>(null)

    fun mmPick(uri: Uri) {
        mmUi.value = MmUi.Reading
        viewModelScope.launch(Dispatchers.IO) {
            mmUi.value = try {
                val bytes = getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                    BackupService.readLimited(input, 50 * 1024 * 1024) ?: throw java.io.IOException("too large")
                } ?: throw java.io.IOException("no input")
                val parsed = MoneyManagerParser.parseFile(bytes)
                MmUi.Preview(MoneyManagerImporter(repo).plan(parsed))
            } catch (e: MmFormatException) {
                MmUi.Error(if (e.code == "legacy_xls" || e.code == "no_header") e.code else "generic")
            } catch (e: Exception) {
                android.util.Log.w("Masarifi", "Money Manager import failed", e)
                MmUi.Error("generic")
            }
        }
    }

    fun mmConfirm() {
        val p = (mmUi.value as? MmUi.Preview)?.plan ?: return
        mmUi.value = MmUi.Importing
        viewModelScope.launch(Dispatchers.IO) {
            mmUi.value = try { MmUi.Done(MoneyManagerImporter(repo).commit(p.parse)) } catch (e: Exception) {
                android.util.Log.w("Masarifi", "Money Manager import commit failed", e)
                MmUi.Error("generic")
            }
        }
    }

    fun mmDismiss() { mmUi.value = null }

    // ---------------- Device sync (shared SAF file on Google Drive, merge / last-write-wins) ----------------

    private val syncStore = app.syncStore
    private val syncService = app.syncService
    val syncState: StateFlow<com.midroid.masarifi.data.sync.SyncState> = syncStore.state
    val syncUi = MutableStateFlow<SyncUi?>(null)
    private val rwFlags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION

    private fun takePermission(uri: Uri): Boolean = runCatching {
        getApplication<Application>().contentResolver.takePersistableUriPermission(uri, rwFlags); true
    }.getOrDefault(false)

    private fun releaseOld(newUri: Uri?) {
        val old = syncStore.current.fileUri ?: return
        if (old != newUri?.toString()) runCatching { getApplication<Application>().contentResolver.releasePersistableUriPermission(Uri.parse(old), rwFlags) }
    }

    /** Device A: a new (empty) file was created with ACTION_CREATE_DOCUMENT → write the initial snapshot. */
    fun syncCreate(uri: Uri, done: (com.midroid.masarifi.data.sync.SyncStats?) -> String) {
        val persist = takePermission(uri)
        releaseOld(uri)
        val cr = getApplication<Application>().contentResolver
        syncStore.update { it.copy(fileUri = uri.toString(), fileLabel = BackupService.displayName(cr, uri) ?: uri.lastPathSegment, fileId = null, devices = emptyMap(), persistable = persist) }
        runSync("setup", acceptOther = true, done = done)
    }

    /** Device B: an existing file was picked with ACTION_OPEN_DOCUMENT → preview, then confirm the merge. */
    fun syncOpen(uri: Uri) {
        syncUi.value = SyncUi.Busy
        viewModelScope.launch(Dispatchers.IO) {
            val cr = getApplication<Application>().contentResolver
            syncUi.value = try {
                val snap = com.midroid.masarifi.data.sync.SyncCodec.decode(BackupService.readFrom(cr, uri))
                SyncUi.ConfirmOpen(uri, BackupService.displayName(cr, uri) ?: uri.lastPathSegment ?: "?", snap.live.size, snap.devices.values.map { it.name })
            } catch (e: com.midroid.masarifi.data.sync.SyncFormatException) {
                SyncUi.Error(e.code)
            } catch (e: Exception) {
                SyncUi.Error("io")
            }
        }
    }

    fun syncConfirmOpen(done: (com.midroid.masarifi.data.sync.SyncStats?) -> String) {
        val c = syncUi.value as? SyncUi.ConfirmOpen ?: return
        val persist = takePermission(c.uri)
        releaseOld(c.uri)
        syncStore.update { it.copy(fileUri = c.uri.toString(), fileLabel = c.label, fileId = null, devices = emptyMap(), persistable = persist) }
        runSync("setup", acceptOther = true, done = done)
    }

    fun syncNow(done: (com.midroid.masarifi.data.sync.SyncStats?) -> String, acceptOther: Boolean = false) = runSync("manual", acceptOther, done)

    private fun runSync(trigger: String, acceptOther: Boolean, done: (com.midroid.masarifi.data.sync.SyncStats?) -> String) {
        val uri = syncStore.current.fileUri ?: return
        syncUi.value = SyncUi.Busy
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val r = syncService.sync(com.midroid.masarifi.data.sync.SafSyncFile(getApplication<Application>().contentResolver, Uri.parse(uri)), trigger, acceptOther)
                    Result.success(r)
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            com.midroid.masarifi.work.SyncWorker.schedule(getApplication())
            result.fold(
                onSuccess = { syncUi.value = null; message(done(it.stats)) },
                onFailure = { e ->
                    syncUi.value = when (e) {
                        is com.midroid.masarifi.data.sync.SyncMismatchException -> SyncUi.Mismatch(e.fileId, syncStore.current.fileId ?: "?")
                        is com.midroid.masarifi.data.sync.SyncFormatException -> SyncUi.Error(e.code)
                        is SecurityException -> SyncUi.Error("no_access")
                        else -> { message(done(null)); null }
                    }
                },
            )
        }
    }

    fun syncDisconnect() {
        releaseOld(null)
        syncStore.update { it.copy(fileUri = null, fileLabel = null, fileId = null, devices = emptyMap()) }
        com.midroid.masarifi.work.SyncWorker.schedule(getApplication())
    }

    fun syncDismiss() { syncUi.value = null }
    fun setSyncAuto(v: Boolean) { syncStore.update { it.copy(auto = v) }; com.midroid.masarifi.work.SyncWorker.schedule(getApplication()) }
    fun setSyncInterval(min: Int) { syncStore.update { it.copy(intervalMin = min) }; com.midroid.masarifi.work.SyncWorker.schedule(getApplication()) }
    fun setDeviceName(name: String) { if (name.isNotBlank()) syncStore.update { it.copy(deviceName = name.trim().take(40)) } }

    // ---------------- Backup / restore (Storage Access Framework → Google Drive, no OAuth) ----------------

    private val backupStore = app.backupStore
    private val backupService = app.backupService
    val backupState: StateFlow<BackupState> = backupStore.state
    val backupBusy = MutableStateFlow(false)
    val restoreUi = MutableStateFlow<RestoreUi?>(null)

    fun backupNow(uri: Uri, done: (Int) -> String) {
        backupBusy.value = true
        viewModelScope.launch {
            val n = withContext(Dispatchers.IO) {
                try {
                    val (json, d) = backupService.encodeCurrent()
                    BackupService.writeTo(getApplication<Application>().contentResolver, uri, json)
                    backupStore.update { it.copy(lastAt = System.currentTimeMillis(), lastOk = true, lastError = null, lastFile = BackupService.displayName(getApplication<Application>().contentResolver, uri)) }
                    d.transactions.size
                } catch (e: Exception) {
                    backupStore.update { it.copy(lastAt = System.currentTimeMillis(), lastOk = false, lastError = e.message ?: e.javaClass.simpleName) }
                    -1
                }
            }
            backupBusy.value = false
            message(done(n))
        }
    }

    /** Called with the folder picked via ACTION_OPEN_DOCUMENT_TREE. Writes a first backup to verify the folder works. */
    fun chooseBackupFolder(uri: Uri, ok: String, unsupported: String) {
        backupBusy.value = true
        viewModelScope.launch {
            val success = withContext(Dispatchers.IO) {
                val cr = getApplication<Application>().contentResolver
                val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                try {
                    cr.takePersistableUriPermission(uri, flags)
                    val (json, _) = backupService.encodeCurrent()
                    val name = BackupService.writeToFolder(cr, uri, json)
                    val old = backupStore.current.treeUri
                    if (old != null && old != uri.toString()) runCatching { cr.releasePersistableUriPermission(Uri.parse(old), flags) }
                    backupStore.update {
                        it.copy(treeUri = uri.toString(), folderLabel = BackupService.folderLabel(cr, uri), lastAt = System.currentTimeMillis(),
                            lastOk = true, lastError = null, lastFile = name)
                    }
                    true
                } catch (e: Exception) {
                    android.util.Log.w("Masarifi", "Backup folder not usable", e)
                    runCatching { cr.releasePersistableUriPermission(uri, flags) }
                    false
                }
            }
            if (success) BackupWorker.schedule(getApplication())
            backupBusy.value = false
            message(if (success) ok else unsupported)
        }
    }

    fun clearBackupFolder() {
        val old = backupStore.current.treeUri
        if (old != null) runCatching {
            getApplication<Application>().contentResolver.releasePersistableUriPermission(
                Uri.parse(old), android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        backupStore.update { it.copy(treeUri = null, folderLabel = null) }
        BackupWorker.schedule(getApplication())
    }

    fun setAutoDaily(v: Boolean) { backupStore.update { it.copy(autoDaily = v) }; BackupWorker.schedule(getApplication()) }
    fun setBackupOnChange(v: Boolean) { backupStore.update { it.copy(onChange = v) } }

    fun restorePick(uri: Uri) {
        restoreUi.value = RestoreUi.Reading
        viewModelScope.launch(Dispatchers.IO) {
            restoreUi.value = try {
                RestoreUi.Preview(BackupCodec.decode(BackupService.readFrom(getApplication<Application>().contentResolver, uri)))
            } catch (e: BackupFormatException) {
                RestoreUi.Error(if (e.code == "newer") "newer" else "invalid")
            } catch (e: Exception) {
                RestoreUi.Error("generic")
            }
        }
    }

    fun restoreConfirm(done: (Int) -> String, onLanguageChanged: () -> Unit) {
        val d = (restoreUi.value as? RestoreUi.Preview)?.data ?: return
        restoreUi.value = RestoreUi.Restoring
        val oldLang = settings.value.language
        viewModelScope.launch {
            val n = withContext(Dispatchers.IO) {
                try {
                    // Safety copy of the current data inside the app before replacing it.
                    runCatching {
                        val dir = java.io.File(getApplication<Application>().filesDir, "backups").apply { mkdirs() }
                        java.io.File(dir, "pre-restore.json").writeText(backupService.encodeCurrent().first)
                    }
                    backupService.restore(d)
                    d.transactions.size
                } catch (e: Exception) {
                    android.util.Log.w("Masarifi", "Restore failed", e)
                    -1
                }
            }
            restoreUi.value = null
            message(done(n))
            if (n >= 0 && settings.value.language != oldLang) onLanguageChanged()
        }
    }

    fun restoreDismiss() { restoreUi.value = null }

    /** Single «استعادة» picker: detects the file type and routes to full restore / CSV merge / Money Manager import. */
    fun restoreAny(uri: Uri) {
        restoreUi.value = RestoreUi.Reading
        viewModelScope.launch(Dispatchers.IO) {
            val cr = getApplication<Application>().contentResolver
            val bytes = runCatching { cr.openInputStream(uri)?.use { BackupService.readLimited(it, BackupService.MAX_BACKUP_BYTES) } }.getOrNull()
            if (bytes == null) { restoreUi.value = RestoreUi.Error("generic"); return@launch }
            when (com.midroid.masarifi.data.backup.RestoreFileDetector.detect(bytes, BackupService.displayName(cr, uri))) {
                com.midroid.masarifi.data.backup.RestoreFileKind.APP_BACKUP -> restoreUi.value = try {
                    RestoreUi.Preview(BackupCodec.decode(String(bytes, Charsets.UTF_8)))
                } catch (e: BackupFormatException) { RestoreUi.Error(if (e.code == "newer") "newer" else "invalid") }
                com.midroid.masarifi.data.backup.RestoreFileKind.APP_CSV ->
                    restoreUi.value = RestoreUi.CsvConfirm(uri, (CsvBackup.parse(String(bytes, Charsets.UTF_8).removePrefix("\uFEFF")).size - 1).coerceAtLeast(0))
                com.midroid.masarifi.data.backup.RestoreFileKind.MONEY_MANAGER -> { restoreUi.value = null; withContext(Dispatchers.Main) { mmPick(uri) } }
                com.midroid.masarifi.data.backup.RestoreFileKind.SYNC_FILE -> restoreUi.value = RestoreUi.Error("sync_file")
                com.midroid.masarifi.data.backup.RestoreFileKind.UNKNOWN -> restoreUi.value = RestoreUi.Error("invalid")
            }
        }
    }

    fun restoreCsvConfirm(done: (Int) -> String) {
        val r = restoreUi.value as? RestoreUi.CsvConfirm ?: return
        restoreUi.value = null
        importCsv(r.uri, done)
    }

    // ---- repair lost categories (1.7.1) ----
    val relinkUi = MutableStateFlow<com.midroid.masarifi.data.catfix.CategoryRelink.Plan?>(null)
    val relinkError = MutableStateFlow(false)
    val uncategorizedCount: StateFlow<Int> = combine(txns, categories) { t, c ->
        val ids = c.map { it.id }.toSet()
        t.count { it.type != TxnType.TRANSFER && ((it.categoryId != null && it.categoryId !in ids) || (it.categoryId == null && it.isAuto)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun relinkPlan(uri: Uri?) = viewModelScope.launch(Dispatchers.IO) {
        relinkError.value = false
        try {
            val backup = uri?.let { BackupCodec.decode(BackupService.readFrom(getApplication<Application>().contentResolver, it)) }
            relinkUi.value = com.midroid.masarifi.data.catfix.CategoryRelink(repo).plan(backup)
        } catch (e: Exception) { relinkError.value = true }
    }
    fun relinkApply(done: (Int) -> String) {
        val p = relinkUi.value ?: return
        relinkUi.value = null
        viewModelScope.launch { val n = withContext(Dispatchers.IO) { com.midroid.masarifi.data.catfix.CategoryRelink(repo).apply(p) }; message(done(n)) }
    }
    fun relinkDismiss() { relinkUi.value = null; relinkError.value = false }

    // ---------------- bulk edit & delete with undo ----------------

    private val _undoEvents = MutableSharedFlow<UndoEvent>(extraBufferCapacity = 4)
    val undoEvents: SharedFlow<UndoEvent> = _undoEvents

    /** Deletes [ids] in one DB transaction, then offers undo via [undoEvents]. [message] formats the count. */
    fun deleteTxns(ids: Collection<Long>, message: (Int) -> String) = viewModelScope.launch {
        val rows = withContext(Dispatchers.IO) { repo.deleteTxns(ids) }
        if (rows.isNotEmpty()) { _undoEvents.tryEmit(UndoEvent(message(rows.size), rows)); txnsChanged() }
    }

    fun undoDelete(rows: List<Txn>) = viewModelScope.launch(Dispatchers.IO) { repo.restoreTxns(rows); txnsChanged() }

    /**
     * Bulk edit: moves the selected rows to [category]; only rows of the category's
     * type change (transfers and rows already there are skipped, see [com.midroid.masarifi.analysis.BulkEdit]).
     * [message] formats (changed, skipped) for the snackbar.
     */
    fun bulkSetCategory(ids: Collection<Long>, category: Category, message: (Int, Int) -> String) = viewModelScope.launch {
        val plan = withContext(Dispatchers.IO) {
            val rows = ids.chunked(500).flatMap { repo.txnDao.byIds(it) }
            val plan = com.midroid.masarifi.analysis.BulkEdit.categoryPlan(rows, category)
            if (plan.applyIds.isNotEmpty()) repo.inTransaction {
                plan.applyIds.chunked(500).forEach { repo.txnDao.setCategory(it, category.id) }
            }
            plan
        }
        if (plan.applyIds.isNotEmpty()) { repo.notifyBulkChange(); txnsChanged() }
        message(message(plan.applyIds.size, ids.size - plan.applyIds.size))
    }

    /**
     * Bulk edit: adds [tag] to every selected row that does not already carry it,
     * keeping each row's other tags. [message] formats (changed, skipped).
     */
    fun bulkAddTag(ids: Collection<Long>, tag: Tag, message: (Int, Int) -> String) = viewModelScope.launch {
        val plan = withContext(Dispatchers.IO) {
            val rows = ids.chunked(500).flatMap { repo.txnDao.byIds(it) }
            val plan = com.midroid.masarifi.analysis.BulkEdit.tagPlan(rows, txnTagDao.txnIdsForTag(tag.id).toSet())
            if (plan.applyIds.isNotEmpty()) repo.inTransaction {
                val at = System.currentTimeMillis()
                plan.applyIds.forEach { txnTagDao.link(com.midroid.masarifi.data.TxnTag(it, tag.id)); txnTagDao.touchTxn(it, at) }
            }
            plan
        }
        if (plan.applyIds.isNotEmpty()) txnsChanged()
        message(message(plan.applyIds.size, ids.size - plan.applyIds.size))
    }

    // ---------------- duplicates ----------------

    val dismissedPairs: StateFlow<List<String>> = repo.dupDao.observeDismissed().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dupGroups: StateFlow<List<DupGroup>> = combine(txns, dismissedPairs, settings, billPayments) { t, d, s, p ->
        val billUuids = p.mapNotNull { it.txnUuid }.toHashSet()
        DuplicateDetector.scan(t, s.dupWindowHours, d.toHashSet(), t.filter { it.uuid in billUuids }.map { it.id }.toHashSet())
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Existing transactions that look like [draft] (same type + amount within the window). */
    fun conflictsFor(draft: Txn): List<Txn> = DuplicateDetector.manualConflicts(draft, txns.value, settings.value.dupWindowHours)

    fun mergeGroup(ids: List<Long>, done: String) = viewModelScope.launch {
        withContext(Dispatchers.IO) { repo.mergeGroup(ids) }
        message(done)
    }

    fun keepBoth(ids: List<Long>, done: String) = viewModelScope.launch {
        withContext(Dispatchers.IO) { repo.keepBoth(ids) }
        message(done)
    }

    fun mergeIntoExisting(existingId: Long, draft: Txn) = viewModelScope.launch(Dispatchers.IO) { repo.mergeIntoExisting(existingId, draft) }

    /** Splits the most recent SMS linked to [txnId] back into its own transaction. */
    fun splitLinked(txnId: Long, done: String) = viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) { repo.dupDao.linksFor(txnId).firstOrNull()?.let { repo.splitLink(it.id) } != null }
        if (ok) message(done)
    }

    fun balances(accounts: List<Account>, txns: List<Txn>): List<AccountBalance> =
        com.midroid.masarifi.data.accountBalances(accounts, txns).map { AccountBalance(it.first, it.second) }

    /** Safe-to-spend plan from the same balances as the forecast card, current bills and settings. */
    fun safeToSpendPlan(today: java.time.LocalDate = today(), now: Long = System.currentTimeMillis()): com.midroid.masarifi.analysis.SafeToSpend.Plan =
        com.midroid.masarifi.analysis.SafeToSpend.plan(
            current = com.midroid.masarifi.data.NetWorthCalc.compute(balances(accounts.value, txns.value).map { it.account to it.balance }).net,
            rules = recurring.value,
            bills = bills.value,
            plannedSavings = settings.value.plannedSavings,
            paydayDay = settings.value.paydayDay,
            today = today,
            now = now,
            advance = ::advance,
        )

    fun scanInbox(sinceMillis: Long? = null, doneText: (SmsImporter.ScanResult) -> String) {
        if (scanning.value) return
        scanning.value = true
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { SmsImporter.scanInbox(getApplication(), sinceMillis = sinceMillis) }.getOrDefault(SmsImporter.ScanResult(0, 0)) }
            scanning.value = false
            message(doneText(r))
        }
    }

    fun rescanInbox(sinceMillis: Long? = null, doneText: (SmsImporter.ScanResult) -> String) {
        if (scanning.value) return
        scanning.value = true
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { SmsImporter.rescanInbox(getApplication(), sinceMillis = sinceMillis) }.getOrDefault(SmsImporter.ScanResult(0, 0)) }
            scanning.value = false
            message(doneText(r))
        }
    }

    /** Own-wallet top-up rules (empty list is stored as "[]"; [reset] restores the defaults). */
    /** Period of «الملخص المالي». */
    val summaryPeriod = MutableStateFlow<com.midroid.masarifi.ui.summary.PeriodChoice>(com.midroid.masarifi.ui.summary.PeriodChoice.ThisMonth)

    // ---- SMS repair tool ----
    val repairPlan = MutableStateFlow<List<com.midroid.masarifi.data.repair.RepairItem>?>(null)
    val repairBusy = MutableStateFlow(false)
    val lastRepair: StateFlow<com.midroid.masarifi.data.RepairBatch?> = repo.repairDao.observeLatest().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun scanRepair() = viewModelScope.launch {
        repairBusy.value = true
        repairPlan.value = withContext(Dispatchers.IO) { repo.planRepair() }
        repairBusy.value = false
    }
    fun applyRepair(items: List<com.midroid.masarifi.data.repair.RepairItem>, done: (Int) -> String) = viewModelScope.launch {
        repairBusy.value = true
        withContext(Dispatchers.IO) { repo.applyRepair(items) }
        repairPlan.value = null
        repairBusy.value = false
        message(done(items.size))
    }
    fun undoRepair(id: Long, done: String) = viewModelScope.launch {
        withContext(Dispatchers.IO) { repo.undoRepair(id) }
        repairPlan.value = null
        message(done)
    }

    // ---- Card / account mappings (SMS last 4 digits → account), stored on the device only ----
    val cardMappings: StateFlow<List<com.midroid.masarifi.data.CardMapping>> =
        repo.cardMappingDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun saveCardMapping(m: com.midroid.masarifi.data.CardMapping) = viewModelScope.launch(Dispatchers.IO) {
        if (m.id == 0L) repo.cardMappingDao.insert(m.copy(source = 0)) else repo.cardMappingDao.update(m.copy(source = 0))
    }
    fun deleteCardMapping(m: com.midroid.masarifi.data.CardMapping) = viewModelScope.launch(Dispatchers.IO) { repo.cardMappingDao.delete(m.id) }

    private val cardBannerDismissed = MutableStateFlow(settingsStore.flag(CARD_BANNER_FLAG))
    /** Accounts with SMS transactions but no card digits configured → one-time banner (empty = no banner). */
    val cardSetupNeeded: StateFlow<List<Account>> = combine(txns, accounts, cardMappings, cardBannerDismissed) { t, a, m, dismissed ->
        if (dismissed) emptyList() else {
            val mapped = m.mapNotNull { it.accountId }.toSet()
            val sms = t.filter { it.isAuto }.map { it.accountId }.toSet()
            a.filter { it.id in sms && it.id !in mapped && it.cardLast4.isNullOrBlank() }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun dismissCardBanner() { settingsStore.setFlag(CARD_BANNER_FLAG); cardBannerDismissed.value = true }

    fun setWalletTopups(list: List<com.midroid.masarifi.sms.WalletTopup>?) =
        updateSettings { it.copy(walletTopups = list?.let { l -> com.midroid.masarifi.sms.WalletTopupCodec.encode(l) } ?: "") }

    /** The account a top-up rule currently resolves to (without creating it). */
    fun topupTargetName(t: com.midroid.masarifi.sms.WalletTopup, accounts: List<Account>, arabic: Boolean): String {
        t.targetAccountUuid?.let { u -> accounts.firstOrNull { it.uuid == u }?.let { return it.name } }
        val p = com.midroid.masarifi.sms.DefaultSmsConfig.banks.firstOrNull { it.id == t.targetBankId }
        if (p != null) {
            val names = listOf(p.accountName(true), p.accountName(false))
            return accounts.firstOrNull { a -> names.any { a.name == it || a.name.startsWith("$it ••") } }?.name ?: p.accountName(arabic)
        }
        return t.name(arabic)
    }

    fun exportCsv(uri: Uri, done: (Int) -> String) = viewModelScope.launch {
        val n = withContext(Dispatchers.IO) {
            runCatching {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { CsvBackup.export(repo, it, settings.value) } ?: -1
            }.getOrDefault(-1)
        }
        message(done(n))
    }

    fun importCsv(uri: Uri, done: (Int) -> String) = viewModelScope.launch {
        val n = withContext(Dispatchers.IO) {
            runCatching {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use { CsvBackup.import(repo, it, settings.value) } ?: -1
            }.getOrDefault(-1)
        }
        message(done(n))
    }

    /** Reads and parses a picked bank CSV and returns what importing it would do (null = unreadable). */
    fun previewBankCsv(uri: Uri, done: (BankCsvPending?) -> Unit) = viewModelScope.launch {
        val pending = withContext(Dispatchers.IO) {
            runCatching {
                val text = getApplication<Application>().contentResolver.openInputStream(uri)
                    ?.use { it.bufferedReader(Charsets.UTF_8).readText() }
                    ?: return@runCatching null
                val statement = BankCsvParser.parseStatement(text) ?: return@runCatching null
                if (statement.rows.isEmpty()) return@runCatching null
                val existing = BankCsvImport.existingKeys(repo, ZoneId.systemDefault())
                BankCsvPending(statement, BankCsvImport.preview(statement, existing))
            }.getOrNull()
        }
        done(pending)
    }

    fun importBankCsv(statement: BankStatement, done: (BankImportResult?) -> String) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching { BankCsvImport.import(repo, statement) }.getOrNull()
        }
        message(done(result))
    }

    private companion object { const val CARD_BANNER_FLAG = "card_banner_v5_dismissed" }
}
