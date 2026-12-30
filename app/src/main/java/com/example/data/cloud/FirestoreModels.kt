package com.example.data.cloud

import androidx.annotation.Keep
import com.example.data.SlabEntryEntity
import com.example.data.TonEntryEntity
import com.example.data.WorkEntryEntity
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudSqftEntry(
    @DocumentId val id: String = "",
    val teamCode: String = "",
    val userId: String = "",
    val createdBy: String = "",
    val date: String = "",
    val driverName: String = "",
    val vehicleNumber: String = "",
    val sqftLoad: Double = 0.0,
    val loadingPlace: String = "",
    val shopName: String = "",
    val unloadingPlace: String = "",
    val ratePerSqft: Double = 0.0,
    val totalAmount: Double = 0.0,
    val numberOfPeople: Long = 1L,
    val perPersonWage: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toLocalEntity(syntheticId: Long): WorkEntryEntity = WorkEntryEntity(
        id = syntheticId,
        date = date,
        driverName = driverName,
        vehicleNumber = vehicleNumber,
        sqftLoad = sqftLoad,
        loadingPlace = loadingPlace,
        shopName = shopName,
        unloadingPlace = unloadingPlace,
        ratePerSqft = ratePerSqft,
        totalAmount = totalAmount,
        numberOfPeople = numberOfPeople.toInt().coerceAtLeast(1),
        perPersonWage = perPersonWage,
        createdAt = createdAt?.toDate()?.time ?: 0L,
    )
}

@Keep
@IgnoreExtraProperties
data class CloudTonEntry(
    @DocumentId val id: String = "",
    val teamCode: String = "",
    val userId: String = "",
    val createdBy: String = "",
    val date: String = "",
    val driverName: String = "",
    val vehicleNumber: String = "",
    val weightTons: Double = 0.0,
    val ratePerTon: Double = 0.0,
    val loadingPlace: String = "",
    val shopName: String = "",
    val unloadingPlace: String = "",
    val totalAmount: Double = 0.0,
    val numberOfPeople: Long = 1L,
    val perPersonWage: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toLocalEntity(syntheticId: Long): TonEntryEntity = TonEntryEntity(
        id = syntheticId,
        date = date,
        driverName = driverName,
        vehicleNumber = vehicleNumber,
        weightTons = weightTons,
        ratePerTon = ratePerTon,
        loadingPlace = loadingPlace,
        shopName = shopName,
        unloadingPlace = unloadingPlace,
        totalAmount = totalAmount,
        numberOfPeople = numberOfPeople.toInt().coerceAtLeast(1),
        perPersonWage = perPersonWage,
        createdAt = createdAt?.toDate()?.time ?: 0L,
    )
}

@Keep
@IgnoreExtraProperties
data class CloudSlabEntry(
    @DocumentId val id: String = "",
    val teamCode: String = "",
    val userId: String = "",
    val createdBy: String = "",
    val date: String = "",
    val driverName: String = "",
    val vehicleNumber: String = "",
    val materialName: String = "",
    val dimensionUnit: String = "ft",
    val width: Double = 0.0,
    val height: Double = 0.0,
    val slabCount: Long = 1L,
    val areaPerSlabSqft: Double = 0.0,
    val totalSqft: Double = 0.0,
    val rateMode: String = "SQFT",
    val manualRate: Double = 0.0,
    val loadingPlace: String = "",
    val shopName: String = "",
    val unloadingPlace: String = "",
    val totalAmount: Double = 0.0,
    val numberOfPeople: Long = 1L,
    val perPersonWage: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toLocalEntity(syntheticId: Long): SlabEntryEntity = SlabEntryEntity(
        id = syntheticId,
        date = date,
        driverName = driverName,
        vehicleNumber = vehicleNumber,
        materialName = materialName,
        dimensionUnit = if (dimensionUnit == "in") "in" else "ft",
        width = width,
        height = height,
        slabCount = slabCount.toInt().coerceAtLeast(1),
        areaPerSlabSqft = areaPerSlabSqft,
        totalSqft = totalSqft,
        rateMode = if (rateMode == "SLAB") "SLAB" else "SQFT",
        manualRate = manualRate,
        loadingPlace = loadingPlace,
        shopName = shopName,
        unloadingPlace = unloadingPlace,
        totalAmount = totalAmount,
        numberOfPeople = numberOfPeople.toInt().coerceAtLeast(1),
        perPersonWage = perPersonWage,
        createdAt = createdAt?.toDate()?.time ?: 0L,
    )
}

fun WorkEntryEntity.toCloudCreateMap(
    teamCode: String,
    userId: String,
    createdBy: String,
): Map<String, Any> = mapOf(
    "teamCode" to teamCode,
    "userId" to userId,
    "createdBy" to createdBy.take(120),
    "date" to date,
    "driverName" to driverName.take(120),
    "vehicleNumber" to vehicleNumber.trim().uppercase().take(40),
    "sqftLoad" to sqftLoad,
    "loadingPlace" to loadingPlace.take(160),
    "shopName" to shopName.take(160),
    "unloadingPlace" to unloadingPlace.take(160),
    "ratePerSqft" to ratePerSqft,
    "totalAmount" to totalAmount,
    "numberOfPeople" to numberOfPeople.coerceIn(1, 999),
    "perPersonWage" to perPersonWage,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
)

