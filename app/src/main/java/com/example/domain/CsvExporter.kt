package com.example.domain

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.WorkEntryEntity
import java.io.File
import java.util.Locale

object CsvExporter {

    /**
     * Generates a UTF-8 BOM-prefixed CSV so Microsoft Excel opens ₹ symbols cleanly without garbling.
     * Also guards against CSV formula injection by prefixing cells starting with =, +, -, or @ with a single quote.
     */
    fun buildCsvContent(entries: List<WorkEntryEntity>): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append(
            "Date (YYYY-MM-DD),Driver Name,Vehicle No.,Sq.ft,Loading Place,Shop Name,Unloading Place,Rate (INR/sq.ft),Total (INR),No. of People,Per Person (INR)\r\n"
        )

        var totalSqft = 0.0
        var totalAmount = 0.0

        entries.forEach { entry ->
            totalSqft += entry.sqftLoad
            totalAmount += entry.totalAmount

            sb.append(escapeCsv(entry.date)).append(',')
            sb.append(escapeCsv(entry.driverName)).append(',')
            sb.append(escapeCsv(entry.vehicleNumber)).append(',')
            sb.append(formatCsvNumber(entry.sqftLoad)).append(',')
            sb.append(escapeCsv(entry.loadingPlace)).append(',')
            sb.append(escapeCsv(entry.shopName)).append(',')
            sb.append(escapeCsv(entry.unloadingPlace)).append(',')
            sb.append(formatCsvNumber(entry.ratePerSqft)).append(',')
            sb.append(formatCsvNumber(entry.totalAmount)).append(',')
            sb.append(entry.numberOfPeople).append(',')
            sb.append(formatCsvNumber(entry.perPersonWage)).append("\r\n")
        }

        if (entries.isNotEmpty()) {
            sb.append("TOTAL,")
            sb.append("${entries.size} entries,")
            sb.append(',')
            sb.append(formatCsvNumber(totalSqft)).append(',')
            sb.append(",,,,")
            sb.append(formatCsvNumber(totalAmount)).append(',')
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
        return "loadwage_${sanitized}_${DateUtils.todayIso()}.csv"
    }

    fun writeCsvToUri(context: Context, uri: Uri, entries: List<WorkEntryEntity>): Result<Unit> {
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
        entries: List<WorkEntryEntity>,
        filterLabel: String,
    ): Result<Intent> {
        return runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val fileName = suggestedFileName(filterLabel)
            val file = File(exportDir, fileName)
            file.writeText(buildCsvContent(entries), Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )

            Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "LoadWage Sheet ($filterLabel)")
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
