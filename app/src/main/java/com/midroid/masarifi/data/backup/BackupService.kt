package com.midroid.masarifi.data.backup

import android.content.ContentResolver
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.DocumentsContract
import com.midroid.masarifi.data.Repository
import com.midroid.masarifi.data.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Device-local backup configuration & status (never included in the backup itself). */
data class BackupState(
    val treeUri: String? = null,
    val folderLabel: String? = null,
    val autoDaily: Boolean = true,
    val onChange: Boolean = false,
    val lastAt: Long = 0,
    val lastOk: Boolean = true,
    val lastError: String? = null,
    val lastFile: String? = null,
)

class BackupStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("masarifi_backup", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<BackupState> = _state.asStateFlow()
    val current get() = _state.value

    private fun read() = BackupState(
        treeUri = prefs.getString("treeUri", null), folderLabel = prefs.getString("folderLabel", null),
        autoDaily = prefs.getBoolean("autoDaily", true), onChange = prefs.getBoolean("onChange", false),
        lastAt = prefs.getLong("lastAt", 0), lastOk = prefs.getBoolean("lastOk", true),
        lastError = prefs.getString("lastError", null), lastFile = prefs.getString("lastFile", null),
    )

    @Synchronized
    fun update(block: (BackupState) -> BackupState) {
        val n = block(_state.value)
        prefs.edit().putString("treeUri", n.treeUri).putString("folderLabel", n.folderLabel).putBoolean("autoDaily", n.autoDaily)
            .putBoolean("onChange", n.onChange).putLong("lastAt", n.lastAt).putBoolean("lastOk", n.lastOk)
            .putString("lastError", n.lastError).putString("lastFile", n.lastFile).apply()
        _state.value = n
    }
}

/** Receipt photo file of a transaction (app-private `files/receipts/`). */
fun receiptName(txnUuid: String) = "$txnUuid.jpg"

