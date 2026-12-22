package com.midroid.masarifi.data.backup

import com.midroid.masarifi.data.Account
import com.midroid.masarifi.data.AppSettings
import com.midroid.masarifi.data.Budget
import com.midroid.masarifi.data.CardMapping
import com.midroid.masarifi.data.Category
import com.midroid.masarifi.data.Debt
import com.midroid.masarifi.data.DebtSettlement
import com.midroid.masarifi.data.GoalContribution
import com.midroid.masarifi.data.GoalsJson
import com.midroid.masarifi.data.MerchantRule
import com.midroid.masarifi.data.Recurring
import com.midroid.masarifi.data.SavingsGoal
import com.midroid.masarifi.data.SmsLog
import com.midroid.masarifi.data.SmsLink
import com.midroid.masarifi.data.DupDismissed
import com.midroid.masarifi.data.InstallmentPlan
import com.midroid.masarifi.data.Jamaiya
import com.midroid.masarifi.data.Tag
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.TxnTag
import com.midroid.masarifi.data.newUuid
import org.json.JSONArray
import org.json.JSONObject

/** Complete snapshot of the app's data. */
data class BackupData(
    val schemaVersion: Int = BackupCodec.SCHEMA_VERSION,
    val createdAt: Long,
    val appVersion: String,
    val settings: AppSettings?,
    val accounts: List<Account>,
    val categories: List<Category>,
    val transactions: List<Txn>,
    val recurring: List<Recurring>,
    val budgets: List<Budget>,
    val merchantRules: List<MerchantRule>,
    val smsLog: List<SmsLog>,
    val smsLinks: List<SmsLink> = emptyList(),
    val dupDismissed: List<DupDismissed> = emptyList(),
    /** Card / account digits → account (v4, app 1.7.1); null for older files (the device keeps and re-maps its own). */
    val cardMappings: List<CardMapping>? = null,
    /** Bills + payment history (optional arrays, app 2.1.0); null for older files (restore then keeps the device's bills). */
    val bills: List<com.midroid.masarifi.bills.Bill>? = null,
    val billPayments: List<com.midroid.masarifi.bills.BillPayment>? = null,
    /** Warranties (optional array, app 2.5.0); null for older files (restore then keeps the device's warranties). */
    val warranties: List<com.midroid.masarifi.warranty.Warranty>? = null,
    /** Invoice photos of [warranties]: file name → JPEG bytes (base64 in the file). */
    val warrantyImages: Map<String, ByteArray>? = null,
    /** Receipt photos (app 2.9.0, optional object): file name "<txn uuid>.jpg" → JPEG bytes (base64 in the file); null for older files. */
    val receipts: Map<String, ByteArray>? = null,
    /** Savings goals + contributions, debts + settlements (optional arrays, app 2.7.0, still schema 4). Older files have none: restored as empty. */
    val goals: List<SavingsGoal> = emptyList(),
    val goalContributions: List<GoalContribution> = emptyList(),
    val debts: List<Debt> = emptyList(),
    val debtSettlements: List<DebtSettlement> = emptyList(),
    /** Trip budget envelopes (optional array, app 3.0). Older files have none: restored as empty. */
    val trips: List<com.midroid.masarifi.data.Trip> = emptyList(),
    /** Installment plans + جمعية circles (optional arrays, app 3.0). Older files have none: restored as empty. */
    val installmentPlans: List<InstallmentPlan> = emptyList(),
    val jamaiya: List<Jamaiya> = emptyList(),
    /** User tags + transaction↔tag links (optional arrays, app 3.3.0). Older files have none: restored as empty. */
    val tags: List<Tag> = emptyList(),
    val txnTags: List<TxnTag> = emptyList(),
)

class BackupFormatException(val code: String, msg: String) : Exception(msg)

