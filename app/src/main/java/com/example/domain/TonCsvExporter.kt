package com.example.domain

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.TonEntryEntity
import java.io.File
import java.util.Locale

object TonCsvExporter {

    /**
     * Generates a UTF-8 BOM-prefixed CSV for Ton-Wise entries so Excel opens INR symbols cleanly.
     * Escapes potential formula-injection prefixes (=, +, -, @).
     */
    fun buildCsvContent(entries: List<TonEntryEntity>): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append(
            "Date (YYYY-MM-DD),Driver Name,Vehicle No.,Tons,Rate/Ton (INR),Loading Place,Shop Name,Unloading Place,Total (INR),No. of People,Per Person (INR)\r\n"
        )

        var totalTons = 0.0
        var totalAmount = 0.0

        entries.forEach { entry ->
            totalTons += entry.weightTons
            totalAmount += entry.totalAmount

            sb.append(escapeCsv(entry.date)).append(',')
            sb.append(escapeCsv(entry.driverName)).append(',')
            sb.append(escapeCsv(entry.vehicleNumber)).append(',')
            sb.append(formatCsvNumber(entry.weightTons, maxDecimals = 3)).append(',')
            sb.append(formatCsvNumber(entry.ratePerTon, maxDecimals = 2)).append(',')
            sb.append(escapeCsv(entry.loadingPlace)).append(',')
            sb.append(escapeCsv(entry.shopName)).append(',')
            sb.append(escapeCsv(entry.unloadingPlace)).append(',')
            sb.append(formatCsvNumber(entry.totalAmount, maxDecimals = 2)).append(',')
            sb.append(entry.numberOfPeople).append(',')
            sb.append(formatCsvNumber(entry.perPersonWage, maxDecimals = 2)).append("\r\n")
        }

        if (entries.isNotEmpty()) {
            sb.append("TOTAL,")
            sb.append("${entries.size} entries,")
            sb.append(',')
            sb.append(formatCsvNumber(totalTons, maxDecimals = 3)).append(',')
            sb.append(",,,,")
            sb.append(formatCsvNumber(totalAmount, maxDecimals = 2)).append(',')
            sb.append(",\r\n")
        }

        return sb.toString()
    }

    fun suggestedFileName(filterLabel: String): String {
        val sanitized = filterLabel
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifEmpty { "all" }
        return "loadwage_tonwise_${sanitized}_${DateUtils.todayIso()}.csv"
    }

    fun writeCsvToUri(context: Context, uri: Uri, entries: List<TonEntryEntity>): Result<Unit> {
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
        entries: List<TonEntryEntity>,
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
                putExtra(Intent.EXTRA_SUBJECT, "LoadWage Ton-Wise Sheet ($filterLabel)")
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

    private fun formatCsvNumber(value: Double, maxDecimals: Int): String {
        return String.format(Locale.US, "%.${maxDecimals}f", value).trimEnd('0').trimEnd('.')
    }
}