/** Builds/restores full backups and writes them via the Storage Access Framework (works with Google Drive, no OAuth). */
class BackupService(
    private val repo: Repository,
    private val settings: SettingsStore,
    private val images: com.midroid.masarifi.warranty.WarrantyImages? = null,
    private val receipts: com.midroid.masarifi.warranty.WarrantyImages? = null,
    private val appVersion: () -> String,
) {
    private val dao get() = repo.database.backupDao()

    suspend fun snapshot(now: Long = System.currentTimeMillis()): BackupData = repo.inTransaction {
        val goalDao = repo.database.goalDao()
        val debtDao = repo.database.debtDao()
        BackupData(
            createdAt = now, appVersion = appVersion(), settings = settings.current,
            accounts = dao.accounts(), categories = dao.categories(), transactions = dao.transactions(),
            recurring = dao.recurring(), budgets = dao.budgets(), merchantRules = dao.merchantRules(), smsLog = dao.smsLog(),
            smsLinks = dao.smsLinks(), dupDismissed = dao.dupDismissed(), cardMappings = dao.cardMappings(),
            bills = repo.billDao.all(), billPayments = repo.billDao.payments(),
            goals = goalDao.allGoals(), goalContributions = goalDao.allContributions(),
            debts = debtDao.allDebts(), debtSettlements = debtDao.allSettlements(),
            trips = dao.trips(), installmentPlans = dao.installmentPlans(), jamaiya = dao.jamaiya(),
            tags = dao.tags(), txnTags = dao.txnTags(),
        ).let { d ->
            val w = repo.warrantyDao.all()
            d.copy(receipts = receipts?.let { st -> d.transactions.mapNotNull { t -> receiptName(t.uuid).let { n -> st.read(n)?.let { n to it } } }.toMap() })
                .copy(warranties = w, warrantyImages = images?.let { st -> w.flatMap { it.imageList }.distinct().mapNotNull { n -> st.read(n)?.let { n to it } }.toMap() })
        }
    }

    /** Replaces ALL data with the backup in a single transaction (rolled back entirely on error). */
    suspend fun restore(d: BackupData) {
        repo.inTransaction {
            // card mappings of this phone point at its own account ids: keep them (re-pointed by account id / name) when the file has none
            val oldAccounts = dao.accounts().associateBy { it.id }
            val oldMaps = dao.cardMappings()
            val oldCats = dao.categories().associateBy { it.id }
            dao.clearCardMappings(); dao.clearRepairBatches() // repair undo data refers to the replaced rows
            dao.clearTransactions(); dao.clearRecurring(); dao.clearBudgets(); dao.clearMerchantRules(); dao.clearSmsLog()
            dao.clearSmsLinks(); dao.clearDupDismissed(); repo.database.smsBalanceDao().clear()
            dao.clearAccounts(); dao.clearCategories(); dao.clearTrips()
            dao.clearInstallmentPlans(); dao.clearJamaiya()
            dao.clearTxnTags(); dao.clearTags()
            dao.insertAccounts(d.accounts); dao.insertCategories(d.categories)
            dao.insertTrips(d.trips)
            val tripIds = d.trips.map { it.id }.toSet()
            d.transactions.chunked(500).forEach { chunk ->
                dao.insertTransactions(chunk.map { if (it.tripId != null && it.tripId !in tripIds) it.copy(tripId = null) else it })
            }
            dao.insertRecurring(d.recurring); dao.insertBudgets(d.budgets); dao.insertMerchantRules(d.merchantRules)
            d.smsLog.chunked(500).forEach { dao.insertSmsLog(it) }
            d.smsLinks.chunked(500).forEach { dao.insertSmsLinks(it) }
            dao.insertDupDismissed(d.dupDismissed)
            val maps = d.cardMappings ?: oldMaps.mapNotNull { m ->
                val old = m.accountId?.let { oldAccounts[it] } ?: return@mapNotNull m.copy(id = 0)
                val acc = d.accounts.firstOrNull { it.uuid == old.uuid } ?: d.accounts.firstOrNull { it.name == old.name } ?: return@mapNotNull null
                m.copy(id = 0, accountId = acc.id)
            }
            val valid = d.accounts.map { it.id }.toSet()
            val validCats = d.categories.map { it.id }.toSet()
            dao.insertInstallmentPlans(d.installmentPlans.map {
                it.copy(accountId = it.accountId?.takeIf { id -> id in valid }, categoryId = it.categoryId?.takeIf { id -> id in validCats })
            })
            dao.insertJamaiya(d.jamaiya)
            dao.insertCardMappings(maps.filter { it.accountId == null || it.accountId in valid })
            // bills: replaced when the file has them; an older file keeps this phone's bills, re-pointed to the restored
            // accounts / categories (by uuid, then name) so nothing is lost
            val billDao = repo.billDao
            if (d.bills != null) {
                billDao.clearPayments(); billDao.clearBills()
                val cats = d.categories.map { it.id }.toSet()
                billDao.insertBills(d.bills.map { b -> b.copy(accountId = b.accountId?.takeIf { it in valid }, categoryId = b.categoryId?.takeIf { it in cats }) })
                val ids = d.bills.map { it.id }.toSet()
                billDao.insertPayments(d.billPayments.orEmpty().filter { it.billId in ids })
            } else {
                for (b in billDao.all()) {
                    val acc = b.accountId?.let { oldAccounts[it] }?.let { old -> d.accounts.firstOrNull { it.uuid == old.uuid } ?: d.accounts.firstOrNull { it.name == old.name } }
                    val cat = b.categoryId?.let { oldCats[it] }?.let { old -> d.categories.firstOrNull { it.uuid == old.uuid } ?: d.categories.firstOrNull { it.type == old.type && it.nameAr == old.nameAr } }
                    billDao.update(b.copy(accountId = acc?.id, categoryId = cat?.id))
                }
            }
            val goalDao = repo.database.goalDao()
            val debtDao = repo.database.debtDao()
            goalDao.clearContributions(); goalDao.clearGoals(); debtDao.clearSettlements(); debtDao.clearDebts()
            val txnIds = d.transactions.map { it.id }.toSet()
            goalDao.insertGoals(d.goals.map { it.copy(accountId = it.accountId?.takeIf { a -> a in valid }) })
            val goalIds = d.goals.map { it.id }.toSet()
            goalDao.insertContributions(d.goalContributions.filter { it.goalId in goalIds })
            debtDao.insertDebts(d.debts.map { it.copy(splitTxnId = it.splitTxnId?.takeIf { t -> t in txnIds }) })
            val debtIds = d.debts.map { it.id }.toSet()
            debtDao.insertSettlements(
                d.debtSettlements
                    .filter { it.debtId in debtIds }
                    .map { it.copy(txnId = it.txnId?.takeIf { t -> t in txnIds }) }
            )
            dao.insertTags(d.tags)
            val tagIds = d.tags.map { it.id }.toSet()
            dao.insertTxnTags(d.txnTags.filter { it.txnId in txnIds && it.tagId in tagIds })
        }
        if (d.warranties != null) {
            // images first (files), then rows; files no row references are pruned
            d.warrantyImages?.forEach { (n, b) -> images?.write(n, b) }
            repo.inTransaction { repo.warrantyDao.clear(); repo.warrantyDao.insertAll(d.warranties) }
            images?.prune(d.warranties.flatMap { it.imageList }.toSet())
        }
        // receipts: files from the backup, then drop photos of transactions that are no longer there (older files keep matching ones)
        d.receipts?.forEach { (n, b) -> receipts?.write(n, b) }
        receipts?.prune(d.transactions.map { receiptName(it.uuid) }.toSet())
        d.settings?.let { s -> settings.update { s } }
        repo.ensureDefaults()
        repo.notifyBulkChange()
    }

    suspend fun encodeCurrent(): Pair<String, BackupData> { val d = snapshot(); return BackupCodec.encode(d) to d }

    companion object {
        const val KEEP = 10
        const val MAX_BACKUP_BYTES = 100 * 1024 * 1024
        const val MIME = "application/json"
        private val NAME_FMT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.US)
        val NAME_RE = Regex("^masarifi-backup-\\d{8}-\\d{4,6}.*\\.json$")

        fun fileName(now: LocalDateTime = LocalDateTime.now()) = "masarifi-backup-${now.format(NAME_FMT)}.json"

        /** Given backup file names in a folder, returns those to delete so only the newest [keep] remain. */
        fun selectForPruning(names: List<String>, keep: Int = KEEP): List<String> =
            names.filter { NAME_RE.matches(it) }.sortedDescending().drop(keep)

        fun writeTo(cr: ContentResolver, uri: Uri, json: String) {
            val out = runCatching { cr.openOutputStream(uri, "wt") }.getOrNull() ?: cr.openOutputStream(uri, "w")
            ?: throw java.io.IOException("Cannot open output")
            out.use { it.write(json.toByteArray(Charsets.UTF_8)); it.flush() }
        }

        fun readFrom(cr: ContentResolver, uri: Uri, maxBytes: Int = MAX_BACKUP_BYTES): String {
            val bytes = (cr.openInputStream(uri) ?: throw java.io.IOException("Cannot open input"))
                .use { readLimited(it, maxBytes) } ?: throw java.io.IOException("File too large")
            return String(bytes, Charsets.UTF_8)
        }

        /** Reads at most [maxBytes] from [input]; returns null as soon as the cap is crossed, so a huge file is never loaded whole. */
        fun readLimited(input: InputStream, maxBytes: Int): ByteArray? {
            if (maxBytes <= 0) return null
            val out = ByteArrayOutputStream(minOf(maxBytes, 64 * 1024))
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                if (read > maxBytes - total) return null
                total += read
                out.write(buffer, 0, read)
            }
            return out.toByteArray()
        }

        /** Creates a new backup file in the SAF tree folder and prunes old ones. Returns the file name. */
        fun writeToFolder(cr: ContentResolver, tree: Uri, json: String, now: LocalDateTime = LocalDateTime.now()): String {
            val docId = DocumentsContract.getTreeDocumentId(tree)
            val parent = DocumentsContract.buildDocumentUriUsingTree(tree, docId)
            val name = fileName(now)
            val doc = DocumentsContract.createDocument(cr, parent, MIME, name) ?: throw java.io.IOException("Provider refused to create a file")
            try {
                writeTo(cr, doc, json)
            } catch (e: Exception) {
                runCatching { DocumentsContract.deleteDocument(cr, doc) }
                throw e
            }
            runCatching { prune(cr, tree) }
            return name
        }

        fun prune(cr: ContentResolver, tree: Uri, keep: Int = KEEP): Int {
            val docId = DocumentsContract.getTreeDocumentId(tree)
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId)
            val byName = HashMap<String, String>()
            cr.query(children, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c ->
                while (c.moveToNext()) { val id = c.getString(0); val n = c.getString(1); if (id != null && n != null) byName[n] = id }
            }
            var deleted = 0
            for (n in selectForPruning(byName.keys.toList(), keep)) {
                val id = byName[n] ?: continue
                if (runCatching { DocumentsContract.deleteDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, id)) }.getOrDefault(false)) deleted++
            }
            return deleted
        }

        fun displayName(cr: ContentResolver, uri: Uri): String? = runCatching {
            cr.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull()

        fun folderLabel(cr: ContentResolver, tree: Uri): String {
            val name = runCatching {
                val doc = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
                cr.query(doc, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            }.getOrNull() ?: tree.lastPathSegment ?: "?"
            val provider = when {
                tree.authority?.contains("google.android.apps.docs") == true -> "Google Drive"
                tree.authority == "com.android.externalstorage.documents" -> "Storage"
                else -> null
            }
            return if (provider != null) "$provider › $name" else name
        }
    }
}
