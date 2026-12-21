package com.midroid.masarifi.data

import com.midroid.masarifi.util.Money
import java.io.InputStream
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

data class BankImportResult(val imported: Int, val skipped: Int)

object BankCsvImport {

    suspend fun import(repo: Repository, input: InputStream): BankImportResult? {
        val text = input.bufferedReader(Charsets.UTF_8).readText()
        val statement = BankCsvParser.parseStatement(text) ?: return null
        if (statement.rows.isEmpty()) return null

        val accounts = repo.accountDao.all()
        val account = accounts.firstOrNull { it.deletedAt == null && !it.hidden }
            ?: accounts.firstOrNull { it.deletedAt == null }
            ?: return null

        val zone = ZoneId.systemDefault()
        val existing = repo.txnDao.all().map {
            Triple(Instant.ofEpochMilli(it.dateTime).atZone(zone).toLocalDate(), it.note, it.amount)
        }.toHashSet()

        var imported = 0
        var skipped = 0
        for (row in statement.rows) {
            val signed = Money.fromBigDecimal(BigDecimal.valueOf(row.amount))
            if (signed == 0L) {
                skipped++
                continue
            }
            val amount = abs(signed)
            if (!existing.add(Triple(row.date, row.description, amount))) {
                skipped++
                continue
            }
            repo.txnDao.insert(
                Txn(
                    type = if (signed < 0) TxnType.EXPENSE else TxnType.INCOME,
                    amount = amount,
                    accountId = account.id,
                    note = row.description,
                    dateTime = row.date.atStartOfDay(zone).toInstant().toEpochMilli(),
                ),
            )
            imported++
        }
        return BankImportResult(imported, skipped)
    }
}
