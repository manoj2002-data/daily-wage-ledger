package com.example.domain

import com.example.data.SlabEntryEntity
import com.example.data.TonEntryEntity
import com.example.data.WorkEntryEntity
import kotlin.math.roundToInt

enum class SummaryPeriodMode {
    MONTH,
    YEAR,
}

enum class SummaryCategory {
    SQFT,
    TON,
    SLAB,
}

data class CategorySummary(
    val category: SummaryCategory,
    val entryCount: Int,
    val earnings: Double,
    val shareFraction: Float, // 0f..1f
    val sharePercent: Int, // 0..100
    val totalSqft: Double = 0.0,
    val totalTons: Double = 0.0,
    val totalSlabs: Int = 0,
)

data class DailySummaryRow(
    val date: String, // YYYY-MM-DD
    val entryCount: Int,
    val totalEarnings: Double,
    val totalTons: Double,
    val totalSqft: Double,
    val totalSlabs: Int,
)

data class MonthlyBreakdownRow(
    val monthOneBased: Int, // 1..12
    val isoMonth: String, // YYYY-MM
    val entryCount: Int,
    val totalEarnings: Double,
    val totalTons: Double,
    val totalSqft: Double,
    val totalSlabs: Int,
    val barFraction: Float, // 0f..1f relative to max month in year
    val isMax: Boolean,
)

data class PeriodSummaryReport(
    val mode: SummaryPeriodMode,
    val selectedMonth: String, // YYYY-MM
    val selectedYear: Int,
    val totalEarnings: Double,
    val totalEntries: Int,
    val activeDays: Int,
    val avgPerActiveDay: Double,
    val avgPerEntry: Double,
    val totalTons: Double,
    val sqftTabSqft: Double,
    val slabTabSqft: Double,
    val totalSqft: Double,
    val totalSlabs: Int,
    val categories: List<CategorySummary>,
    val dailyBreakdown: List<DailySummaryRow>,
    val monthlyBreakdown: List<MonthlyBreakdownRow>,
    val availableYears: List<Int>,
)

object MonthlySummaryCalculator {

    fun calculate(
        sqftEntries: List<WorkEntryEntity>,
        tonEntries: List<TonEntryEntity>,
        slabEntries: List<SlabEntryEntity>,
        mode: SummaryPeriodMode,
        selectedMonth: String,
        selectedYear: Int,
        currentYear: Int = DateUtils.parseYearMonth(DateUtils.currentMonthIso()).first,
    ): PeriodSummaryReport {
        val prefix = when (mode) {
            SummaryPeriodMode.MONTH -> selectedMonth
            SummaryPeriodMode.YEAR -> String.format(java.util.Locale.US, "%04d-", selectedYear)
        }

        val filteredSqft = sqftEntries.filter { it.date.startsWith(prefix) }
        val filteredTon = tonEntries.filter { it.date.startsWith(prefix) }
        val filteredSlab = slabEntries.filter { it.date.startsWith(prefix) }

        val sqftEarnings = filteredSqft.sumOf { it.totalAmount.safeFinite() }
        val tonEarnings = filteredTon.sumOf { it.totalAmount.safeFinite() }
        val slabEarnings = filteredSlab.sumOf { it.totalAmount.safeFinite() }
        val totalEarnings = sqftEarnings + tonEarnings + slabEarnings

        val sqftTabSqft = filteredSqft.sumOf { it.sqftLoad.safeFinite() }
        val slabTabSqft = filteredSlab.sumOf { it.totalSqft.safeFinite() }
        val totalSqft = sqftTabSqft + slabTabSqft
        val totalTons = filteredTon.sumOf { it.weightTons.safeFinite() }
        val totalSlabs = filteredSlab.sumOf { it.slabCount }

        val totalEntries = filteredSqft.size + filteredTon.size + filteredSlab.size

        val activeDates = buildSet {
            filteredSqft.forEach { if (it.date.isNotBlank()) add(it.date) }
            filteredTon.forEach { if (it.date.isNotBlank()) add(it.date) }
            filteredSlab.forEach { if (it.date.isNotBlank()) add(it.date) }
        }
        val activeDays = activeDates.size

        val avgPerActiveDay = if (activeDays > 0) totalEarnings / activeDays else 0.0
        val avgPerEntry = if (totalEntries > 0) totalEarnings / totalEntries else 0.0

        val sqftShare = safeFraction(sqftEarnings, totalEarnings)
        val tonShare = safeFraction(tonEarnings, totalEarnings)
        val slabShare = safeFraction(slabEarnings, totalEarnings)

        val categories = listOf(
            CategorySummary(
                category = SummaryCategory.SQFT,
                entryCount = filteredSqft.size,
                earnings = sqftEarnings,
                shareFraction = sqftShare,
                sharePercent = (sqftShare * 100f).roundToInt(),
                totalSqft = sqftTabSqft,
            ),
            CategorySummary(
                category = SummaryCategory.TON,
                entryCount = filteredTon.size,
                earnings = tonEarnings,
                shareFraction = tonShare,
                sharePercent = (tonShare * 100f).roundToInt(),
                totalTons = totalTons,
            ),
            CategorySummary(
                category = SummaryCategory.SLAB,
                entryCount = filteredSlab.size,
                earnings = slabEarnings,
                shareFraction = slabShare,
                sharePercent = (slabShare * 100f).roundToInt(),
                totalSqft = slabTabSqft,
                totalSlabs = totalSlabs,
            ),
        )

        val dailyBreakdown = if (mode == SummaryPeriodMode.MONTH) {
            buildDailyBreakdown(filteredSqft, filteredTon, filteredSlab)
        } else {
            emptyList()
        }

        val monthlyBreakdown = if (mode == SummaryPeriodMode.YEAR) {
            buildMonthlyBreakdown(selectedYear, filteredSqft, filteredTon, filteredSlab)
        } else {
            emptyList()
        }

        val availableYears = buildSet {
            add(currentYear)
            add(selectedYear)
            sqftEntries.forEach { extractYear(it.date)?.let(this::add) }
            tonEntries.forEach { extractYear(it.date)?.let(this::add) }
            slabEntries.forEach { extractYear(it.date)?.let(this::add) }
        }.sortedDescending()

        return PeriodSummaryReport(
            mode = mode,
            selectedMonth = selectedMonth,
            selectedYear = selectedYear,
            totalEarnings = totalEarnings,
            totalEntries = totalEntries,
            activeDays = activeDays,
            avgPerActiveDay = avgPerActiveDay,
            avgPerEntry = avgPerEntry,
            totalTons = totalTons,
            sqftTabSqft = sqftTabSqft,
            slabTabSqft = slabTabSqft,
            totalSqft = totalSqft,
            totalSlabs = totalSlabs,
            categories = categories,
            dailyBreakdown = dailyBreakdown,
            monthlyBreakdown = monthlyBreakdown,
            availableYears = availableYears,
        )
    }

