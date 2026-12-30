package com.example.domain

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.SlabEntryEntity
import com.example.data.TonEntryEntity
import com.example.data.WorkEntryEntity
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.summaryStringsFor
import com.example.ui.i18n.vehicleLocationStringsFor

object WhatsAppSharer {

    fun openWhatsApp(context: Context, message: String) {
        val waUri = Uri.parse("https://wa.me/?text=${Uri.encode(message)}")
        val waIntent = Intent(Intent.ACTION_VIEW, waUri)
        runCatching {
            context.startActivity(waIntent)
        }.onFailure {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            runCatching {
                context.startActivity(Intent.createChooser(fallback, "Share via WhatsApp"))
            }
        }
    }

    fun formatSqftEntry(entry: WorkEntryEntity, s: AppStrings): String = buildString {
        val vl = vehicleLocationStringsFor(s.language)
        appendLine("*${s.appName} — ${s.tabSqft}*")
        appendLine("📅 ${s.colDate}: ${entry.date}")
        if (entry.driverName.isNotBlank()) appendLine("👤 ${s.colDriver}: ${entry.driverName}")
        if (entry.vehicleNumber.isNotBlank()) appendLine("🚛 ${vl.vehicleNoLabel}: ${entry.vehicleNumber}")
        appendLine("📏 ${s.colSqft}: ${WageCalculator.formatIndianNumber(entry.sqftLoad)} sq.ft")
        if (entry.loadingPlace.isNotBlank()) appendLine("⬆️ ${s.colLoading}: ${entry.loadingPlace}")
        if (entry.shopName.isNotBlank()) appendLine("🏪 ${s.colShop}: ${entry.shopName}")
        if (entry.unloadingPlace.isNotBlank()) appendLine("⬇️ ${s.colUnloading}: ${entry.unloadingPlace}")
        appendLine("💰 ${s.colRate}: ${WageCalculator.formatInr(entry.ratePerSqft)}/sq.ft")
        appendLine("✅ *${s.totalAmountLabel}: ${WageCalculator.formatInr(entry.totalAmount)}*")
        appendLine("👥 ${s.colPeople}: ${entry.numberOfPeople}")
        append("💵 *${s.perPersonWageLabel}: ${WageCalculator.formatInr(entry.perPersonWage)}*")
    }

    fun formatSqftSummary(
        entries: List<WorkEntryEntity>,
        filterLabel: String,
        s: AppStrings,
    ): String {
        val totalSqft = entries.sumOf { it.sqftLoad }
        val totalAmount = entries.sumOf { it.totalAmount }
        return buildString {
            appendLine("*${s.appName} — ${s.tabSqft} (${filterLabel})*")
            appendLine("${s.entries}: ${entries.size}")
            appendLine("${s.totalSqft}: ${WageCalculator.formatIndianNumber(totalSqft)} sq.ft")
            appendLine("*${s.totalAmount}: ${WageCalculator.formatInr(totalAmount)}*")
            appendLine("──────────────")
            entries.take(15).forEach { e ->
                val placeSummary = listOfNotNull(
                    e.loadingPlace.takeIf { it.isNotBlank() },
                    e.unloadingPlace.takeIf { it.isNotBlank() },
                ).joinToString(" → ")
                val driverPart = if (e.driverName.isNotBlank()) " | ${e.driverName}" else ""
                val vehiclePart = if (e.vehicleNumber.isNotBlank()) " (${e.vehicleNumber})" else ""
                val placePart = if (placeSummary.isNotBlank()) " | $placeSummary" else ""
                appendLine(
                    "• ${e.date}$driverPart$vehiclePart: ${WageCalculator.formatIndianNumber(e.sqftLoad)} sq.ft × ${WageCalculator.formatInr(e.ratePerSqft)} = ${WageCalculator.formatInr(e.totalAmount)} (${e.numberOfPeople}p → ${WageCalculator.formatInr(e.perPersonWage)})$placePart"
                )
            }
            if (entries.size > 15) {
                append("… (+${entries.size - 15} more)")
            }
        }.trim()
    }