/**
 * Versioned JSON backup format:
 * { "format": "masarifi-backup", "schemaVersion": 1, "createdAt": millis, "appVersion": "...",
 *   "settings": {...}, "accounts": [...], "categories": [...], "transactions": [...], "recurring": [...],
 *   "budgets": [...], "merchantRules": [...], "smsLog": [...] }
 * v2 (app 1.2.0) adds transactions[].smsLinked / possibleDupOf, "smsLinks" and "dupDismissed", plus settings.dupWindowHours.
 * v3 (app 1.3.0) adds uuid + updatedAt to accounts, categories, transactions, recurring and smsLinks, and budgets[].updatedAt
 * (needed so a restored device keeps the same identities for merge sync). Older files get fresh uuids.
 * v4 (app 1.7.1) adds "cardMappings" (SMS card/account digits → account); old files get the stable ids a device derives itself.
 * App 2.1.0 adds the optional arrays "bills" and "billPayments" (still schema 4: purely additive, so 2.0.0 can still read
 * the file and ignores them; files without them restore as before and keep the device's bills).
 * App 2.5.0 adds the optional "warranties" array and "warrantyImages" (invoice photos, base64 JPEG), same additive rule.
 * App 2.9.0 adds transactions[].splitGroup and the optional "receipts" object (file name → base64 JPEG), same additive rule.
 * App 2.7.0 adds the optional arrays "goals", "goalContributions", "debts" and "debtSettlements" (additive, schema stays 4; written only when non-empty, missing = empty).
 * Readers ignore unknown fields; older schema versions are upgraded in [decode] (missing fields get defaults).
 */
object BackupCodec {
    const val FORMAT = "masarifi-backup"
    const val SCHEMA_VERSION = 4

