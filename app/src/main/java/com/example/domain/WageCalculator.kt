package com.example.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

enum class RateRule {
    NONE,
    LOADING_ONLY,
    UNLOADING_ONLY,
    BOTH,
}

data class WageCalculation(
    val rateRule: RateRule,
    val ratePerSqft: Double,
    val totalAmount: Double,
    val perPersonWage: Double,
)

object WageCalculator {

    fun calculate(
        sqft: Double,
        loadingPlace: String,
        unloadingPlace: String,
        numberOfPeople: Int,
    ): WageCalculation {
        val hasLoading = loadingPlace.trim().isNotEmpty()
        val hasUnloading = unloadingPlace.trim().isNotEmpty()

        val rateRule = when {
            hasLoading && hasUnloading -> RateRule.BOTH
            hasLoading -> RateRule.LOADING_ONLY
            hasUnloading -> RateRule.UNLOADING_ONLY
            else -> RateRule.NONE
        }

        val rate = when (rateRule) {
            RateRule.BOTH -> 2.0
            RateRule.LOADING_ONLY, RateRule.UNLOADING_ONLY -> 1.0
            RateRule.NONE -> 0.0
        }

        val safeSqft = if (sqft.isFinite() && sqft > 0.0) sqft else 0.0
        val safePeople = if (numberOfPeople >= 1) numberOfPeople else 1
        val total = safeSqft * rate
        val perPerson = if (total > 0.0) total / safePeople else 0.0

        return WageCalculation(
            rateRule = rateRule,
            ratePerSqft = rate,
            totalAmount = total,
            perPersonWage = perPerson,
        )
    }

    /** Formats a number using Indian digit grouping (e.g. 1,23,456 or 1,250.50). */
    fun formatIndianNumber(value: Double, maxDecimals: Int = 2): String {
        if (!value.isFinite()) return "0"
        val isWhole = abs(value - value.toLong().toDouble()) < 0.005
        val rounded = if (isWhole) value.toLong().toDouble() else value
        val negative = rounded < 0
        val absVal = abs(rounded)

        val formatted = if (isWhole || maxDecimals == 0) {
            formatIndianInteger(Math.round(absVal))
        } else {
            val decStr = String.format(Locale.US, "%.${maxDecimals}f", absVal)
            val parts = decStr.split(".")
            val intPart = parts[0].toLongOrNull() ?: 0L
            val fracRaw = parts.getOrNull(1).orEmpty().trimEnd('0')
            val grouped = formatIndianInteger(intPart)
            if (fracRaw.isEmpty()) grouped else "$grouped.$fracRaw"
        }
        return if (negative) "-$formatted" else formatted
    }

    private fun formatIndianInteger(number: Long): String {
        val s = number.toString()
        if (s.length <= 3) return s
        val lastThree = s.substring(s.length - 3)
        val remaining = s.substring(0, s.length - 3)
        val sb = StringBuilder()
        var count = 0
        for (i in remaining.length - 1 downTo 0) {
            sb.append(remaining[i])
            count++
            if (count % 2 == 0 && i != 0) {
                sb.append(',')
            }
        }
        return "${sb.reverse()},$lastThree"
    }

    fun formatInr(amount: Double, alwaysShowDecimals: Boolean = false): String {
        if (!amount.isFinite()) return "₹0"
        val negative = amount < 0
        val absAmount = abs(amount)
        val isWhole = abs(absAmount - Math.round(absAmount).toDouble()) < 0.005

        val formatted = if (!alwaysShowDecimals && isWhole) {
            formatIndianInteger(Math.round(absAmount))
        } else {
            val decStr = String.format(Locale.US, "%.2f", absAmount)
            val parts = decStr.split(".")
            val intPart = parts[0].toLongOrNull() ?: 0L
            val frac = parts.getOrNull(1) ?: "00"
            "${formatIndianInteger(intPart)}.$frac"
        }
        return if (negative) "-₹$formatted" else "₹$formatted"
    }

    fun formatPlainDecimal(value: Double): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        val df = DecimalFormat("0.##", symbols)
        return df.format(value)
    }
}

object DateUtils {
    private const val ISO_DATE_PATTERN = "yyyy-MM-dd"
    private const val ISO_MONTH_PATTERN = "yyyy-MM"
    private const val DISPLAY_MONTH_PATTERN = "MMMM yyyy"
    private const val SHORT_MONTH_PATTERN = "MMM"

    fun todayIso(): String {
        val sdf = SimpleDateFormat(ISO_DATE_PATTERN, Locale.US)
        return sdf.format(Date())
    }

    fun currentMonthIso(): String {
        val sdf = SimpleDateFormat(ISO_MONTH_PATTERN, Locale.US)
        return sdf.format(Date())
    }

    /** Convert UTC millis returned by Material 3 DatePicker into local-style YYYY-MM-DD string. */
    fun utcMillisToIsoDate(utcMillis: Long): String {
        val sdf = SimpleDateFormat(ISO_DATE_PATTERN, Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(utcMillis))
    }

    /** Convert YYYY-MM-DD string into UTC midnight millis for Material 3 DatePicker initial selection. */
    fun isoDateToUtcMillis(isoDate: String): Long? {
        return try {
            val sdf = SimpleDateFormat(ISO_DATE_PATTERN, Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            sdf.parse(isoDate)?.time
        } catch (_: Exception) {
            null
        }
    }

    fun shiftIsoDate(isoDate: String, deltaDays: Int): String {
        return try {
            val sdf = SimpleDateFormat(ISO_DATE_PATTERN, Locale.US)
            val parsed = sdf.parse(isoDate) ?: Date()
            val cal = Calendar.getInstance()
            cal.time = parsed
            cal.add(Calendar.DAY_OF_MONTH, deltaDays)
            sdf.format(cal.time)
        } catch (_: Exception) {
            todayIso()
        }
    }

    fun shiftIsoMonth(isoMonth: String, deltaMonths: Int): String {
        return try {
            val sdf = SimpleDateFormat(ISO_MONTH_PATTERN, Locale.US)
            val parsed = sdf.parse(isoMonth) ?: Date()
            val cal = Calendar.getInstance()
            cal.time = parsed
            cal.add(Calendar.MONTH, deltaMonths)
            sdf.format(cal.time)
        } catch (_: Exception) {
            currentMonthIso()
        }
    }

    fun formatMonthDisplay(isoMonth: String): String {
        return try {
            val parser = SimpleDateFormat(ISO_MONTH_PATTERN, Locale.US)
            val formatter = SimpleDateFormat(DISPLAY_MONTH_PATTERN, Locale.getDefault())
            val parsed = parser.parse(isoMonth) ?: return isoMonth
            formatter.format(parsed)
        } catch (_: Exception) {
            isoMonth
        }
    }

    fun shortMonthNames(): List<String> {
        val formatter = SimpleDateFormat(SHORT_MONTH_PATTERN, Locale.getDefault())
        val cal = Calendar.getInstance()
        return (0..11).map { monthIndex ->
            cal.set(Calendar.YEAR, 2026)
            cal.set(Calendar.MONTH, monthIndex)
            cal.set(Calendar.DAY_OF_MONTH, 1)
            formatter.format(cal.time)
        }
    }

    fun parseYearMonth(isoMonth: String): Pair<Int, Int> {
        val parts = isoMonth.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
        val month = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 12)
            ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)
        return year to month
    }

    fun buildIsoMonth(year: Int, monthOneBased: Int): String {
        return String.format(Locale.US, "%04d-%02d", year, monthOneBased.coerceIn(1, 12))
    }
}
