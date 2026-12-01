package com.midroid.masarifi.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** A local-only shopping list (never synced, exported or backed up). */
@Entity(tableName = "shopping_lists")
data class ShoppingList(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)

/** One line of a [ShoppingList]. [price] is null when the user did not enter one (milli units, like transactions). */
@Entity(
    tableName = "shopping_items",
    foreignKeys = [ForeignKey(entity = ShoppingList::class, parentColumns = ["id"], childColumns = ["listId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("listId")],
)
data class ShoppingItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listId: Long,
    val name: String,
    val price: Long? = null,
    val checked: Boolean = false,
    val sortOrder: Int = 0,
)

@Dao
interface ShoppingDao {
    @Query("SELECT * FROM shopping_lists ORDER BY createdAt DESC, id DESC")
    fun observeLists(): Flow<List<ShoppingList>>

    @Query("SELECT * FROM shopping_items WHERE listId = :listId ORDER BY sortOrder, id")
    fun observeItems(listId: Long): Flow<List<ShoppingItem>>

    @Query("SELECT * FROM shopping_items WHERE listId = :listId ORDER BY sortOrder, id")
    suspend fun items(listId: Long): List<ShoppingItem>

    @Insert
    suspend fun insertList(list: ShoppingList): Long

    @Update
    suspend fun updateList(list: ShoppingList)

    @Query("DELETE FROM shopping_lists WHERE id = :id")
    suspend fun deleteList(id: Long)

    @Insert
    suspend fun insertItem(item: ShoppingItem): Long

    @Update
    suspend fun updateItem(item: ShoppingItem)

    @Delete
    suspend fun deleteItem(item: ShoppingItem)

    @Query("DELETE FROM shopping_items WHERE listId = :listId")
    suspend fun clearItems(listId: Long)
}

/** Amount to record for a list: checked items with a price, or every priced item when nothing is checked. */
object ShoppingTotals {
    fun expense(items: List<ShoppingItem>): Long {
        val priced = items.filter { it.price != null }
        return if (items.any { it.checked }) {
            priced.filter { it.checked }.sumOf { it.price ?: 0L }
        } else {
            priced.sumOf { it.price ?: 0L }
        }
    }
}
