package com.midroid.masarifi.data

import com.midroid.masarifi.util.Money
import java.io.InputStream
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

data class BankImportResult(val imported: Int, val skipped: Int)

/** What a bank CSV import would do, computed before the user confirms. */
data class BankImportPreview(
    val total: Int,
    val importable: Int,
    val skipped: Int,
    val sample: List<BankRow>,
)

/** A parsed bank statement waiting for the user to confirm its import. */
data class BankCsvPending(val statement: BankStatement, val preview: BankImportPreview)

object BankCsvImport {

    /** Existing transactions as (day, note, amount) keys, matching the dedupe used by [import]. */
    suspend fun existingKeys(repo: Repository, zone: ZoneId): Set<Triple<LocalDate, String, Long>> =
        repo.txnDao.all().map {
            Triple(Instant.ofEpochMilli(it.dateTime).atZone(zone).toLocalDate(), it.note, it.amount)
        }.toHashSet()

    /** Pure summary of what [import] would do for [statement] against [existing]. */
    fun preview(statement: BankStatement, existing: Set<Triple<LocalDate, String, Long>>): BankImportPreview {
        val (rows, skipped) = plan(statement, existing)
        return BankImportPreview(
            total = statement.rows.size + statement.rejectedCount,
            importable = rows.size,
            skipped = skipped + statement.rejectedCount,
            sample = statement.rows.take(5),
        )
    }

    suspend fun import(repo: Repository, input: InputStream): BankImportResult? {
        val text = input.bufferedReader(Charsets.UTF_8).readText()
        val statement = BankCsvParser.parseStatement(text) ?: return null
        return import(repo, statement)
    }

    suspend fun import(repo: Repository, statement: BankStatement): BankImportResult? {
        if (statement.rows.isEmpty()) return null

        val accounts = repo.accountDao.all()
        val account = accounts.firstOrNull { it.deletedAt == null && !it.hidden }
            ?: accounts.firstOrNull { it.deletedAt == null }
            ?: return null

        val zone = ZoneId.systemDefault()
        val (rows, skipped) = plan(statement, existingKeys(repo, zone))
        for (row in rows) {
            val signed = Money.fromBigDecimal(BigDecimal.valueOf(row.amount))
            repo.txnDao.insert(
                Txn(
                    type = if (signed < 0) TxnType.EXPENSE else TxnType.INCOME,
                    amount = abs(signed),
                    accountId = account.id,
                    note = row.description,
                    dateTime = row.date.atStartOfDay(zone).toInstant().toEpochMilli(),
                ),
            )
        }
        return BankImportResult(rows.size, skipped)
    }

    /** Rows [import] would insert, plus the parsed rows it would skip (duplicates and zero amounts). */
    private fun plan(statement: BankStatement, existing: Set<Triple<LocalDate, String, Long>>): Pair<List<BankRow>, Int> {
        val seen = existing.toHashSet()
        val rows = ArrayList<BankRow>()
        var skipped = 0
        for (row in statement.rows) {
            val signed = Money.fromBigDecimal(BigDecimal.valueOf(row.amount))
            if (signed == 0L || !seen.add(Triple(row.date, row.description, abs(signed)))) {
                skipped++
            } else {
                rows += row
            }
        }
        return rows to skipped
    }
}
