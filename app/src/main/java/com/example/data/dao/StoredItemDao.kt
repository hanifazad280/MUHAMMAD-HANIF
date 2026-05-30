package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.StoredItem
import kotlinx.coroutines.flow.Flow

@Dao
interface StoredItemDao {
    @Query("SELECT * FROM stored_items ORDER BY name ASC")
    fun getAllStoredItems(): Flow<List<StoredItem>>

    @Query("SELECT * FROM stored_items WHERE id = :id LIMIT 1")
    suspend fun getStoredItemById(id: Int): StoredItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStoredItem(item: StoredItem): Long

    @Update
    suspend fun updateStoredItem(item: StoredItem)

    @Query("DELETE FROM stored_items WHERE id = :id")
    suspend fun deleteStoredItemById(id: Int)
}
