package com.midroid.masarifi.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object TxnType {
    const val INCOME = 0
    const val EXPENSE = 1
    const val TRANSFER = 2
}

object AccountGroup {
    const val CASH = 0
    const val BANK = 1
    const val CARD = 2
    const val SAVINGS = 3
    const val OTHER = 4
    const val INVESTMENT = 5
    const val LOAN = 6 /* loan or credit line: always a liability */
    val all = listOf(CASH, BANK, CARD, SAVINGS, INVESTMENT, LOAN, OTHER)
}

object Repeat {
    const val NONE = 0
    const val DAILY = 1
    const val WEEKLY = 2
    const val MONTHLY = 3
    const val YEARLY = 4
    val all = listOf(NONE, DAILY, WEEKLY, MONTHLY, YEARLY)
}

/** Amounts are stored as Long in thousandths of the currency unit (e.g. 4.300 OMR = 4300). */
@Entity(
    tableName = "transactions",
    indices = [Index("dateTime"), Index("accountId"), Index("categoryId"), Index("tripId"), Index(value = ["smsHash"], unique = true), Index(value = ["uuid"], unique = true)],
)
data class Txn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: Int,
    val amount: Long,
    val accountId: Long,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val note: String = "",
    val description: String = "",
    val dateTime: Long,
    val isAuto: Boolean = false,
    val smsHash: String? = null,
    val merchant: String? = null,
    val recurringId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    /** True when a bank SMS was linked to this (manual/imported) transaction instead of creating a new one (see [SmsLink]). */
    @ColumnInfo(defaultValue = "0") val smsLinked: Boolean = false,
    /** Comma-separated ids of transactions this one may duplicate (set when an SMS matched ambiguously). */
    val possibleDupOf: String? = null,
    /** Stable cross-device id used by merge sync (assigned to existing rows by MIGRATION_2_3). */
    @ColumnInfo(defaultValue = "") val uuid: String = newUuid(),
    /** Last modification time (millis). Also bumped automatically by a DB trigger on every UPDATE (see [SyncSchema]). */
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
    /** Shared id of the parts of one purchase split across categories (2.9.0); null = not split. Each part is a normal row. */
    @ColumnInfo(defaultValue = "NULL") val splitGroup: String? = null,
    /** Optional trip budget envelope (3.0); null = not linked to a trip. */
    @ColumnInfo(defaultValue = "NULL") val tripId: Long? = null,
    /** Account currency when the transaction was recorded in a foreign currency; "" = base currency. */
    @ColumnInfo(defaultValue = "") val origCurrency: String = "",
    /** Original amount in [origCurrency] (thousandths of that currency); 0 = not a foreign-currency transaction. */
    @ColumnInfo(defaultValue = "0") val origAmount: Long = 0,
    /** User-entered conversion rate (1 foreign = fxRate base) used to store [amount]; 0 = not a foreign-currency transaction. */
    @ColumnInfo(defaultValue = "0") val fxRate: Double = 0.0,
)

/**
 * A bank SMS that was attached to an existing transaction instead of creating its own row.
 * Keeps everything needed to undo ("split") it back into a separate transaction.
 */
@Entity(tableName = "sms_links", indices = [Index("txnId"), Index(value = ["smsHash"], unique = true), Index(value = ["uuid"], unique = true)])
data class SmsLink(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val txnId: Long,
    val smsHash: String,
    val sender: String = "",
    val type: Int,
    val amount: Long,
    val accountId: Long,
    val categoryId: Long? = null,
    val note: String = "",
    val description: String = "",
    val dateTime: Long,
    val merchant: String? = null,
    val cardLast4: String? = null,
    /** The linked transaction's merchant before linking (restored on split). */
    val prevMerchant: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    /** Stable cross-device id used by merge sync (assigned to existing rows by MIGRATION_2_3). */
    @ColumnInfo(defaultValue = "") val uuid: String = newUuid(),
    /** Last modification time (millis). Also bumped automatically by a DB trigger on every UPDATE (see [SyncSchema]). */
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
)

/** A pair of transactions the user marked as "not a duplicate" (key = "minId-maxId"). */
@Entity(tableName = "dup_dismissed")
data class DupDismissed(
    @PrimaryKey val pairKey: String,
    val createdAt: Long = System.currentTimeMillis(),
) {
    companion object {
        fun key(a: Long, b: Long) = if (a < b) "$a-$b" else "$b-$a"
    }
}

@Entity(tableName = "accounts", indices = [Index(value = ["uuid"], unique = true)])
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val groupType: Int = AccountGroup.CASH,
    val initialBalance: Long = 0,
    val cardLast4: String? = null,
    val includeInTotal: Boolean = true,
    val sortOrder: Int = 0,
    /** Stable cross-device id used by merge sync (assigned to existing rows by MIGRATION_2_3). */
    @ColumnInfo(defaultValue = "") val uuid: String = newUuid(),
    /** Last modification time (millis). Also bumped automatically by a DB trigger on every UPDATE (see [SyncSchema]). */
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
    /** Hidden from lists and pickers; still counted in totals when [includeInTotal] is true. */
    @ColumnInfo(defaultValue = "0") val hidden: Boolean = false,
    /** Soft-deleted (restorable). Null = active. Past transactions stay attached. */
    @ColumnInfo(defaultValue = "NULL") val deletedAt: Long? = null,
    /** Card/loan statement closing day (1–31, 0 = unset); see [CardCycle]. */
    @ColumnInfo(defaultValue = "0") val statementDay: Int = 0,
    /** Card/loan payment due day (1–31, 0 = unset); see [CardCycle]. */
    @ColumnInfo(defaultValue = "0") val dueDay: Int = 0,
    /** Account currency code; "" = the app's base currency. */
    @ColumnInfo(defaultValue = "") val currency: String = "",
) {
    val isDeleted: Boolean get() = deletedAt != null
}

