package com.midroid.masarifi.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TxnDao {
    @Query("SELECT * FROM transactions ORDER BY dateTime DESC, id DESC")
    fun observeAll(): Flow<List<Txn>>

    @Query("SELECT * FROM transactions ORDER BY dateTime ASC, id ASC")
    suspend fun all(): List<Txn>

    @Query("SELECT * FROM transactions WHERE dateTime >= :from AND dateTime < :to ORDER BY dateTime DESC")
    suspend fun between(from: Long, to: Long): List<Txn>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun get(id: Long): Txn?

    @Query("SELECT smsHash FROM transactions WHERE smsHash LIKE :prefix || '%'")
    suspend fun hashesWithPrefix(prefix: String): List<String>

    @Query("SELECT COUNT(*) FROM transactions WHERE smsHash = :hash")
    suspend fun countByHash(hash: String): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE accountId = :accountId OR toAccountId = :accountId")
    suspend fun countForAccount(accountId: Long): Int

    @Query("DELETE FROM transactions WHERE accountId = :accountId OR toAccountId = :accountId")
    suspend fun deleteForAccount(accountId: Long)

    @Query("SELECT id FROM transactions WHERE accountId = :accountId OR toAccountId = :accountId")
    suspend fun idsForAccount(accountId: Long): List<Long>

    @Query("UPDATE transactions SET accountId = :toId WHERE accountId = :fromId")
    suspend fun reassignAccount(fromId: Long, toId: Long)

    @Query("UPDATE transactions SET toAccountId = :toId WHERE toAccountId = :fromId")
    suspend fun reassignToAccount(fromId: Long, toId: Long)

    @Query("UPDATE transactions SET categoryId = NULL WHERE categoryId = :categoryId")
    suspend fun clearCategory(categoryId: Long)

    /** Moves every transaction of [from] to [to] (deleting a subcategory keeps its rows on the parent). */
    @Query("UPDATE transactions SET categoryId = :to WHERE categoryId = :from")
    suspend fun moveCategory(from: Long, to: Long)

    /** Bulk edit: moves the given rows to [categoryId] (the caller filters by type first). */
    @Query("UPDATE transactions SET categoryId = :categoryId WHERE id IN (:ids)")
    suspend fun setCategory(ids: List<Long>, categoryId: Long)

    @Query("SELECT * FROM transactions WHERE smsHash = :hash LIMIT 1")
    suspend fun byHash(hash: String): Txn?

    @Query("SELECT * FROM transactions WHERE smsHash LIKE 'mm:%'")
    suspend fun moneyManagerRows(): List<Txn>

    @Query("UPDATE transactions SET recurringId = NULL WHERE recurringId = :recurringId")
    suspend fun unlinkRecurring(recurringId: Long)

    @Query("SELECT MAX(dateTime) FROM transactions WHERE recurringId = :recurringId")
    suspend fun latestOccurrence(recurringId: Long): Long?

    @Query("SELECT * FROM transactions WHERE id IN (:ids)")
    suspend fun byIds(ids: List<Long>): List<Txn>

    @Query("DELETE FROM transactions WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>): Int

    /** Re-inserts rows with their original ids (undo delete). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun restore(txns: List<Txn>): List<Long>

    @Insert
    suspend fun insert(txn: Txn): Long

    @Insert
    suspend fun insertAll(txns: List<Txn>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(txn: Txn): Long

    @Update
    suspend fun update(txn: Txn)

    @Delete
    suspend fun delete(txn: Txn)
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<Account>>

    @Query("SELECT * FROM accounts ORDER BY sortOrder, id")
    suspend fun all(): List<Account>

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun count(): Int

    @Insert
    suspend fun insert(a: Account): Long

    @Update
    suspend fun update(a: Account)

    @Delete
    suspend fun delete(a: Account)

    @Query("UPDATE accounts SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun setSortOrder(id: Long, sortOrder: Int)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY type, sortOrder, id")
    fun observeAll(): Flow<List<Category>>

    @Query("SELECT * FROM categories ORDER BY type, sortOrder, id")
    suspend fun all(): List<Category>

    @Query("UPDATE categories SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun setSortOrder(id: Long, sortOrder: Int)

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Insert
    suspend fun insert(c: Category): Long

    @Insert
    suspend fun insertAll(c: List<Category>)

    @Update
    suspend fun update(c: Category)

    @Delete
    suspend fun delete(c: Category)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets")
    fun observeAll(): Flow<List<Budget>>

    @Query("SELECT * FROM budgets")
    suspend fun all(): List<Budget>

    @Upsert
    suspend fun upsert(b: Budget)

    @Query("DELETE FROM budgets WHERE categoryId = :categoryId")
    suspend fun delete(categoryId: Long)
}

@Dao
interface MerchantRuleDao {
    @Query("SELECT * FROM merchant_rules WHERE merchantKey = :key")
    suspend fun get(key: String): MerchantRule?

    @Query("SELECT * FROM merchant_rules ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MerchantRule>>

    @Upsert
    suspend fun upsert(r: MerchantRule)

    @Query("SELECT * FROM merchant_rules")
    suspend fun all(): List<MerchantRule>

    @Query("DELETE FROM merchant_rules WHERE merchantKey = :key")
    suspend fun delete(key: String)
}

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurring ORDER BY nextDate")
    fun observeAll(): Flow<List<Recurring>>

    @Query("SELECT * FROM recurring ORDER BY nextDate")
    suspend fun all(): List<Recurring>

    @Query("SELECT * FROM recurring WHERE active = 1 AND nextDate <= :now")
    suspend fun due(now: Long): List<Recurring>

    @Query("SELECT * FROM recurring WHERE id = :id")
    suspend fun get(id: Long): Recurring?

    @Insert
    suspend fun insert(r: Recurring): Long

    @Update
    suspend fun update(r: Recurring)

    @Query("DELETE FROM recurring WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE recurring SET accountId = :toId WHERE accountId = :fromId")
    suspend fun reassignAccount(fromId: Long, toId: Long)

    @Query("UPDATE recurring SET toAccountId = :toId WHERE toAccountId = :fromId")
    suspend fun reassignToAccount(fromId: Long, toId: Long)

    @Query("DELETE FROM recurring WHERE accountId = :accountId OR toAccountId = :accountId")
    suspend fun deleteForAccount(accountId: Long)
}

@Dao
interface SmsLogDao {
    @Query("SELECT COUNT(*) FROM sms_log WHERE hash = :hash")
    suspend fun exists(hash: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(log: SmsLog): Long

    @Query("SELECT COUNT(*) FROM sms_log WHERE status = 1")
    fun observeImportedCount(): Flow<Int>

    @Query("SELECT sender FROM sms_log WHERE txnId = :txnId ORDER BY receivedAt LIMIT 1")
    suspend fun senderFor(txnId: Long): String?

    @Query("SELECT * FROM sms_log WHERE txnId IN (:ids)")
    suspend fun forTxns(ids: List<Long>): List<SmsLog>

    @Query("UPDATE sms_log SET txnId = :txnId WHERE hash = :hash")
    suspend fun setTxn(hash: String, txnId: Long?)
}

@Dao
interface RepairDao {
    @Insert
    suspend fun insert(b: RepairBatch): Long

    @Query("SELECT * FROM repair_batches WHERE undone = 0 ORDER BY id DESC LIMIT 1")
    fun observeLatest(): Flow<RepairBatch?>

    @Query("SELECT * FROM repair_batches WHERE id = :id")
    suspend fun get(id: Long): RepairBatch?

    @Query("UPDATE repair_batches SET undone = 1 WHERE id = :id")
    suspend fun markUndone(id: Long)
}

@Dao
interface DupDao {
    @Query("SELECT * FROM sms_links WHERE txnId = :txnId ORDER BY id DESC")
    suspend fun linksFor(txnId: Long): List<SmsLink>

    @Query("SELECT * FROM sms_links WHERE id = :id")
    suspend fun link(id: Long): SmsLink?

    @Query("SELECT COUNT(*) FROM sms_links WHERE smsHash = :hash")
    suspend fun countLinkHash(hash: String): Int

    @Insert
    suspend fun insertLink(l: SmsLink): Long

    @Query("DELETE FROM sms_links WHERE id = :id")
    suspend fun deleteLink(id: Long)

    @Query("UPDATE sms_links SET txnId = :txnId WHERE id = :id")
    suspend fun setLinkTxn(id: Long, txnId: Long)

    @Query("UPDATE sms_links SET txnId = :keeper WHERE txnId IN (:ids)")
    suspend fun repointLinks(ids: List<Long>, keeper: Long)

    @Query("SELECT pairKey FROM dup_dismissed")
    fun observeDismissed(): Flow<List<String>>

    @Query("SELECT pairKey FROM dup_dismissed")
    suspend fun dismissed(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun dismiss(d: List<DupDismissed>)

    @Query("UPDATE sms_links SET accountId = :toId WHERE accountId = :fromId")
    suspend fun reassignAccount(fromId: Long, toId: Long)

    @Query("DELETE FROM sms_links WHERE txnId IN (:txnIds)")
    suspend fun deleteLinksForTxns(txnIds: List<Long>)
}

@Dao
interface SmsBalanceDao {
    @Insert
    suspend fun insert(b: SmsBalance): Long

    /** Latest balance of [accountId] reported at or before [time]. */
    @Query("SELECT * FROM sms_balances WHERE accountId = :accountId AND dateTime <= :time ORDER BY dateTime DESC, id DESC LIMIT 1")
    suspend fun latestBefore(accountId: Long, time: Long): SmsBalance?

    @Query("SELECT * FROM sms_balances WHERE accountId = :accountId ORDER BY dateTime DESC, id DESC LIMIT 1")
    suspend fun latest(accountId: Long): SmsBalance?

    @Query("SELECT b.* FROM sms_balances b WHERE b.id = (SELECT b2.id FROM sms_balances b2 WHERE b2.accountId = b.accountId ORDER BY b2.dateTime DESC, b2.id DESC LIMIT 1)")
    fun observeLatest(): Flow<List<SmsBalance>>

    @Query("DELETE FROM sms_balances WHERE accountId = :accountId")
    suspend fun deleteForAccount(accountId: Long)

    @Query("UPDATE sms_balances SET accountId = :toId WHERE accountId = :fromId")
    suspend fun reassignAccount(fromId: Long, toId: Long)

    @Query("DELETE FROM sms_balances")
    suspend fun clear()
}

@Dao
interface CardMappingDao {
    @Query("SELECT * FROM card_mappings ORDER BY bankId, last4, id")
    fun observeAll(): Flow<List<CardMapping>>

    @Query("SELECT * FROM card_mappings ORDER BY id")
    suspend fun all(): List<CardMapping>

    /** Best mapping for [last4]: bank-specific first, then "any bank". */
    @Query("SELECT * FROM card_mappings WHERE last4 = :last4 AND (bankId IS NULL OR bankId = :bankId) ORDER BY (bankId IS NULL), id LIMIT 1")
    suspend fun find(last4: String, bankId: String?): CardMapping?

    @Insert
    suspend fun insert(m: CardMapping): Long

    @Update
    suspend fun update(m: CardMapping)

    @Query("DELETE FROM card_mappings WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE card_mappings SET accountId = :toId WHERE accountId = :fromId")
    suspend fun reassignAccount(fromId: Long, toId: Long)

    @Query("DELETE FROM card_mappings WHERE accountId = :accountId")
    suspend fun deleteForAccount(accountId: Long)

    /** SMS-recorded transactions with their sender (seed source for [Repository.seedCardMappings]). */
    @Query("SELECT l.sender AS sender, t.accountId AS accountId, t.description AS body FROM transactions t JOIN sms_log l ON l.txnId = t.id WHERE t.isAuto = 1 ORDER BY t.dateTime")
    suspend fun seedRows(): List<CardSeedRow>
}

data class CardSeedRow(val sender: String, val accountId: Long, val body: String)

/** User tags (3.3.0). Rows are synced by uuid; the DB triggers keep [Tag.updatedAt] current. */
@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE, id")
    fun observeAll(): Flow<List<Tag>>

    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE, id")
    suspend fun all(): List<Tag>

    @Query("SELECT * FROM tags WHERE id = :id")
    suspend fun get(id: Long): Tag?

    @Query("SELECT * FROM tags WHERE uuid = :uuid")
    suspend fun byUuid(uuid: String): Tag?

    @Insert
    suspend fun insert(t: Tag): Long

    @Update
    suspend fun update(t: Tag)

    @Delete
    suspend fun delete(t: Tag)
}

