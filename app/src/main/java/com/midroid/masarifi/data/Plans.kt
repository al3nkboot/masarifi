package com.midroid.masarifi.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth

/** An installment purchase: [paidCount] monthly payments of [monthlyAmount] out of [total]. */
@Entity(tableName = "installment_plans")
data class InstallmentPlan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val total: Long,
    val monthlyAmount: Long,
    val months: Int,
    /** Start date as an epoch day (like goal contributions). */
    val startDate: Long,
    val accountId: Long? = null,
    val categoryId: Long? = null,
    val paidCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface InstallmentDao {
    @Query("SELECT * FROM installment_plans ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<InstallmentPlan>>

    @Query("SELECT * FROM installment_plans WHERE id = :id")
    suspend fun get(id: Long): InstallmentPlan?

    @Insert
    suspend fun insert(p: InstallmentPlan): Long

    @Update
    suspend fun update(p: InstallmentPlan)

    @Query("DELETE FROM installment_plans WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE installment_plans SET accountId = :toId WHERE accountId = :fromId")
    suspend fun reassignAccount(fromId: Long, toId: Long)
}

/** جمعية (ROSCA): [memberCount] monthly contributions, the user receives the pot on turn [userTurn]. */
@Entity(tableName = "jamaiya")
data class Jamaiya(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val monthlyAmount: Long,
    val memberCount: Int,
    /** 1-based turn: the user receives the pot in month [startYearMonth] + userTurn - 1. */
    val userTurn: Int,
    /** First contribution month, encoded as year * 100 + month (e.g. 202601). */
    val startYearMonth: Int,
    /** Comma-separated 0-based month indexes the user has paid. */
    val paidMonths: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface JamaiyaDao {
    @Query("SELECT * FROM jamaiya ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<Jamaiya>>

    @Query("SELECT * FROM jamaiya WHERE id = :id")
    suspend fun get(id: Long): Jamaiya?

    @Insert
    suspend fun insert(j: Jamaiya): Long

    @Update
    suspend fun update(j: Jamaiya)

    @Query("DELETE FROM jamaiya WHERE id = :id")
    suspend fun delete(id: Long)
}

object Installments {
    fun remainingMonths(months: Int, paidCount: Int): Int = (months - paidCount).coerceAtLeast(0)
    fun remainingAmount(total: Long, monthlyAmount: Long, paidCount: Int): Long =
        (total - paidCount.toLong() * monthlyAmount).coerceAtLeast(0)
    fun canPay(plan: InstallmentPlan): Boolean = plan.monthlyAmount > 0 && remainingMonths(plan.months, plan.paidCount) > 0
}

object JamaiyaLogic {
    enum class Status { UPCOMING, THIS_MONTH, RECEIVED }

    fun totalDue(monthlyAmount: Long, memberCount: Int): Long = monthlyAmount * memberCount.coerceAtLeast(0).toLong()
    fun month(startYearMonth: Int): YearMonth = YearMonth.of(startYearMonth / 100, startYearMonth % 100)
    fun payoutMonth(startYearMonth: Int, userTurn: Int): YearMonth = month(startYearMonth).plusMonths((userTurn - 1).coerceAtLeast(0).toLong())
    fun paid(paidMonths: String): Set<Int> =
        paidMonths.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it >= 0 }.toSet()

    fun isPaid(paidMonths: String, index: Int): Boolean = index in paid(paidMonths)

    /** First 0-based month not marked paid, or null when all [memberCount] months are paid. */
    fun nextUnpaid(paidMonths: String, memberCount: Int): Int? {
        val paid = paid(paidMonths)
        return (0 until memberCount.coerceAtLeast(0)).firstOrNull { it !in paid }
    }

    fun nextUnpaidMonth(startYearMonth: Int, paidMonths: String, memberCount: Int): YearMonth? =
        nextUnpaid(paidMonths, memberCount)?.let { month(startYearMonth).plusMonths(it.toLong()) }

    fun markPaid(paidMonths: String, index: Int): String =
        (paid(paidMonths) + index).filter { it >= 0 }.sorted().joinToString(",")

    fun status(today: YearMonth, startYearMonth: Int, userTurn: Int, paidMonths: String): Status = when {
        isPaid(paidMonths, userTurn - 1) -> Status.RECEIVED
        !today.isBefore(payoutMonth(startYearMonth, userTurn)) -> Status.THIS_MONTH
        else -> Status.UPCOMING
    }
}
