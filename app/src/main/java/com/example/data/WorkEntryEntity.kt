package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "work_entries")
data class WorkEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: String, // YYYY-MM-DD
    val driverName: String,
    val vehicleNumber: String = "",
    val sqftLoad: Double,
    val loadingPlace: String,
    val shopName: String,
    val unloadingPlace: String,
    val ratePerSqft: Double,
    val totalAmount: Double,
    val numberOfPeople: Int,
    val perPersonWage: Double,
    val createdAt: Long = System.currentTimeMillis(),
)