fun WorkEntryEntity.toCloudUpdateMap(): Map<String, Any> = mapOf(
    "date" to date,
    "driverName" to driverName.take(120),
    "vehicleNumber" to vehicleNumber.trim().uppercase().take(40),
    "sqftLoad" to sqftLoad,
    "loadingPlace" to loadingPlace.take(160),
    "shopName" to shopName.take(160),
    "unloadingPlace" to unloadingPlace.take(160),
    "ratePerSqft" to ratePerSqft,
    "totalAmount" to totalAmount,
    "numberOfPeople" to numberOfPeople.coerceIn(1, 999),
    "perPersonWage" to perPersonWage,
    "updatedAt" to FieldValue.serverTimestamp(),
)

fun TonEntryEntity.toCloudCreateMap(
    teamCode: String,
    userId: String,
    createdBy: String,
): Map<String, Any> = mapOf(
    "teamCode" to teamCode,
    "userId" to userId,
    "createdBy" to createdBy.take(120),
    "date" to date,
    "driverName" to driverName.take(120),
    "vehicleNumber" to vehicleNumber.trim().uppercase().take(40),
    "weightTons" to weightTons,
    "ratePerTon" to ratePerTon,
    "loadingPlace" to loadingPlace.take(160),
    "shopName" to shopName.take(160),
    "unloadingPlace" to unloadingPlace.take(160),
    "totalAmount" to totalAmount,
    "numberOfPeople" to numberOfPeople.coerceIn(1, 999),
    "perPersonWage" to perPersonWage,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
)

fun TonEntryEntity.toCloudUpdateMap(): Map<String, Any> = mapOf(
    "date" to date,
    "driverName" to driverName.take(120),
    "vehicleNumber" to vehicleNumber.trim().uppercase().take(40),
    "weightTons" to weightTons,
    "ratePerTon" to ratePerTon,
    "loadingPlace" to loadingPlace.take(160),
    "shopName" to shopName.take(160),
    "unloadingPlace" to unloadingPlace.take(160),
    "totalAmount" to totalAmount,
    "numberOfPeople" to numberOfPeople.coerceIn(1, 999),
    "perPersonWage" to perPersonWage,
    "updatedAt" to FieldValue.serverTimestamp(),
)

fun SlabEntryEntity.toCloudCreateMap(
    teamCode: String,
    userId: String,
    createdBy: String,
): Map<String, Any> = mapOf(
    "teamCode" to teamCode,
    "userId" to userId,
    "createdBy" to createdBy.take(120),
    "date" to date,
    "driverName" to driverName.take(120),
    "vehicleNumber" to vehicleNumber.trim().uppercase().take(40),
    "materialName" to materialName.take(160),
    "dimensionUnit" to if (dimensionUnit == "in") "in" else "ft",
    "width" to width,
    "height" to height,
    "slabCount" to slabCount.coerceIn(1, 9999),
    "areaPerSlabSqft" to areaPerSlabSqft,
    "totalSqft" to totalSqft,
    "rateMode" to if (rateMode == "SLAB") "SLAB" else "SQFT",
    "manualRate" to manualRate,
    "loadingPlace" to loadingPlace.take(160),
    "shopName" to shopName.take(160),
    "unloadingPlace" to unloadingPlace.take(160),
    "totalAmount" to totalAmount,
    "numberOfPeople" to numberOfPeople.coerceIn(1, 999),
    "perPersonWage" to perPersonWage,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
)

fun SlabEntryEntity.toCloudUpdateMap(): Map<String, Any> = mapOf(
    "date" to date,
    "driverName" to driverName.take(120),
    "vehicleNumber" to vehicleNumber.trim().uppercase().take(40),
    "materialName" to materialName.take(160),
    "dimensionUnit" to if (dimensionUnit == "in") "in" else "ft",
    "width" to width,
    "height" to height,
    "slabCount" to slabCount.coerceIn(1, 9999),
    "areaPerSlabSqft" to areaPerSlabSqft,
    "totalSqft" to totalSqft,
    "rateMode" to if (rateMode == "SLAB") "SLAB" else "SQFT",
    "manualRate" to manualRate,
    "loadingPlace" to loadingPlace.take(160),
    "shopName" to shopName.take(160),
    "unloadingPlace" to unloadingPlace.take(160),
    "totalAmount" to totalAmount,
    "numberOfPeople" to numberOfPeople.coerceIn(1, 999),
    "perPersonWage" to perPersonWage,
    "updatedAt" to FieldValue.serverTimestamp(),
)
