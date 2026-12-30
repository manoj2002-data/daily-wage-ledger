package com.example.domain

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.SlabEntryEntity
import java.io.File
import java.util.Locale

object SlabCsvExporter {

    /**
     * Generates a UTF-8 BOM-prefixed CSV for Slab / Italian entries with formula-injection protection.
     * Exact 14 columns matching the Slab / Italian table (excluding actions).
     */
    fun buildCsvContent(entries: List<SlabEntryEntity>): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append(
            "Date (YYYY-MM-DD),Driver Name,Vehicle No.,Material,W x H (Unit),Slabs,Total Sq.ft,Rate (Mode),Loading Place,Shop Name,Unloading Place,Total (INR),No. of People,Per Person (INR)\r\n"
        )

        var totalSlabs = 0
        var totalSqft = 0.0
        var totalAmount = 0.0

        entries.forEach { entry ->
            totalSlabs += entry.slabCount
            totalSqft += entry.totalSqft
            totalAmount += entry.totalAmount

            val dimLabel = "${formatCsvNumber(entry.width)} x ${formatCsvNumber(entry.height)} (${entry.dimensionUnit})"
            val modeSuffix = SlabRateMode.fromCode(entry.rateMode).suffix
            val rateLabel = "${formatCsvNumber(entry.manualRate)}$modeSuffix"

            sb.append(escapeCsv(entry.date)).append(',')
            sb.append(escapeCsv(entry.driverName)).append(',')
            sb.append(escapeCsv(entry.vehicleNumber)).append(',')
            sb.append(escapeCsv(entry.materialName)).append(',')
            sb.append(escapeCsv(dimLabel)).append(',')
            sb.append(entry.slabCount).append(',')
            sb.append(formatCsvNumber(entry.totalSqft)).append(',')
            sb.append(escapeCsv(rateLabel)).append(',')
            sb.append(escapeCsv(entry.loadingPlace)).append(',')
            sb.append(escapeCsv(entry.shopName)).append(',')
            sb.append(escapeCsv(entry.unloadingPlace)).append(',')
            sb.append(formatCsvNumber(entry.totalAmount)).append(',')
            sb.append(entry.numberOfPeople).append(',')
            sb.append(formatCsvNumber(entry.perPersonWage)).append("\r\n")
        }

        if (entries.isNotEmpty()) {
            // 14 columns: [0]=TOTAL, [1]=entries, [2]=vehicle, [3]=mat, [4]=dim, [5]=slabs, [6]=sqft, [7..10]=empty, [11]=total, [12..13]=empty
            sb.append("TOTAL,")
            sb.append("${entries.size} entries,")
            sb.append(",,,") // col 2, 3, 4 empty
            sb.append(totalSlabs).append(',') // col 5
            sb.append(formatCsvNumber(totalSqft)).append(',') // col 6
            sb.append(",,,,") // col 7, 8, 9, 10 empty
            sb.append(formatCsvNumber(totalAmount)).append(',') // col 11
            sb.append(",\r\n") // col 12, col 13 empty
        }

        return sb.toString()
    }

    fun suggestedFileName(filterLabel: String): String {
        val sanitized = filterLabel
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifEmpty { "all" }
        return "loadwage_slab_italian_${sanitized}_${DateUtils.todayIso()}.csv"
    }

    fun writeCsvToUri(context: Context, uri: Uri, entries: List<SlabEntryEntity>): Result<Unit> {
        return runCatching {
            val csv = buildCsvContent(entries)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(csv.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Unable to open output stream for URI")
        }
    }

    fun createShareIntent(
        context: Context,
        entries: List<SlabEntryEntity>,
        filterLabel: String,
    ): Result<Intent> {
        return runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, suggestedFileName(filterLabel))
            file.writeText(buildCsvContent(entries), Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )

            Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "LoadWage Slab / Italian Sheet ($filterLabel)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    private fun escapeCsv(raw: String): String {
        val trimmed = raw.trim()
        val safe = if (trimmed.isNotEmpty() && trimmed[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$trimmed"
        } else {
            trimmed
        }
        return if (safe.contains(',') || safe.contains('"') || safe.contains('\n') || safe.contains('\r')) {
            "\"${safe.replace("\"", "\"\"")}\""
        } else {
            safe
        }
    }

    private fun formatCsvNumber(value: Double): String {
        return String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}
