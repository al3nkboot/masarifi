package com.midroid.masarifi.data.backup

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.midroid.masarifi.data.Account
import com.midroid.masarifi.data.Budget
import com.midroid.masarifi.data.Category
import com.midroid.masarifi.data.MerchantRule
import com.midroid.masarifi.data.Recurring
import com.midroid.masarifi.data.SmsLog
import com.midroid.masarifi.data.SmsLink
import com.midroid.masarifi.data.DupDismissed
import com.midroid.masarifi.data.Tag
import com.midroid.masarifi.data.Txn
import com.midroid.masarifi.data.TxnTag

/** Bulk read/replace of every table, used by full backup & restore. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM accounts") suspend fun accounts(): List<Account>
    @Query("SELECT * FROM categories") suspend fun categories(): List<Category>
    @Query("SELECT * FROM transactions") suspend fun transactions(): List<Txn>
    @Query("SELECT * FROM recurring") suspend fun recurring(): List<Recurring>
    @Query("SELECT * FROM budgets") suspend fun budgets(): List<Budget>
    @Query("SELECT * FROM merchant_rules") suspend fun merchantRules(): List<MerchantRule>
    @Query("SELECT * FROM sms_log") suspend fun smsLog(): List<SmsLog>
    @Query("SELECT * FROM trips") suspend fun trips(): List<com.midroid.masarifi.data.Trip>
    @Query("SELECT * FROM installment_plans ORDER BY id") suspend fun installmentPlans(): List<com.midroid.masarifi.data.InstallmentPlan>
    @Query("SELECT * FROM jamaiya ORDER BY id") suspend fun jamaiya(): List<com.midroid.masarifi.data.Jamaiya>
    @Query("SELECT * FROM tags ORDER BY id") suspend fun tags(): List<Tag>
    @Query("SELECT * FROM txn_tags") suspend fun txnTags(): List<TxnTag>

    @Query("SELECT * FROM sms_links") suspend fun smsLinks(): List<SmsLink>
    @Query("SELECT * FROM dup_dismissed") suspend fun dupDismissed(): List<DupDismissed>
    @Query("DELETE FROM sms_links") suspend fun clearSmsLinks()
    @Query("DELETE FROM dup_dismissed") suspend fun clearDupDismissed()
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertSmsLinks(l: List<SmsLink>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertDupDismissed(l: List<DupDismissed>)

    @Query("SELECT * FROM card_mappings ORDER BY id") suspend fun cardMappings(): List<com.midroid.masarifi.data.CardMapping>
    @Query("DELETE FROM card_mappings") suspend fun clearCardMappings()
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertCardMappings(l: List<com.midroid.masarifi.data.CardMapping>)
    @Query("DELETE FROM repair_batches") suspend fun clearRepairBatches()
    @Query("DELETE FROM transactions") suspend fun clearTransactions()
    @Query("DELETE FROM accounts") suspend fun clearAccounts()
    @Query("DELETE FROM categories") suspend fun clearCategories()
    @Query("DELETE FROM recurring") suspend fun clearRecurring()
    @Query("DELETE FROM budgets") suspend fun clearBudgets()
    @Query("DELETE FROM merchant_rules") suspend fun clearMerchantRules()
    @Query("DELETE FROM sms_log") suspend fun clearSmsLog()
    @Query("DELETE FROM trips") suspend fun clearTrips()
    @Query("DELETE FROM installment_plans") suspend fun clearInstallmentPlans()
    @Query("DELETE FROM jamaiya") suspend fun clearJamaiya()
    @Query("DELETE FROM txn_tags") suspend fun clearTxnTags()
    @Query("DELETE FROM tags") suspend fun clearTags()

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAccounts(l: List<Account>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertCategories(l: List<Category>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertTransactions(l: List<Txn>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertRecurring(l: List<Recurring>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertBudgets(l: List<Budget>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertMerchantRules(l: List<MerchantRule>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertSmsLog(l: List<SmsLog>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertTrips(l: List<com.midroid.masarifi.data.Trip>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertInstallmentPlans(l: List<com.midroid.masarifi.data.InstallmentPlan>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertJamaiya(l: List<com.midroid.masarifi.data.Jamaiya>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertTags(l: List<Tag>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertTxnTags(l: List<TxnTag>)
}
