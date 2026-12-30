package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SlabEntryDao {
    @Query("SELECT * FROM slab_entries ORDER BY date DESC, createdAt DESC")
    fun getAllEntries(): Flow<List<SlabEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: SlabEntryEntity): Long

    @Query("DELETE FROM slab_entries WHERE id = :id")
    suspend fun deleteEntryById(id: Long)
}
