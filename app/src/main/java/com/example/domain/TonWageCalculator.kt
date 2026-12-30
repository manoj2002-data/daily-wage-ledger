package com.example.domain

data class TonWageCalculation(
    val weightTons: Double,
    val ratePerTon: Double,
    val totalAmount: Double,
    val perPersonWage: Double,
)

object TonWageCalculator {

    fun calculate(
        weightTons: Double,
        ratePerTon: Double,
        numberOfPeople: Int,
    ): TonWageCalculation {
        val safeTons = if (weightTons.isFinite() && weightTons > 0.0) weightTons else 0.0
        val safeRate = if (ratePerTon.isFinite() && ratePerTon > 0.0) ratePerTon else 0.0
        val safePeople = if (numberOfPeople >= 1) numberOfPeople else 1
        val total = safeTons * safeRate
        val perPerson = if (total > 0.0) total / safePeople else 0.0

        return TonWageCalculation(
            weightTons = safeTons,
            ratePerTon = safeRate,
            totalAmount = total,
            perPersonWage = perPerson,
        )
    }

    /** Format tons preserving up to 3 decimal digits (e.g. 1.5, 2.75, 12.125, or 4). */
    fun formatTons(tons: Double): String {
        return WageCalculator.formatIndianNumber(tons, maxDecimals = 3)
    }
}
