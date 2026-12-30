package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TonEntryDao {
    @Query("SELECT * FROM ton_entries ORDER BY date DESC, createdAt DESC")
    fun getAllEntries(): Flow<List<TonEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: TonEntryEntity): Long

    @Query("DELETE FROM ton_entries WHERE id = :id")
    suspend fun deleteEntryById(id: Long)
}
