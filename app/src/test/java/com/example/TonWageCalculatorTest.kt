package com.example

import com.example.data.TonEntryEntity
import com.example.domain.TonCsvExporter
import com.example.domain.TonWageCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TonWageCalculatorTest {

    @Test
    fun decimalWeightAndManualRateCalculateCorrectly() {
        val result = TonWageCalculator.calculate(
            weightTons = 2.75,
            ratePerTon = 400.0,
            numberOfPeople = 5,
        )
        assertEquals(1100.0, result.totalAmount, 0.001)
        assertEquals(220.0, result.perPersonWage, 0.001)
    }

    @Test
    fun zeroOrNegativeInputsReturnZeroSafely() {
        val zeroRate = TonWageCalculator.calculate(
            weightTons = 1.5,
            ratePerTon = 0.0,
            numberOfPeople = 3,
        )
        assertEquals(0.0, zeroRate.totalAmount, 0.001)
        assertEquals(0.0, zeroRate.perPersonWage, 0.001)

        val zeroWeight = TonWageCalculator.calculate(
            weightTons = -2.0,
            ratePerTon = 500.0,
            numberOfPeople = 0,
        )
        assertEquals(0.0, zeroWeight.totalAmount, 0.001)
        assertEquals(0.0, zeroWeight.perPersonWage, 0.001)
    }

    @Test
    fun tonFormattingPreservesDecimals() {
        assertEquals("1.5", TonWageCalculator.formatTons(1.5))
        assertEquals("2.75", TonWageCalculator.formatTons(2.75))
        assertEquals("12.125", TonWageCalculator.formatTons(12.125))
        assertEquals("4", TonWageCalculator.formatTons(4.0))
    }

    @Test
    fun tonCsvExporterProducesExactTenColumnsAndTotals() {
        val entries = listOf(
            TonEntryEntity(
                id = 1L,
                date = "2026-12-30",
                driverName = "Suresh",
                weightTons = 1.5,
                ratePerTon = 350.0,
                loadingPlace = "",
                shopName = "",
                unloadingPlace = "Depot B",
                totalAmount = 525.0,
                numberOfPeople = 3,
                perPersonWage = 175.0,
            ),
            TonEntryEntity(
                id = 2L,
                date = "2026-12-30",
                driverName = "Mahesh, Sr",
                weightTons = 2.75,
                ratePerTon = 400.0,
                loadingPlace = "=Yard",
                shopName = "Gupta Hardware",
                unloadingPlace = "",
                totalAmount = 1100.0,
                numberOfPeople = 4,
                perPersonWage = 275.0,
            ),
        )
        val csv = TonCsvExporter.buildCsvContent(entries)
        assertTrue(csv.startsWith("\uFEFF"))
        val lines = csv.removePrefix("\uFEFF").trim().split("\r\n")
        assertEquals(4, lines.size)
        assertTrue(lines[0].contains("Driver Name,Vehicle No.,Tons,Rate/Ton (INR)"))
        assertTrue(lines[2].contains("\"Mahesh, Sr\""))
        assertTrue(lines[2].contains("'=Yard"))

        val headerCols = lines[0].split(",")
        assertEquals(11, headerCols.size)
        val totalCols = lines[3].split(",")
        assertEquals(11, totalCols.size)
        assertEquals("TOTAL", totalCols[0])
        assertEquals("2 entries", totalCols[1])
        assertEquals("4.25", totalCols[3])
        assertEquals("1625", totalCols[8])
    }
}