@Entity(tableName = "categories", indices = [Index(value = ["uuid"], unique = true), Index("parentId")])
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: Int,
    val nameAr: String,
    val nameEn: String,
    val emoji: String,
    /** Stable key for default categories (used by SMS keyword rules); null for user categories. */
    val key: String? = null,
    val sortOrder: Int = 0,
    /** Stable cross-device id used by merge sync (assigned to existing rows by MIGRATION_2_3). */
    @ColumnInfo(defaultValue = "") val uuid: String = newUuid(),
    /** Last modification time (millis). Also bumped automatically by a DB trigger on every UPDATE (see [SyncSchema]). */
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
    /** Parent category id for a subcategory; null = top-level. */
    @ColumnInfo(defaultValue = "NULL") val parentId: Long? = null,
) {
    fun name(arabic: Boolean) = if (arabic) nameAr.ifBlank { nameEn } else nameEn.ifBlank { nameAr }
}

/** Monthly budget. categoryId = 0 means the overall budget. */
@Entity(tableName = "budgets")
data class Budget(
    @PrimaryKey val categoryId: Long,
    val amount: Long,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
)

/** Learned merchant → category mapping from user corrections. */
@Entity(tableName = "merchant_rules")
data class MerchantRule(
    @PrimaryKey val merchantKey: String,
    val categoryId: Long,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "recurring", indices = [Index(value = ["uuid"], unique = true)])
data class Recurring(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: Int,
    val amount: Long,
    val accountId: Long,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val note: String = "",
    val frequency: Int,
    val nextDate: Long,
    val active: Boolean = true,
    /** Stable cross-device id used by merge sync (assigned to existing rows by MIGRATION_2_3). */
    @ColumnInfo(defaultValue = "") val uuid: String = newUuid(),
    /** Last modification time (millis). Also bumped automatically by a DB trigger on every UPDATE (see [SyncSchema]). */
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
    /** Paused (frozen): generation is skipped and [nextDate] stays put, so unfreezing resumes from the same date. */
    @ColumnInfo(defaultValue = "0") val frozen: Boolean = false,
)

/** Every processed SMS (imported or ignored) so it is never processed twice. */
@Entity(tableName = "sms_log")
data class SmsLog(
    @PrimaryKey val hash: String,
    val sender: String,
    val receivedAt: Long,
    val status: Int,
    val txnId: Long? = null,
) {
    companion object {
        const val IMPORTED = 1
        const val IGNORED = 0
    }
}

/**
 * Local record of a deleted synced row (filled by DB triggers, see [SyncSchema]) so the deletion can propagate
 * to other devices as a tombstone. [uuid] is the entity uuid, or "b:<categoryUuid>" for budgets and "m:<merchantKey>" for merchant rules.
 */
@Entity(tableName = "sync_tombstones")
data class SyncTombstone(
    @PrimaryKey val uuid: String,
    val entity: String,
    val deletedAt: Long,
)

fun newUuid(): String = java.util.UUID.randomUUID().toString()

/**
 * Account balance printed in a bank SMS (local only, not synced or backed up). Used to sanity-check the direction of
 * ambiguous messages (see [com.midroid.masarifi.sms.BalanceCheck]) and to show the last known bank balance.
 * [balance] is in thousandths of the currency unit like all amounts.
 */
@Entity(tableName = "sms_balances", indices = [Index(value = ["accountId", "dateTime"])])
data class SmsBalance(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long,
    val dateTime: Long,
    val balance: Long,
    val smsHash: String,
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Local (per-device, never committed to the repo) mapping: bank SMS card/account last-4 digits → account in the app.
 * [bankId] null = any bank. Seeded on upgrade from the device's own data (MIGRATION_4_5 + [Repository.seedCardMappings]),
 * editable in SMS settings. [source]: 0 = user, 1 = seeded on upgrade, 2 = learned automatically from an SMS.
 */
@Entity(tableName = "card_mappings", indices = [Index(value = ["last4"])])
data class CardMapping(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bankId: String? = null,
    val last4: String,
    val accountId: Long? = null,
    val label: String = "",
    val source: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

/** One applied run of the SMS repair tool: [snapshot] (JSON, see RepairSnapshot) restores the previous state (undo). */
@Entity(tableName = "repair_batches")
data class RepairBatch(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val changes: Int,
    val snapshot: String,
    val undone: Boolean = false,
)

/** A user tag for transactions (3.3.0). [name] is unique; [color] is an optional "#RRGGBB" value. Synced by uuid like bills. */
@Entity(tableName = "tags", indices = [Index(value = ["name"], unique = true), Index(value = ["uuid"], unique = true)])
data class Tag(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val color: String? = null,
    /** Stable cross-device id used by merge sync. */
    @ColumnInfo(defaultValue = "") val uuid: String = newUuid(),
    /** Last modification time (millis). Also bumped automatically by a DB trigger on every UPDATE (see [SyncSchema]). */
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * Tag attached to a transaction. The row has no version of its own: the links of a transaction travel with its
 * sync record (see [com.midroid.masarifi.data.sync.SyncService]), and both sides cascade on delete.
 */
@Entity(
    tableName = "txn_tags",
    primaryKeys = ["txnId", "tagId"],
    foreignKeys = [
        ForeignKey(entity = Txn::class, parentColumns = ["id"], childColumns = ["txnId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Tag::class, parentColumns = ["id"], childColumns = ["tagId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("tagId")],
)
data class TxnTag(
    val txnId: Long,
    val tagId: Long,
)