/** Links between transactions and tags. A link has no version of its own: it travels with its transaction's sync record. */
@Dao
interface TxnTagDao {
    @Query("SELECT * FROM txn_tags")
    fun observeAll(): Flow<List<TxnTag>>

    @Query("SELECT * FROM txn_tags")
    suspend fun all(): List<TxnTag>

    @Query("SELECT * FROM txn_tags WHERE txnId = :txnId")
    suspend fun forTxn(txnId: Long): List<TxnTag>

    @Query("SELECT tagId FROM txn_tags WHERE txnId = :txnId ORDER BY tagId")
    suspend fun tagIdsForTxn(txnId: Long): List<Long>

    @Query("SELECT txnId FROM txn_tags WHERE tagId = :tagId")
    suspend fun txnIdsForTag(tagId: Long): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun link(link: TxnTag)

    @Query("DELETE FROM txn_tags WHERE txnId = :txnId AND tagId = :tagId")
    suspend fun unlink(txnId: Long, tagId: Long)

    @Query("DELETE FROM txn_tags WHERE txnId = :txnId")
    suspend fun clearForTxn(txnId: Long)

    @Query("DELETE FROM txn_tags WHERE tagId = :tagId")
    suspend fun clearForTag(tagId: Long)

    /** Marks the transaction as changed so a link edit is part of its next sync record. */
    @Query("UPDATE transactions SET updatedAt = :at WHERE id = :txnId")
    suspend fun touchTxn(txnId: Long, at: Long)

    /** Replaces all tags of one transaction and bumps its version (user edits; sync applies links without this). */
    @Transaction
    suspend fun replaceForTxn(txnId: Long, tagIds: Collection<Long>, at: Long = System.currentTimeMillis()) {
        clearForTxn(txnId)
        tagIds.forEach { link(TxnTag(txnId, it)) }
        touchTxn(txnId, at)
    }
}
