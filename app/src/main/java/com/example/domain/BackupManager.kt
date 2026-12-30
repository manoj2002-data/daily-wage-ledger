package com.example.domain

import android.content.Context
import android.net.Uri
import com.example.data.SlabEntryEntity
import com.example.data.TonEntryEntity
import com.example.data.WorkEntryEntity
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val sqftEntries: List<WorkEntryEntity> = emptyList(),
    val tonEntries: List<TonEntryEntity> = emptyList(),
    val slabEntries: List<SlabEntryEntity> = emptyList(),
) {
    val totalCount: Int
        get() = sqftEntries.size + tonEntries.size + slabEntries.size
}

object BackupManager {

    private const val BACKUP_VERSION = 1

    fun suggestedFileName(): String = "loadwage_backup_${DateUtils.todayIso()}.json"

    fun encodeToJson(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("app", "LoadWage")
        root.put("version", BACKUP_VERSION)
        root.put("exportedAt", DateUtils.todayIso())

        val sqftArray = JSONArray()
        payload.sqftEntries.forEach { e ->
            sqftArray.put(
                JSONObject().apply {
                    put("date", e.date)
                    put("driverName", e.driverName)
                    put("vehicleNumber", e.vehicleNumber)
                    put("sqftLoad", e.sqftLoad)
                    put("loadingPlace", e.loadingPlace)
                    put("shopName", e.shopName)
                    put("unloadingPlace", e.unloadingPlace)
                    put("ratePerSqft", e.ratePerSqft)
                    put("totalAmount", e.totalAmount)
                    put("numberOfPeople", e.numberOfPeople)
                    put("perPersonWage", e.perPersonWage)
                    put("createdAt", e.createdAt)
                }
            )
        }
        root.put("sqftEntries", sqftArray)

        val tonArray = JSONArray()
        payload.tonEntries.forEach { e ->
            tonArray.put(
                JSONObject().apply {
                    put("date", e.date)
                    put("driverName", e.driverName)
                    put("vehicleNumber", e.vehicleNumber)
                    put("weightTons", e.weightTons)
                    put("ratePerTon", e.ratePerTon)
                    put("loadingPlace", e.loadingPlace)
                    put("shopName", e.shopName)
                    put("unloadingPlace", e.unloadingPlace)
                    put("totalAmount", e.totalAmount)
                    put("numberOfPeople", e.numberOfPeople)
                    put("perPersonWage", e.perPersonWage)
                    put("createdAt", e.createdAt)
                }
            )
        }
        root.put("tonEntries", tonArray)

        val slabArray = JSONArray()
        payload.slabEntries.forEach { e ->
            slabArray.put(
                JSONObject().apply {
                    put("date", e.date)
                    put("driverName", e.driverName)
                    put("vehicleNumber", e.vehicleNumber)
                    put("materialName", e.materialName)
                    put("dimensionUnit", e.dimensionUnit)
                    put("width", e.width)
                    put("height", e.height)
                    put("slabCount", e.slabCount)
                    put("areaPerSlabSqft", e.areaPerSlabSqft)
                    put("totalSqft", e.totalSqft)
                    put("rateMode", e.rateMode)
                    put("manualRate", e.manualRate)
                    put("loadingPlace", e.loadingPlace)
                    put("shopName", e.shopName)
                    put("unloadingPlace", e.unloadingPlace)
                    put("totalAmount", e.totalAmount)
                    put("numberOfPeople", e.numberOfPeople)
                    put("perPersonWage", e.perPersonWage)
                    put("createdAt", e.createdAt)
                }
            )
        }
        root.put("slabEntries", slabArray)

        return root.toString(2)
    }

