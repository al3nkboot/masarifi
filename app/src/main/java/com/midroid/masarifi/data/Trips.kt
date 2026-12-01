package com.midroid.masarifi.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** A trip budget envelope («ميزانيات السفر», 3.0). [budget] is in milli units, like all amounts. */
@Entity(tableName = "trips")
data class Trip(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val budget: Long,
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface TripDao {
    @Query("SELECT * FROM trips ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<Trip>>

    @Query("SELECT * FROM trips ORDER BY createdAt DESC, id DESC")
    suspend fun all(): List<Trip>

    @Query("SELECT * FROM trips WHERE id = :id")
    suspend fun get(id: Long): Trip?

    @Query("SELECT * FROM transactions WHERE tripId = :tripId ORDER BY dateTime DESC, id DESC")
    suspend fun transactions(tripId: Long): List<Txn>

    @Insert
    suspend fun insert(trip: Trip): Long

    @Update
    suspend fun update(trip: Trip)

    @Query("DELETE FROM trips WHERE id = :id")
    suspend fun delete(id: Long)

    /** Deleting a trip keeps its expenses; they simply stop being linked to it. */
    @Query("UPDATE transactions SET tripId = NULL WHERE tripId = :tripId")
    suspend fun clearTransactions(tripId: Long)
}

/** Trip envelope math: only EXPENSE rows linked to the trip count (income / transfers with the same tripId do not). */
object TripBudgets {
    fun spent(tripId: Long, txns: List<Txn>): Long =
        txns.filter { it.tripId == tripId && it.type == TxnType.EXPENSE }.sumOf { it.amount }

    fun remaining(budget: Long, spent: Long): Long = budget - spent

    fun remaining(tripId: Long, budget: Long, txns: List<Txn>): Long = remaining(budget, spent(tripId, txns))
}