    fun formatTonEntry(entry: TonEntryEntity, s: AppStrings): String = buildString {
        val vl = vehicleLocationStringsFor(s.language)
        appendLine("*${s.appName} — ${s.tabTon}*")
        appendLine("📅 ${s.colDate}: ${entry.date}")
        if (entry.driverName.isNotBlank()) appendLine("👤 ${s.colDriver}: ${entry.driverName}")
        if (entry.vehicleNumber.isNotBlank()) appendLine("🚛 ${vl.vehicleNoLabel}: ${entry.vehicleNumber}")
        appendLine("⚖️ ${s.colTons}: ${TonWageCalculator.formatTons(entry.weightTons)} tons")
        appendLine("💰 ${s.colRatePerTon}: ${WageCalculator.formatInr(entry.ratePerTon)}/ton")
        if (entry.loadingPlace.isNotBlank()) appendLine("⬆️ ${s.colLoading}: ${entry.loadingPlace}")
        if (entry.shopName.isNotBlank()) appendLine("🏪 ${s.colShop}: ${entry.shopName}")
        if (entry.unloadingPlace.isNotBlank()) appendLine("⬇️ ${s.colUnloading}: ${entry.unloadingPlace}")
        appendLine("✅ *${s.totalAggregateLabel}: ${WageCalculator.formatInr(entry.totalAmount)}*")
        appendLine("👥 ${s.colPeople}: ${entry.numberOfPeople}")
        append("💵 *${s.perPersonWageLabel}: ${WageCalculator.formatInr(entry.perPersonWage)}*")
    }

    fun formatTonSummary(
        entries: List<TonEntryEntity>,
        filterLabel: String,
        s: AppStrings,
    ): String {
        val totalTons = entries.sumOf { it.weightTons }
        val totalAmount = entries.sumOf { it.totalAmount }
        return buildString {
            appendLine("*${s.appName} — ${s.tabTon} (${filterLabel})*")
            appendLine("${s.entries}: ${entries.size}")
            appendLine("${s.totalTons}: ${TonWageCalculator.formatTons(totalTons)} tons")
            appendLine("*${s.aggregateTotal}: ${WageCalculator.formatInr(totalAmount)}*")
            appendLine("──────────────")
            entries.take(15).forEach { e ->
                val driverPart = if (e.driverName.isNotBlank()) " | ${e.driverName}" else ""
                val vehiclePart = if (e.vehicleNumber.isNotBlank()) " (${e.vehicleNumber})" else ""
                appendLine(
                    "• ${e.date}$driverPart$vehiclePart: ${TonWageCalculator.formatTons(e.weightTons)}t × ${WageCalculator.formatInr(e.ratePerTon)} = ${WageCalculator.formatInr(e.totalAmount)} (${e.numberOfPeople}p → ${WageCalculator.formatInr(e.perPersonWage)})"
                )
            }
            if (entries.size > 15) {
                append("… (+${entries.size - 15} more)")
            }
        }.trim()
    }

    fun formatSlabEntry(entry: SlabEntryEntity, s: AppStrings): String = buildString {
        val vl = vehicleLocationStringsFor(s.language)
        appendLine("*${s.appName} — ${s.tabSlab}*")
        appendLine("📅 ${s.colDate}: ${entry.date}")
        if (entry.driverName.isNotBlank()) appendLine("👤 ${s.colDriver}: ${entry.driverName}")
        if (entry.vehicleNumber.isNotBlank()) appendLine("🚛 ${vl.vehicleNoLabel}: ${entry.vehicleNumber}")
        if (entry.materialName.isNotBlank()) appendLine("🪨 ${s.colMaterial}: ${entry.materialName}")
        appendLine(
            "📐 ${s.colDimensions}: ${SlabWageCalculator.formatDimensionLabel(entry.width, entry.height, entry.dimensionUnit)} × ${entry.slabCount} = ${WageCalculator.formatIndianNumber(entry.totalSqft)} sq.ft"
        )
        appendLine("💰 ${s.colRateMode}: ${SlabWageCalculator.formatRateModeLabel(entry.manualRate, entry.rateMode)}")
        if (entry.loadingPlace.isNotBlank()) appendLine("⬆️ ${s.colLoading}: ${entry.loadingPlace}")
        if (entry.shopName.isNotBlank()) appendLine("🏪 ${s.colShop}: ${entry.shopName}")
        if (entry.unloadingPlace.isNotBlank()) appendLine("⬇️ ${s.colUnloading}: ${entry.unloadingPlace}")
        appendLine("✅ *${s.totalAggregateLabel}: ${WageCalculator.formatInr(entry.totalAmount)}*")
        appendLine("👥 ${s.colPeople}: ${entry.numberOfPeople}")
        append("💵 *${s.perPersonWageLabel}: ${WageCalculator.formatInr(entry.perPersonWage)}*")
    }