    fun decodeFromJson(jsonText: String): Result<BackupPayload> = runCatching {
        val root = JSONObject(jsonText)

        val sqftList = mutableListOf<WorkEntryEntity>()
        root.optJSONArray("sqftEntries")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val sqft = o.optDouble("sqftLoad", 0.0)
                val loading = o.optString("loadingPlace", "")
                val unloading = o.optString("unloadingPlace", "")
                val people = o.optInt("numberOfPeople", 1).coerceAtLeast(1)
                val calc = WageCalculator.calculate(sqft, loading, unloading, people)
                sqftList.add(
                    WorkEntryEntity(
                        id = 0L, // Insert as new row so existing records are never overwritten
                        date = o.optString("date", DateUtils.todayIso()),
                        driverName = o.optString("driverName", ""),
                        vehicleNumber = o.optString("vehicleNumber", "").trim().uppercase().take(40),
                        sqftLoad = sqft,
                        loadingPlace = loading,
                        shopName = o.optString("shopName", ""),
                        unloadingPlace = unloading,
                        ratePerSqft = o.optDouble("ratePerSqft", calc.ratePerSqft),
                        totalAmount = o.optDouble("totalAmount", calc.totalAmount),
                        numberOfPeople = people,
                        perPersonWage = o.optDouble("perPersonWage", calc.perPersonWage),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    )
                )
            }
        }

        val tonList = mutableListOf<TonEntryEntity>()
        root.optJSONArray("tonEntries")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val tons = o.optDouble("weightTons", 0.0)
                val rate = o.optDouble("ratePerTon", 0.0)
                val people = o.optInt("numberOfPeople", 1).coerceAtLeast(1)
                val calc = TonWageCalculator.calculate(tons, rate, people)
                tonList.add(
                    TonEntryEntity(
                        id = 0L,
                        date = o.optString("date", DateUtils.todayIso()),
                        driverName = o.optString("driverName", ""),
                        vehicleNumber = o.optString("vehicleNumber", "").trim().uppercase().take(40),
                        weightTons = tons,
                        ratePerTon = rate,
                        loadingPlace = o.optString("loadingPlace", ""),
                        shopName = o.optString("shopName", ""),
                        unloadingPlace = o.optString("unloadingPlace", ""),
                        totalAmount = o.optDouble("totalAmount", calc.totalAmount),
                        numberOfPeople = people,
                        perPersonWage = o.optDouble("perPersonWage", calc.perPersonWage),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    )
                )
            }
        }

        val slabList = mutableListOf<SlabEntryEntity>()
        root.optJSONArray("slabEntries")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val unitCode = o.optString("dimensionUnit", "ft")
                val modeCode = o.optString("rateMode", "SQFT")
                val width = o.optDouble("width", 0.0)
                val height = o.optDouble("height", 0.0)
                val slabs = o.optInt("slabCount", 1).coerceAtLeast(1)
                val rate = o.optDouble("manualRate", 0.0)
                val people = o.optInt("numberOfPeople", 1).coerceAtLeast(1)
                val calc = SlabWageCalculator.calculate(
                    width = width,
                    height = height,
                    unit = DimensionUnit.fromCode(unitCode),
                    slabCount = slabs,
                    rateMode = SlabRateMode.fromCode(modeCode),
                    manualRate = rate,
                    numberOfPeople = people,
                )
                slabList.add(
                    SlabEntryEntity(
                        id = 0L,
                        date = o.optString("date", DateUtils.todayIso()),
                        driverName = o.optString("driverName", ""),
                        vehicleNumber = o.optString("vehicleNumber", "").trim().uppercase().take(40),
                        materialName = o.optString("materialName", ""),
                        dimensionUnit = unitCode,
                        width = width,
                        height = height,
                        slabCount = slabs,
                        areaPerSlabSqft = o.optDouble("areaPerSlabSqft", calc.areaPerSlabSqft),
                        totalSqft = o.optDouble("totalSqft", calc.totalSqft),
                        rateMode = modeCode,
                        manualRate = rate,
                        loadingPlace = o.optString("loadingPlace", ""),
                        shopName = o.optString("shopName", ""),
                        unloadingPlace = o.optString("unloadingPlace", ""),
                        totalAmount = o.optDouble("totalAmount", calc.totalAmount),
                        numberOfPeople = people,
                        perPersonWage = o.optDouble("perPersonWage", calc.perPersonWage),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    )
                )
            }
        }

        BackupPayload(
            sqftEntries = sqftList,
            tonEntries = tonList,
            slabEntries = slabList,
        )
    }

    fun writeBackupToUri(context: Context, uri: Uri, payload: BackupPayload): Result<Unit> =
        runCatching {
            val text = encodeToJson(payload)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(text.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Cannot open backup output stream")
        }

    fun readBackupFromUri(context: Context, uri: Uri): Result<BackupPayload> = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("Cannot open backup input stream")
        decodeFromJson(text).getOrThrow()
    }
}
