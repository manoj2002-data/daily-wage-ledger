package com.example.data

import kotlinx.coroutines.flow.Flow

class WorkEntryRepository(private val dao: WorkEntryDao) {
    val allEntries: Flow<List<WorkEntryEntity>> = dao.getAllEntries()

    suspend fun insert(entry: WorkEntryEntity): Long = dao.insertEntry(entry)

    suspend fun deleteById(id: Long) = dao.deleteEntryById(id)
}
