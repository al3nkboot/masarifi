package com.midroid.masarifi.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * A one-tap transaction template («قالب عملية», 3.3.0): name + type (expense/income) + amount
 * (milli units, like all money) + account + category + note. Applying it creates a transaction
 * dated now with the same values.
 *
 * Stored as JSON in the settings preferences (see [SettingsStore.templates]), like the wallet
 * top-up rules. Device-only for now: templates are not part of backup files or device sync, and
 * account/category are local row ids, so [TxnTemplates.apply] re-checks that they still exist.
 */
data class TxnTemplate(
    val id: String = newUuid(),
    val name: String,
    val type: Int,
    val amount: Long,
    val accountId: Long,
    val categoryId: Long? = null,
    val note: String = "",
)

/** Result of turning a template into a transaction: either the row to save, or why nothing was created. */
sealed interface TemplateApply {
    data class Ok(val txn: Txn) : TemplateApply
    data object AccountMissing : TemplateApply
    data object CategoryMissing : TemplateApply
}

object TxnTemplates {
    fun encode(list: List<TxnTemplate>): String = JSONArray().apply {
        list.forEach { t ->
            put(
                JSONObject()
                    .put("id", t.id).put("name", t.name).put("type", t.type)
                    .put("amount", t.amount).put("accountId", t.accountId)
                    .putOpt("categoryId", t.categoryId).put("note", t.note),
            )
        }
    }.toString()

    /** Tolerant decode: blank/garbage input is an empty list, and invalid entries are skipped, never fatal. */
    fun decode(s: String): List<TxnTemplate> {
        if (s.isBlank()) return emptyList()
        val a = runCatching { JSONArray(s) }.getOrNull() ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            val name = o.optString("name").trim()
            val type = o.optInt("type", -1)
            val amount = o.optLong("amount", 0)
            val accountId = o.optLong("accountId", 0)
            if (name.isEmpty() || (type != TxnType.EXPENSE && type != TxnType.INCOME) || amount <= 0 || accountId <= 0) {
                return@mapNotNull null
            }
            TxnTemplate(
                id = o.optString("id").ifBlank { newUuid() },
                name = name,
                type = type,
                amount = amount,
                accountId = accountId,
                categoryId = if (o.has("categoryId") && !o.isNull("categoryId")) o.optLong("categoryId").takeIf { it > 0 } else null,
                note = o.optString("note"),
            )
        }
    }

    /**
     * Builds the transaction for [t] dated [now], after checking the account (and category, when
     * the template has one) still exists. A category of the other type counts as missing.
     */
    fun apply(t: TxnTemplate, now: Long, accounts: List<Account>, categories: List<Category>): TemplateApply {
        if (accounts.none { it.id == t.accountId }) return TemplateApply.AccountMissing
        if (t.categoryId != null && categories.none { it.id == t.categoryId && it.type == t.type }) {
            return TemplateApply.CategoryMissing
        }
        return TemplateApply.Ok(
            Txn(
                type = t.type,
                amount = t.amount,
                accountId = t.accountId,
                categoryId = t.categoryId,
                note = t.note,
                dateTime = now,
            ),
        )
    }
}
