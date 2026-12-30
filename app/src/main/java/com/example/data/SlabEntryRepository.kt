package com.example.data

import kotlinx.coroutines.flow.Flow

class SlabEntryRepository(private val dao: SlabEntryDao) {
    val allEntries: Flow<List<SlabEntryEntity>> = dao.getAllEntries()

    suspend fun insert(entry: SlabEntryEntity): Long = dao.insertEntry(entry)

    suspend fun deleteById(id: Long) = dao.deleteEntryById(id)
}
