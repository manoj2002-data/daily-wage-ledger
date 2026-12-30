package com.example

import com.example.data.WorkEntryEntity
import com.example.domain.CsvExporter
import com.example.domain.RateRule
import com.example.domain.WageCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WageCalculatorTest {

    @Test
    fun bothLoadingAndUnloadingGivesRate2() {
        val result = WageCalculator.calculate(
            sqft = 500.0,
            loadingPlace = "Warehouse A",
            unloadingPlace = "Main Market",
            numberOfPeople = 4,
        )
        assertEquals(RateRule.BOTH, result.rateRule)
        assertEquals(2.0, result.ratePerSqft, 0.001)
        assertEquals(1000.0, result.totalAmount, 0.001)
        assertEquals(250.0, result.perPersonWage, 0.001)
    }

    @Test
    fun onlyLoadingGivesRate1() {
        val result = WageCalculator.calculate(
            sqft = 300.0,
            loadingPlace = "Depot",
            unloadingPlace = "   ",
            numberOfPeople = 3,
        )
        assertEquals(RateRule.LOADING_ONLY, result.rateRule)
        assertEquals(1.0, result.ratePerSqft, 0.001)
        assertEquals(300.0, result.totalAmount, 0.001)
        assertEquals(100.0, result.perPersonWage, 0.001)
    }

    @Test
    fun onlyUnloadingGivesRate1() {
        val result = WageCalculator.calculate(
            sqft = 450.0,
            loadingPlace = "",
            unloadingPlace = "Site B",
            numberOfPeople = 2,
        )
        assertEquals(RateRule.UNLOADING_ONLY, result.rateRule)
        assertEquals(1.0, result.ratePerSqft, 0.001)
        assertEquals(450.0, result.totalAmount, 0.001)
        assertEquals(225.0, result.perPersonWage, 0.001)
    }

    @Test
    fun neitherPlaceGivesZeroRate() {
        val result = WageCalculator.calculate(
            sqft = 500.0,
            loadingPlace = "",
            unloadingPlace = "",
            numberOfPeople = 2,
        )
        assertEquals(RateRule.NONE, result.rateRule)
        assertEquals(0.0, result.ratePerSqft, 0.001)
        assertEquals(0.0, result.totalAmount, 0.001)
        assertEquals(0.0, result.perPersonWage, 0.001)
    }

    @Test
    fun indianCurrencyFormattingWorksProperly() {
        assertEquals("₹1,250", WageCalculator.formatInr(1250.0))
        assertEquals("₹1,23,456", WageCalculator.formatInr(123456.0))
        assertEquals("₹333.33", WageCalculator.formatInr(1000.0 / 3.0))
        assertEquals("12,500", WageCalculator.formatIndianNumber(12500.0))
    }

    @Test
    fun csvExporterBuildsExactColumnCountAndEscapesFormulas() {
        val entries = listOf(
            WorkEntryEntity(
                id = 1L,
                date = "2026-12-30",
                driverName = "Ramesh, Jr",
                vehicleNumber = "MH 12 AB 1234",
                sqftLoad = 500.0,
                loadingPlace = "Warehouse A",
                shopName = "=SUM(A1)",
                unloadingPlace = "Market Road",
                ratePerSqft = 2.0,
                totalAmount = 1000.0,
                numberOfPeople = 4,
                perPersonWage = 250.0,
            )
        )
        val csv = CsvExporter.buildCsvContent(entries)
        assertTrue(csv.startsWith("\uFEFF"))
        val lines = csv.removePrefix("\uFEFF").trim().split("\r\n")
        assertEquals(3, lines.size)
        assertTrue(lines[0].contains("Driver Name,Vehicle No.,Sq.ft"))
        assertTrue(lines[1].contains("\"Ramesh, Jr\""))
        assertTrue(lines[1].contains("MH 12 AB 1234"))
        assertTrue(lines[1].contains("'=SUM(A1)"))
        val headerCols = lines[0].split(",")
        assertEquals(11, headerCols.size)
        val totalCols = lines[2].split(",")
        assertEquals(11, totalCols.size)
        assertEquals("TOTAL", totalCols[0])
        assertEquals("1 entries", totalCols[1])
        assertEquals("500", totalCols[3])
        assertEquals("1000", totalCols[8])
    }
}