    fun encode(d: BackupData): String {
        val o = JSONObject()
        o.put("format", FORMAT)
        o.put("schemaVersion", SCHEMA_VERSION)
        o.put("createdAt", d.createdAt)
        o.put("appVersion", d.appVersion)
        d.settings?.let { s ->
            o.put("settings", JSONObject().apply {
                put("currency", s.currency); put("language", s.language); put("theme", s.theme)
                put("smsEnabled", s.smsEnabled); put("smsNotify", s.smsNotify); put("smsAcceptUnknown", s.smsAcceptUnknown)
                put("extraSenders", s.extraSenders); put("budgetAlerts", s.budgetAlerts); put("spikeAlerts", s.spikeAlerts)
                put("weekStartsSaturday", s.weekStartsSaturday)
                put("dupWindowHours", s.dupWindowHours)
                if (s.carryOver) put("carryOver", true)
                if (s.financialMonthStartDay != 1) put("financialMonthStartDay", s.financialMonthStartDay)
            })
        }
        o.put("accounts", JSONArray().apply {
            d.accounts.forEach { a ->
                put(JSONObject().put("id", a.id).put("name", a.name).put("groupType", a.groupType).put("initialBalance", a.initialBalance)
                    .putOpt("cardLast4", a.cardLast4).put("includeInTotal", a.includeInTotal).put("sortOrder", a.sortOrder)
                    .apply {
                        if (a.hidden) put("hidden", true)
                        if (a.statementDay != 0) put("statementDay", a.statementDay)
                        if (a.dueDay != 0) put("dueDay", a.dueDay)
                    }.putOpt("deletedAt", a.deletedAt).sync(a.uuid, a.updatedAt))
            }
        })
        o.put("categories", JSONArray().apply {
            d.categories.forEach { c ->
                put(JSONObject().put("id", c.id).put("type", c.type).put("nameAr", c.nameAr).put("nameEn", c.nameEn).put("emoji", c.emoji)
                    .putOpt("key", c.key).put("sortOrder", c.sortOrder).putOpt("parentId", c.parentId).sync(c.uuid, c.updatedAt))
            }
        })
        o.put("transactions", JSONArray().apply {
            d.transactions.forEach { t ->
                put(JSONObject().put("id", t.id).put("type", t.type).put("amount", t.amount).put("accountId", t.accountId)
                    .putOpt("toAccountId", t.toAccountId).putOpt("categoryId", t.categoryId).put("note", t.note).put("description", t.description)
                    .put("dateTime", t.dateTime).put("isAuto", t.isAuto).putOpt("smsHash", t.smsHash).putOpt("merchant", t.merchant)
                    .putOpt("recurringId", t.recurringId).put("createdAt", t.createdAt)
                    .put("smsLinked", t.smsLinked).putOpt("possibleDupOf", t.possibleDupOf).putOpt("splitGroup", t.splitGroup)
                    .putOpt("tripId", t.tripId).sync(t.uuid, t.updatedAt))
            }
        })
        o.put("recurring", JSONArray().apply {
            d.recurring.forEach { r ->
                put(JSONObject().put("id", r.id).put("type", r.type).put("amount", r.amount).put("accountId", r.accountId)
                    .putOpt("toAccountId", r.toAccountId).putOpt("categoryId", r.categoryId).put("note", r.note)
                    .put("frequency", r.frequency).put("nextDate", r.nextDate).put("active", r.active).put("frozen", r.frozen).sync(r.uuid, r.updatedAt))
            }
        })
        o.put("budgets", JSONArray().apply { d.budgets.forEach { put(JSONObject().put("categoryId", it.categoryId).put("amount", it.amount).put("updatedAt", it.updatedAt)) } })
        o.put("merchantRules", JSONArray().apply {
            d.merchantRules.forEach { put(JSONObject().put("merchantKey", it.merchantKey).put("categoryId", it.categoryId).put("updatedAt", it.updatedAt)) }
        })
        o.put("smsLog", JSONArray().apply {
            d.smsLog.forEach {
                put(JSONObject().put("hash", it.hash).put("sender", it.sender).put("receivedAt", it.receivedAt).put("status", it.status).putOpt("txnId", it.txnId))
            }
        })
        o.put("smsLinks", JSONArray().apply {
            d.smsLinks.forEach { l ->
                put(JSONObject().put("id", l.id).put("txnId", l.txnId).put("smsHash", l.smsHash).put("sender", l.sender).put("type", l.type)
                    .put("amount", l.amount).put("accountId", l.accountId).putOpt("categoryId", l.categoryId).put("note", l.note)
                    .put("description", l.description).put("dateTime", l.dateTime).putOpt("merchant", l.merchant).putOpt("cardLast4", l.cardLast4)
                    .putOpt("prevMerchant", l.prevMerchant).put("createdAt", l.createdAt).sync(l.uuid, l.updatedAt))
            }
        })
        d.cardMappings?.let { l ->
            o.put("cardMappings", JSONArray().apply {
                l.forEach { m -> put(JSONObject().put("id", m.id).putOpt("bankId", m.bankId).put("last4", m.last4).putOpt("accountId", m.accountId)
                    .put("label", m.label).put("source", m.source).put("createdAt", m.createdAt)) }
            })
        }
        o.put("dupDismissed", JSONArray().apply { d.dupDismissed.forEach { put(JSONObject().put("pairKey", it.pairKey).put("createdAt", it.createdAt)) } })
        d.bills?.let { l -> o.put("bills", JSONArray().apply { l.forEach { put(com.midroid.masarifi.bills.BillsJson.bill(it)) } }) }
        d.billPayments?.let { l -> o.put("billPayments", JSONArray().apply { l.forEach { put(com.midroid.masarifi.bills.BillsJson.payment(it)) } }) }
        d.warranties?.let { l -> o.put("warranties", JSONArray().apply { l.forEach { put(com.midroid.masarifi.warranty.WarrantyJson.encode(it)) } }) }
        d.receipts?.takeIf { it.isNotEmpty() }?.let { m -> o.put("receipts", JSONObject().apply { m.forEach { (k, v) -> put(k, android.util.Base64.encodeToString(v, android.util.Base64.NO_WRAP)) } }) }
        d.warrantyImages?.let { m -> o.put("warrantyImages", JSONObject().apply { m.forEach { (k, v) -> put(k, android.util.Base64.encodeToString(v, android.util.Base64.NO_WRAP)) } }) }
        if (d.goals.isNotEmpty()) o.put("goals", JSONArray().apply { d.goals.forEach { put(GoalsJson.goal(it)) } })
        if (d.goalContributions.isNotEmpty()) o.put("goalContributions", JSONArray().apply { d.goalContributions.forEach { put(GoalsJson.contribution(it)) } })
        if (d.debts.isNotEmpty()) o.put("debts", JSONArray().apply { d.debts.forEach { put(GoalsJson.debt(it)) } })
        if (d.debtSettlements.isNotEmpty()) o.put("debtSettlements", JSONArray().apply { d.debtSettlements.forEach { put(GoalsJson.settlement(it)) } })
        if (d.trips.isNotEmpty()) o.put("trips", JSONArray().apply {
            d.trips.forEach { t -> put(JSONObject().put("id", t.id).put("name", t.name).put("budget", t.budget).put("createdAt", t.createdAt)) }
        })
        if (d.installmentPlans.isNotEmpty()) o.put("installmentPlans", JSONArray().apply {
            d.installmentPlans.forEach { p -> put(JSONObject().put("id", p.id).put("name", p.name).put("total", p.total)
                .put("monthlyAmount", p.monthlyAmount).put("months", p.months).put("startDate", p.startDate)
                .putOpt("accountId", p.accountId).putOpt("categoryId", p.categoryId).put("paidCount", p.paidCount).put("createdAt", p.createdAt)) }
        })
        if (d.jamaiya.isNotEmpty()) o.put("jamaiya", JSONArray().apply {
            d.jamaiya.forEach { j -> put(JSONObject().put("id", j.id).put("name", j.name).put("monthlyAmount", j.monthlyAmount)
                .put("memberCount", j.memberCount).put("userTurn", j.userTurn).put("startYearMonth", j.startYearMonth)
                .put("paidMonths", j.paidMonths).put("createdAt", j.createdAt)) }
        })
        if (d.tags.isNotEmpty()) o.put("tags", JSONArray().apply {
            d.tags.forEach { t -> put(JSONObject().put("id", t.id).put("name", t.name).putOpt("color", t.color).sync(t.uuid, t.updatedAt)) }
        })
        if (d.txnTags.isNotEmpty()) o.put("txnTags", JSONArray().apply {
            d.txnTags.forEach { l -> put(JSONObject().put("txnId", l.txnId).put("tagId", l.tagId)) }
        })
        return o.toString()
    }