    fun formatSlabSummary(
        entries: List<SlabEntryEntity>,
        filterLabel: String,
        s: AppStrings,
    ): String {
        val totalSlabs = entries.sumOf { it.slabCount }
        val totalSqft = entries.sumOf { it.totalSqft }
        val totalAmount = entries.sumOf { it.totalAmount }
        return buildString {
            appendLine("*${s.appName} — ${s.tabSlab} (${filterLabel})*")
            appendLine("${s.entries}: ${entries.size} | ${s.totalSlabs}: $totalSlabs")
            appendLine("${s.totalSqft}: ${WageCalculator.formatIndianNumber(totalSqft)} sq.ft")
            appendLine("*${s.aggregateTotal}: ${WageCalculator.formatInr(totalAmount)}*")
            appendLine("──────────────")
            entries.take(15).forEach { e ->
                val matPart = if (e.materialName.isNotBlank()) " (${e.materialName})" else ""
                val vehiclePart = if (e.vehicleNumber.isNotBlank()) " [${e.vehicleNumber}]" else ""
                appendLine(
                    "• ${e.date}$matPart$vehiclePart: ${e.slabCount} slabs (${WageCalculator.formatIndianNumber(e.totalSqft)} sq.ft) = ${WageCalculator.formatInr(e.totalAmount)} (${e.numberOfPeople}p → ${WageCalculator.formatInr(e.perPersonWage)})"
                )
            }
            if (entries.size > 15) {
                append("… (+${entries.size - 15} more)")
            }
        }.trim()
    }

    fun formatPeriodSummary(
        report: PeriodSummaryReport,
        periodLabel: String,
        s: AppStrings,
    ): String {
        val ss = summaryStringsFor(s.language)
        return buildString {
            appendLine("*${s.appName} — ${ss.whatsappHeader}*")
            appendLine("📅 $periodLabel")
            appendLine("──────────────")
            appendLine("💰 *${ss.totalEarnings}: ${WageCalculator.formatInr(report.totalEarnings)}*")
            appendLine("⚖️ ${ss.totalTonnage}: ${TonWageCalculator.formatTons(report.totalTons)} ${ss.tonsUnit}")
            appendLine("📏 ${ss.totalSqftCombined}: ${WageCalculator.formatIndianNumber(report.totalSqft)} ${ss.sqftUnit}")
            if (report.slabTabSqft > 0.0 || report.totalSlabs > 0) {
                appendLine(
                    "   (${ss.sqftTabLabel}: ${WageCalculator.formatIndianNumber(report.sqftTabSqft)} + ${ss.slabTabLabel}: ${WageCalculator.formatIndianNumber(report.slabTabSqft)} | ${report.totalSlabs} ${ss.slabsUnit})"
                )
            }
            appendLine("📋 ${ss.entriesLabel}: ${report.totalEntries} | ${ss.activeDaysLabel}: ${report.activeDays}")
            if (report.activeDays > 0) {
                appendLine("📊 ${ss.avgPerDayLabel}: ${WageCalculator.formatInr(report.avgPerActiveDay)}")
            }
            appendLine("──────────────")
            appendLine("*${ss.breakdownHeading}:*")
            report.categories.forEach { cat ->
                val label = when (cat.category) {
                    SummaryCategory.SQFT -> s.tabSqft
                    SummaryCategory.TON -> s.tabTon
                    SummaryCategory.SLAB -> s.tabSlab
                }
                val qty = when (cat.category) {
                    SummaryCategory.SQFT -> "${WageCalculator.formatIndianNumber(cat.totalSqft)} ${ss.sqftUnit}"
                    SummaryCategory.TON -> "${TonWageCalculator.formatTons(cat.totalTons)} ${ss.tonsUnit}"
                    SummaryCategory.SLAB -> "${cat.totalSlabs} ${ss.slabsUnit} / ${WageCalculator.formatIndianNumber(cat.totalSqft)} ${ss.sqftUnit}"
                }
                appendLine(
                    "• $label: ${WageCalculator.formatInr(cat.earnings)} (${cat.sharePercent}%) — ${cat.entryCount} ${ss.entriesLabel}, $qty"
                )
            }
        }.trim()
    }
}
