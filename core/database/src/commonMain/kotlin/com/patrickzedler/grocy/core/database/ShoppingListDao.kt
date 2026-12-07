package com.patrickzedler.grocy.core.database

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

/**
 * The items of Grocy's shopping lists as last downloaded, plus the user's check offs, notes and
 * added items the server has not taken yet, which keep the list working offline.
 */
@Dao
interface ShoppingListDao {

    @Query("SELECT * FROM shopping_list_items ORDER BY id")
    fun observeItems(): Flow<List<ShoppingListItemEntity>>

    @Query("SELECT * FROM shopping_list_items WHERE id = :id")
    fun observeItem(id: Int): Flow<ShoppingListItemEntity?>

    @Query("DELETE FROM shopping_list_items")
    suspend fun deleteItems()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<ShoppingListItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: ShoppingListItemEntity)

    @Query("DELETE FROM shopping_list_items WHERE id = :id")
    suspend fun deleteItem(id: Int)

    @Query("UPDATE shopping_list_items SET done = :done WHERE id = :id")
    suspend fun setItemDone(id: Int, done: Boolean)

    @Query("SELECT * FROM shopping_lists WHERE id = :id")
    fun observeList(id: Int): Flow<ShoppingListEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertList(list: ShoppingListEntity)

    @Query("UPDATE shopping_lists SET description = :description WHERE id = :id")
    suspend fun setListDescription(id: Int, description: String)

    /** Removes the list and its items, like Grocy's trigger does on the server. */
    @Query("DELETE FROM shopping_lists WHERE id = :id")
    suspend fun deleteList(id: Int)

    @Query("DELETE FROM shopping_list_items WHERE shopping_list_id = :listId")
    suspend fun deleteItemsOfList(listId: Int)

    @Query("SELECT * FROM pending_shopping_list_done")
    suspend fun pendingDone(): List<PendingShoppingListDoneEntity>

    @Query("SELECT * FROM pending_shopping_list_done")
    fun observePendingDone(): Flow<List<PendingShoppingListDoneEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPendingDone(pending: PendingShoppingListDoneEntity)

    /**
     * Forgets a check off the server took; only if the user did not change it again since, that
     * newer one still has to be sent.
     */
    @Query("DELETE FROM pending_shopping_list_done WHERE item_id = :itemId AND done = :done")
    suspend fun deletePendingDone(itemId: Int, done: Boolean)

    @Query("DELETE FROM pending_shopping_list_done WHERE item_id = :itemId")
    suspend fun deletePendingDoneOf(itemId: Int)

    @Query("SELECT * FROM pending_shopping_list_done WHERE item_id = :itemId")
    suspend fun pendingDoneOf(itemId: Int): PendingShoppingListDoneEntity?

    @Query("SELECT * FROM pending_shopping_list_notes")
    suspend fun pendingNotes(): List<PendingShoppingListNotesEntity>

    @Query("SELECT * FROM pending_shopping_list_notes")
    fun observePendingNotes(): Flow<List<PendingShoppingListNotesEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPendingNotes(pending: PendingShoppingListNotesEntity)

    /** Forgets notes the server took; only if the user did not change them again since. */
    @Query(
        "DELETE FROM pending_shopping_list_notes " +
            "WHERE list_id = :listId AND description = :description",
    )
    suspend fun deletePendingNotes(listId: Int, description: String)

    @Query("DELETE FROM pending_shopping_list_notes WHERE list_id = :listId")
    suspend fun deletePendingNotesOf(listId: Int)

    @Query("SELECT * FROM pending_shopping_list_notes WHERE list_id = :listId")
    suspend fun pendingNotesOf(listId: Int): PendingShoppingListNotesEntity?

    /** The lowest item id, below 0 once items wait to be added. */
    @Query("SELECT MIN(id) FROM shopping_list_items")
    suspend fun lowestItemId(): Int?

    /** The items added offline in the order they were added. */
    @Query("SELECT * FROM pending_shopping_list_additions ORDER BY item_id DESC")
    suspend fun pendingAdditions(): List<PendingShoppingListAdditionEntity>

    @Query("SELECT * FROM pending_shopping_list_additions ORDER BY item_id DESC")
    fun observePendingAdditions(): Flow<List<PendingShoppingListAdditionEntity>>

    @Query("SELECT * FROM pending_shopping_list_additions WHERE item_id = :itemId")
    suspend fun pendingAdditionOf(itemId: Int): PendingShoppingListAdditionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPendingAddition(pending: PendingShoppingListAdditionEntity)

    @Query("DELETE FROM pending_shopping_list_additions WHERE item_id = :itemId")
    suspend fun deletePendingAddition(itemId: Int)
}
