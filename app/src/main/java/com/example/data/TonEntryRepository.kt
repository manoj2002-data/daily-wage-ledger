package com.example.data

import kotlinx.coroutines.flow.Flow

class TonEntryRepository(private val dao: TonEntryDao) {
    val allEntries: Flow<List<TonEntryEntity>> = dao.getAllEntries()

    suspend fun insert(entry: TonEntryEntity): Long = dao.insertEntry(entry)

    suspend fun deleteById(id: Long) = dao.deleteEntryById(id)
}