    private fun JSONObject.sync(uuid: String, updatedAt: Long): JSONObject = put("uuid", uuid).put("updatedAt", updatedAt)
    private fun JSONObject.uuid(): String = optString("uuid").ifEmpty { newUuid() }

    /**
     * Ids for rows of backups made before 1.3.0 (no uuid): the same stable ids a device derives itself (default
     * categories "cat-<key>", the cash account, name-based ids for other categories / accounts), so restoring an old
     * file does not give known categories new identities (which used to orphan category links on synced phones).
     */
    private fun JSONObject.catUuid(): String = optString("uuid").ifEmpty {
        optStringOrNull("key")?.let { com.midroid.masarifi.data.Defaults.categoryUuid(it) }
            ?: com.midroid.masarifi.data.Defaults.namedUuid("cat-auto-${optInt("type")}-", optString("nameAr").ifBlank { optString("nameEn") })
    }
    private fun JSONObject.accUuid(): String = optString("uuid").ifEmpty {
        val name = optString("name")
        if (optInt("groupType") == 0 && (name == "نقد" || name == "Cash")) com.midroid.masarifi.data.Defaults.CASH_ACCOUNT_UUID
        else com.midroid.masarifi.data.Defaults.namedUuid("acc-auto-", name)
    }

    private fun JSONObject.optLongOrNull(k: String): Long? = if (has(k) && !isNull(k)) getLong(k) else null
    private fun JSONObject.optStringOrNull(k: String): String? = if (has(k) && !isNull(k)) getString(k) else null
    private inline fun <T> JSONObject.list(k: String, f: (JSONObject) -> T): List<T> {
        val a = optJSONArray(k) ?: return emptyList()
        return (0 until a.length()).map { f(a.getJSONObject(it)) }
    }

