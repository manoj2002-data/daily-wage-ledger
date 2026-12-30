package com.example.domain

enum class DimensionUnit(val code: String, val label: String) {
    FEET("ft", "Feet (ft)"),
    INCHES("in", "Inches (in)");

    companion object {
        fun fromCode(code: String): DimensionUnit =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: FEET
    }
}

enum class SlabRateMode(val code: String, val label: String, val suffix: String) {
    PER_SQFT("SQFT", "Per Sq.ft", "/sq.ft"),
    PER_SLAB("SLAB", "Per Slab", "/slab");

    companion object {
        fun fromCode(code: String): SlabRateMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PER_SQFT
    }
}

data class SlabWageCalculation(
    val areaPerSlabSqft: Double,
    val totalSqft: Double,
    val totalAmount: Double,
    val perPersonWage: Double,
)

object SlabWageCalculator {

    fun calculate(
        width: Double,
        height: Double,
        unit: DimensionUnit,
        slabCount: Int,
        rateMode: SlabRateMode,
        manualRate: Double,
        numberOfPeople: Int,
    ): SlabWageCalculation {
        val safeWidth = if (width.isFinite() && width > 0.0) width else 0.0
        val safeHeight = if (height.isFinite() && height > 0.0) height else 0.0
        val safeSlabs = if (slabCount >= 1) slabCount else 1
        val safeRate = if (manualRate.isFinite() && manualRate > 0.0) manualRate else 0.0
        val safePeople = if (numberOfPeople >= 1) numberOfPeople else 1

        val rawArea = safeWidth * safeHeight
        val areaPerSlab = when (unit) {
            DimensionUnit.FEET -> rawArea
            DimensionUnit.INCHES -> rawArea / 144.0
        }
        val totalSqft = areaPerSlab * safeSlabs
        val totalAmount = when (rateMode) {
            SlabRateMode.PER_SQFT -> totalSqft * safeRate
            SlabRateMode.PER_SLAB -> safeSlabs * safeRate
        }
        val perPersonWage = if (totalAmount > 0.0) totalAmount / safePeople else 0.0

        return SlabWageCalculation(
            areaPerSlabSqft = areaPerSlab,
            totalSqft = totalSqft,
            totalAmount = totalAmount,
            perPersonWage = perPersonWage,
        )
    }

    fun formatDimensionLabel(width: Double, height: Double, unitCode: String): String {
        val w = WageCalculator.formatPlainDecimal(width)
        val h = WageCalculator.formatPlainDecimal(height)
        val unit = DimensionUnit.fromCode(unitCode).code
        return "$w × $h ($unit)"
    }

    fun formatRateModeLabel(rate: Double, rateModeCode: String): String {
        val mode = SlabRateMode.fromCode(rateModeCode)
        return "${WageCalculator.formatInr(rate)}${mode.suffix}"
    }
}
