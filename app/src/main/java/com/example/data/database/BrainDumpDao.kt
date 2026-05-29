package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.BrainDump
import com.example.data.model.CategorizedItem
import kotlinx.coroutines.flow.Flow

@Dao
interface BrainDumpDao {

    // --- BrainDump Queries ---
    @Query("SELECT * FROM brain_dumps ORDER BY timestamp DESC")
    fun getAllBrainDumpsFlow(): Flow<List<BrainDump>>

    @Query("SELECT * FROM brain_dumps WHERE isSorted = 0 ORDER BY timestamp DESC")
    suspend fun getUnsortedBrainDumps(): List<BrainDump>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBrainDump(dump: BrainDump)

    @Update
    suspend fun updateBrainDumps(dumps: List<BrainDump>)

    @Query("DELETE FROM brain_dumps WHERE id = :id")
    suspend fun deleteBrainDumpById(id: Int)

    @Query("DELETE FROM brain_dumps")
    suspend fun deleteAllBrainDumps()

    // --- CategorizedItem Queries ---
    @Query("SELECT * FROM categorized_items ORDER BY timestamp DESC")
    fun getAllCategorizedItemsFlow(): Flow<List<CategorizedItem>>

    @Query("SELECT * FROM categorized_items WHERE category = :category ORDER BY timestamp DESC")
    fun getCategorizedItemsByCategoryFlow(category: String): Flow<List<CategorizedItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategorizedItems(items: List<CategorizedItem>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategorizedItem(item: CategorizedItem): Long

    @Update
    suspend fun updateCategorizedItem(item: CategorizedItem)

    @Query("DELETE FROM categorized_items WHERE id = :id")
    suspend fun deleteCategorizedItemById(id: Int)

    @Query("DELETE FROM categorized_items")
    suspend fun deleteAllCategorizedItems()
}