    private fun buildDailyBreakdown(
        sqftEntries: List<WorkEntryEntity>,
        tonEntries: List<TonEntryEntity>,
        slabEntries: List<SlabEntryEntity>,
    ): List<DailySummaryRow> {
        val map = mutableMapOf<String, MutableAccumulator>()
        sqftEntries.forEach { e ->
            if (e.date.isBlank()) return@forEach
            val acc = map.getOrPut(e.date) { MutableAccumulator() }
            acc.entries += 1
            acc.earnings += e.totalAmount.safeFinite()
            acc.sqft += e.sqftLoad.safeFinite()
        }
        tonEntries.forEach { e ->
            if (e.date.isBlank()) return@forEach
            val acc = map.getOrPut(e.date) { MutableAccumulator() }
            acc.entries += 1
            acc.earnings += e.totalAmount.safeFinite()
            acc.tons += e.weightTons.safeFinite()
        }
        slabEntries.forEach { e ->
            if (e.date.isBlank()) return@forEach
            val acc = map.getOrPut(e.date) { MutableAccumulator() }
            acc.entries += 1
            acc.earnings += e.totalAmount.safeFinite()
            acc.sqft += e.totalSqft.safeFinite()
            acc.slabs += e.slabCount
        }
        return map.entries
            .sortedByDescending { it.key }
            .map { (date, acc) ->
                DailySummaryRow(
                    date = date,
                    entryCount = acc.entries,
                    totalEarnings = acc.earnings,
                    totalTons = acc.tons,
                    totalSqft = acc.sqft,
                    totalSlabs = acc.slabs,
                )
            }
    }

    private fun buildMonthlyBreakdown(
        year: Int,
        sqftEntries: List<WorkEntryEntity>,
        tonEntries: List<TonEntryEntity>,
        slabEntries: List<SlabEntryEntity>,
    ): List<MonthlyBreakdownRow> {
        val buckets = (1..12).associateWith { MutableAccumulator() }
        sqftEntries.forEach { e ->
            val month = extractMonth(e.date) ?: return@forEach
            val acc = buckets[month] ?: return@forEach
            acc.entries += 1
            acc.earnings += e.totalAmount.safeFinite()
            acc.sqft += e.sqftLoad.safeFinite()
        }
        tonEntries.forEach { e ->
            val month = extractMonth(e.date) ?: return@forEach
            val acc = buckets[month] ?: return@forEach
            acc.entries += 1
            acc.earnings += e.totalAmount.safeFinite()
            acc.tons += e.weightTons.safeFinite()
        }
        slabEntries.forEach { e ->
            val month = extractMonth(e.date) ?: return@forEach
            val acc = buckets[month] ?: return@forEach
            acc.entries += 1
            acc.earnings += e.totalAmount.safeFinite()
            acc.sqft += e.totalSqft.safeFinite()
            acc.slabs += e.slabCount
        }

        val maxEarnings = buckets.values.maxOfOrNull { it.earnings } ?: 0.0
        return (1..12).map { month ->
            val acc = buckets.getValue(month)
            val fraction = if (maxEarnings > 0.0) {
                (acc.earnings / maxEarnings).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }
            MonthlyBreakdownRow(
                monthOneBased = month,
                isoMonth = DateUtils.buildIsoMonth(year, month),
                entryCount = acc.entries,
                totalEarnings = acc.earnings,
                totalTons = acc.tons,
                totalSqft = acc.sqft,
                totalSlabs = acc.slabs,
                barFraction = fraction,
                isMax = maxEarnings > 0.0 && acc.earnings == maxEarnings,
            )
        }
    }

    private fun extractYear(isoDate: String): Int? =
        isoDate.take(4).toIntOrNull()?.takeIf { it in 2000..2100 }

    private fun extractMonth(isoDate: String): Int? {
        val parts = isoDate.split("-")
        return parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..12 }
    }

    private fun safeFraction(part: Double, total: Double): Float {
        if (!part.isFinite() || !total.isFinite() || total <= 0.0 || part <= 0.0) return 0f
        return (part / total).toFloat().coerceIn(0f, 1f)
    }

    private fun Double.safeFinite(): Double = if (isFinite()) this else 0.0

    private class MutableAccumulator(
        var entries: Int = 0,
        var earnings: Double = 0.0,
        var tons: Double = 0.0,
        var sqft: Double = 0.0,
        var slabs: Int = 0,
    )
}
