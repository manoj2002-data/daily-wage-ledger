package com.example

import com.example.data.SlabEntryEntity
import com.example.data.TonEntryEntity
import com.example.data.WorkEntryEntity
import com.example.domain.MonthlySummaryCalculator
import com.example.domain.SummaryCategory
import com.example.domain.SummaryPeriodMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthlySummaryCalculatorTest {

    private fun sqft(date: String, sqft: Double, amount: Double) = WorkEntryEntity(
        date = date,
        driverName = "Raju",
        sqftLoad = sqft,
        loadingPlace = "A",
        shopName = "S",
        unloadingPlace = "B",
        ratePerSqft = 2.0,
        totalAmount = amount,
        numberOfPeople = 2,
        perPersonWage = amount / 2.0,
    )

    private fun ton(date: String, tons: Double, amount: Double) = TonEntryEntity(
        date = date,
        driverName = "Mahesh",
        weightTons = tons,
        ratePerTon = 150.0,
        loadingPlace = "A",
        shopName = "S",
        unloadingPlace = "B",
        totalAmount = amount,
        numberOfPeople = 2,
        perPersonWage = amount / 2.0,
    )

    private fun slab(date: String, slabCount: Int, totalSqft: Double, amount: Double) = SlabEntryEntity(
        date = date,
        driverName = "Suresh",
        materialName = "Italian",
        dimensionUnit = "ft",
        width = 5.0,
        height = 4.0,
        slabCount = slabCount,
        areaPerSlabSqft = 20.0,
        totalSqft = totalSqft,
        rateMode = "SQFT",
        manualRate = 5.0,
        loadingPlace = "A",
        shopName = "S",
        unloadingPlace = "B",
        totalAmount = amount,
        numberOfPeople = 2,
        perPersonWage = amount / 2.0,
    )

    @Test
    fun monthModeAggregatesAcrossAllTabsAndExcludesOtherMonths() {
        val report = MonthlySummaryCalculator.calculate(
            sqftEntries = listOf(
                sqft("2026-12-05", sqft = 500.0, amount = 1000.0),
                sqft("2026-11-28", sqft = 300.0, amount = 600.0),
            ),
            tonEntries = listOf(
                ton("2026-12-05", tons = 10.5, amount = 1500.0),
                ton("2026-12-10", tons = 4.25, amount = 500.0),
                ton("2025-12-10", tons = 9.0, amount = 900.0),
            ),
            slabEntries = listOf(
                slab("2026-12-12", slabCount = 5, totalSqft = 100.0, amount = 2000.0),
            ),
            mode = SummaryPeriodMode.MONTH,
            selectedMonth = "2026-12",
            selectedYear = 2026,
            currentYear = 2026,
        )

        assertEquals(5000.0, report.totalEarnings, 0.001)
        assertEquals(4, report.totalEntries)
        assertEquals(3, report.activeDays) // Dec 5, Dec 10, Dec 12
        assertEquals(14.75, report.totalTons, 0.001)
        assertEquals(500.0, report.sqftTabSqft, 0.001)
        assertEquals(100.0, report.slabTabSqft, 0.001)
        assertEquals(600.0, report.totalSqft, 0.001)
        assertEquals(5, report.totalSlabs)

        // Category shares: 1000/5000 = 20%, 2000/5000 = 40%, 2000/5000 = 40%
        val sqftCat = report.categories.first { it.category == SummaryCategory.SQFT }
        val tonCat = report.categories.first { it.category == SummaryCategory.TON }
        val slabCat = report.categories.first { it.category == SummaryCategory.SLAB }
        assertEquals(20, sqftCat.sharePercent)
        assertEquals(40, tonCat.sharePercent)
        assertEquals(40, slabCat.sharePercent)

        // Daily breakdown sorted newest-first
        assertEquals(listOf("2026-12-12", "2026-12-10", "2026-12-05"), report.dailyBreakdown.map { it.date })
        assertEquals(2500.0, report.dailyBreakdown.first { it.date == "2026-12-05" }.totalEarnings, 0.001)
        assertTrue(report.monthlyBreakdown.isEmpty())
    }

    @Test
    fun yearModeAggregatesMonthsAndMarksPeakMonth() {
        val report = MonthlySummaryCalculator.calculate(
            sqftEntries = listOf(
                sqft("2026-01-15", sqft = 200.0, amount = 400.0),
                sqft("2026-03-10", sqft = 600.0, amount = 1200.0),
                sqft("2025-03-10", sqft = 999.0, amount = 1998.0),
            ),
            tonEntries = listOf(
                ton("2026-03-11", tons = 8.0, amount = 800.0),
            ),
            slabEntries = listOf(
                slab("2026-12-01", slabCount = 2, totalSqft = 50.0, amount = 600.0),
            ),
            mode = SummaryPeriodMode.YEAR,
            selectedMonth = "2026-12",
            selectedYear = 2026,
            currentYear = 2026,
        )

        assertEquals(3000.0, report.totalEarnings, 0.001)
        assertEquals(4, report.totalEntries)
        assertEquals(8.0, report.totalTons, 0.001)
        assertEquals(850.0, report.totalSqft, 0.001)
        assertEquals(12, report.monthlyBreakdown.size)
        assertTrue(report.dailyBreakdown.isEmpty())

        val march = report.monthlyBreakdown.first { it.monthOneBased == 3 }
        assertEquals("2026-03", march.isoMonth)
        assertEquals(2000.0, march.totalEarnings, 0.001)
        assertTrue(march.isMax)
        assertEquals(1.0f, march.barFraction, 0.001f)

        val jan = report.monthlyBreakdown.first { it.monthOneBased == 1 }
        assertFalse(jan.isMax)
        assertEquals(0.2f, jan.barFraction, 0.001f)

        val feb = report.monthlyBreakdown.first { it.monthOneBased == 2 }
        assertEquals(0, feb.entryCount)
        assertEquals(0f, feb.barFraction, 0.001f)

        assertTrue(report.availableYears.contains(2026))
        assertTrue(report.availableYears.contains(2025))
    }

    @Test
    fun emptyPeriodProducesZerosWithoutNaN() {
        val report = MonthlySummaryCalculator.calculate(
            sqftEntries = emptyList(),
            tonEntries = emptyList(),
            slabEntries = emptyList(),
            mode = SummaryPeriodMode.MONTH,
            selectedMonth = "2026-12",
            selectedYear = 2026,
            currentYear = 2026,
        )

        assertEquals(0.0, report.totalEarnings, 0.0)
        assertEquals(0, report.totalEntries)
        assertEquals(0, report.activeDays)
        assertEquals(0.0, report.avgPerActiveDay, 0.0)
        assertEquals(0.0, report.avgPerEntry, 0.0)
        assertFalse(report.avgPerActiveDay.isNaN())
        report.categories.forEach {
            assertEquals(0f, it.shareFraction, 0.0f)
            assertEquals(0, it.sharePercent)
        }
    }
}