    fun decode(text: String): BackupData {
        val o = try { JSONObject(text.removePrefix("\uFEFF")) } catch (e: Exception) { throw BackupFormatException("not_json", "Not a backup file") }
        if (o.optString("format") != FORMAT) throw BackupFormatException("not_backup", "Not a Masarifi backup")
        val v = o.optInt("schemaVersion", 0)
        if (v < 1) throw BackupFormatException("not_backup", "Missing schema version")
        if (v > SCHEMA_VERSION) throw BackupFormatException("newer", "Backup made by a newer app version (schema $v)")
        val def = AppSettings()
        val settings = o.optJSONObject("settings")?.let { s ->
            AppSettings(
                currency = s.optString("currency", def.currency), language = s.optString("language", def.language), theme = s.optString("theme", def.theme),
                smsEnabled = s.optBoolean("smsEnabled", def.smsEnabled), smsNotify = s.optBoolean("smsNotify", def.smsNotify),
                smsAcceptUnknown = s.optBoolean("smsAcceptUnknown", def.smsAcceptUnknown), extraSenders = s.optString("extraSenders", def.extraSenders),
                budgetAlerts = s.optBoolean("budgetAlerts", def.budgetAlerts), spikeAlerts = s.optBoolean("spikeAlerts", def.spikeAlerts),
                weekStartsSaturday = s.optBoolean("weekStartsSaturday", def.weekStartsSaturday),
                dupWindowHours = s.optInt("dupWindowHours", def.dupWindowHours),
                carryOver = s.optBoolean("carryOver", def.carryOver),
                financialMonthStartDay = com.midroid.masarifi.data.FinancialMonth.normalize(s.optInt("financialMonthStartDay", def.financialMonthStartDay)),
            )
        }
        return BackupData(
            schemaVersion = v,
            createdAt = o.optLong("createdAt", 0),
            appVersion = o.optString("appVersion", ""),
            settings = settings,
            accounts = o.list("accounts") { a ->
                Account(a.getLong("id"), a.getString("name"), a.optInt("groupType"), a.optLong("initialBalance"), a.optStringOrNull("cardLast4"),
                    a.optBoolean("includeInTotal", true), a.optInt("sortOrder"), a.accUuid(), a.optLong("updatedAt"),
                    a.optBoolean("hidden", false), a.optLongOrNull("deletedAt"), a.optInt("statementDay"), a.optInt("dueDay"))
            },
            categories = o.list("categories") { c ->
                Category(c.getLong("id"), c.getInt("type"), c.optString("nameAr"), c.optString("nameEn"), c.optString("emoji", "📦"), c.optStringOrNull("key"), c.optInt("sortOrder"), c.catUuid(), c.optLong("updatedAt"), if (c.has("parentId") && !c.isNull("parentId")) c.getLong("parentId") else null)
            },
            transactions = o.list("transactions") { t ->
                Txn(
                    id = t.getLong("id"), type = t.getInt("type"), amount = t.getLong("amount"), accountId = t.getLong("accountId"),
                    toAccountId = t.optLongOrNull("toAccountId"), categoryId = t.optLongOrNull("categoryId"), note = t.optString("note"),
                    description = t.optString("description"), dateTime = t.getLong("dateTime"), isAuto = t.optBoolean("isAuto"),
                    smsHash = t.optStringOrNull("smsHash"), merchant = t.optStringOrNull("merchant"), recurringId = t.optLongOrNull("recurringId"),
                    createdAt = t.optLong("createdAt", t.getLong("dateTime")),
                    smsLinked = t.optBoolean("smsLinked", false), possibleDupOf = t.optStringOrNull("possibleDupOf"),
                    uuid = t.uuid(), updatedAt = t.optLong("updatedAt", t.optLong("createdAt", 0)), splitGroup = t.optStringOrNull("splitGroup"),
                    tripId = t.optLongOrNull("tripId"),
                )
            },
            recurring = o.list("recurring") { r ->
                Recurring(r.getLong("id"), r.getInt("type"), r.getLong("amount"), r.getLong("accountId"), r.optLongOrNull("toAccountId"),
                    r.optLongOrNull("categoryId"), r.optString("note"), r.getInt("frequency"), r.getLong("nextDate"), r.optBoolean("active", true), r.uuid(), r.optLong("updatedAt"), r.optBoolean("frozen", false))
            },
            budgets = o.list("budgets") { Budget(it.getLong("categoryId"), it.getLong("amount"), it.optLong("updatedAt")) },
            merchantRules = o.list("merchantRules") { MerchantRule(it.getString("merchantKey"), it.getLong("categoryId"), it.optLong("updatedAt")) },
            smsLog = o.list("smsLog") { SmsLog(it.getString("hash"), it.optString("sender"), it.optLong("receivedAt"), it.optInt("status"), it.optLongOrNull("txnId")) },
            smsLinks = o.list("smsLinks") { l ->
                SmsLink(l.getLong("id"), l.getLong("txnId"), l.getString("smsHash"), l.optString("sender"), l.getInt("type"), l.getLong("amount"),
                    l.getLong("accountId"), l.optLongOrNull("categoryId"), l.optString("note"), l.optString("description"), l.getLong("dateTime"),
                    l.optStringOrNull("merchant"), l.optStringOrNull("cardLast4"), l.optStringOrNull("prevMerchant"), l.optLong("createdAt"), l.uuid(), l.optLong("updatedAt", l.optLong("createdAt")))
            },
            dupDismissed = o.list("dupDismissed") { DupDismissed(it.getString("pairKey"), it.optLong("createdAt")) },
            cardMappings = if (o.has("cardMappings")) o.list("cardMappings") { m ->
                CardMapping(m.optLong("id"), m.optStringOrNull("bankId"), m.getString("last4"), m.optLongOrNull("accountId"), m.optString("label"), m.optInt("source"), m.optLong("createdAt"))
            } else null,
            bills = com.midroid.masarifi.bills.BillsJson.bills(o.optJSONArray("bills")),
            billPayments = com.midroid.masarifi.bills.BillsJson.payments(o.optJSONArray("billPayments")) ?: if (o.has("bills")) emptyList() else null,
            warranties = o.optJSONArray("warranties")?.let { a -> (0 until a.length()).map { com.midroid.masarifi.warranty.WarrantyJson.decode(a.getJSONObject(it)) } },
            receipts = o.optJSONObject("receipts")?.let { m -> m.keys().asSequence().associateWith { k -> android.util.Base64.decode(m.getString(k), android.util.Base64.DEFAULT) } },
            warrantyImages = o.optJSONObject("warrantyImages")?.let { m -> m.keys().asSequence().associateWith { k -> android.util.Base64.decode(m.getString(k), android.util.Base64.DEFAULT) } },
            goals = GoalsJson.goals(o.optJSONArray("goals")),
            goalContributions = GoalsJson.contributions(o.optJSONArray("goalContributions")),
            debts = GoalsJson.debts(o.optJSONArray("debts")),
            debtSettlements = GoalsJson.settlements(o.optJSONArray("debtSettlements")),
            trips = o.list("trips") { t ->
                com.midroid.masarifi.data.Trip(t.getLong("id"), t.getString("name"), t.getLong("budget"), t.optLong("createdAt"))
            },
            installmentPlans = o.list("installmentPlans") { p ->
                InstallmentPlan(p.getLong("id"), p.getString("name"), p.getLong("total"), p.getLong("monthlyAmount"), p.getInt("months"),
                    p.getLong("startDate"), p.optLongOrNull("accountId"), p.optLongOrNull("categoryId"), p.optInt("paidCount"), p.optLong("createdAt"))
            },
            jamaiya = o.list("jamaiya") { j ->
                Jamaiya(j.getLong("id"), j.getString("name"), j.getLong("monthlyAmount"), j.getInt("memberCount"), j.getInt("userTurn"),
                    j.getInt("startYearMonth"), j.optString("paidMonths"), j.optLong("createdAt"))
            },
            tags = o.list("tags") { t ->
                Tag(t.getLong("id"), t.getString("name"), t.optStringOrNull("color"), t.uuid(), t.optLong("updatedAt"))
            },
            txnTags = o.list("txnTags") { l -> TxnTag(l.getLong("txnId"), l.getLong("tagId")) },
        ).let { d ->
            // stable ids derived from names can collide (two rows with one name): later rows get a fresh id
            fun <T> uniq(l: List<T>, u: (T) -> String, set: (T, String) -> T): List<T> { val seen = HashSet<String>(); return l.map { if (seen.add(u(it))) it else set(it, newUuid()) } }
            d.copy(accounts = uniq(d.accounts, { it.uuid }) { a, n -> a.copy(uuid = n) }, categories = uniq(d.categories, { it.uuid }) { c, n -> c.copy(uuid = n) })
        }
    }
}
