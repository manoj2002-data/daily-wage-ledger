package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ton_entries")
data class TonEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: String, // YYYY-MM-DD
    val driverName: String,
    val vehicleNumber: String = "",
    val weightTons: Double,
    val ratePerTon: Double,
    val loadingPlace: String,
    val shopName: String,
    val unloadingPlace: String,
    val totalAmount: Double,
    val numberOfPeople: Int,
    val perPersonWage: Double,
    val createdAt: Long = System.currentTimeMillis(),
)
