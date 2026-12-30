package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "slab_entries")
data class SlabEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: String, // YYYY-MM-DD
    val driverName: String,
    val vehicleNumber: String = "",
    val materialName: String,
    val dimensionUnit: String, // "ft" or "in"
    val width: Double,
    val height: Double,
    val slabCount: Int,
    val areaPerSlabSqft: Double,
    val totalSqft: Double,
    val rateMode: String, // "SQFT" or "SLAB"
    val manualRate: Double,
    val loadingPlace: String,
    val shopName: String,
    val unloadingPlace: String,
    val totalAmount: Double,
    val numberOfPeople: Int,
    val perPersonWage: Double,
    val createdAt: Long = System.currentTimeMillis(),
)
