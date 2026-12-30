package com.example

import com.example.data.SlabEntryEntity
import com.example.domain.DimensionUnit
import com.example.domain.SlabCsvExporter
import com.example.domain.SlabRateMode
import com.example.domain.SlabWageCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SlabWageCalculatorTest {

    @Test
    fun feetAndPerSqftCalculatesCorrectly() {
        val calc = SlabWageCalculator.calculate(
            width = 8.0,
            height = 5.0,
            unit = DimensionUnit.FEET,
            slabCount = 3,
            rateMode = SlabRateMode.PER_SQFT,
            manualRate = 10.0,
            numberOfPeople = 4,
        )
        assertEquals(40.0, calc.areaPerSlabSqft, 0.001)
        assertEquals(120.0, calc.totalSqft, 0.001)
        assertEquals(1200.0, calc.totalAmount, 0.001)
        assertEquals(300.0, calc.perPersonWage, 0.001)
    }

    @Test
    fun inchesConvertsByDividingBy144() {
        val calc = SlabWageCalculator.calculate(
            width = 96.0,
            height = 60.0,
            unit = DimensionUnit.INCHES,
            slabCount = 2,
            rateMode = SlabRateMode.PER_SQFT,
            manualRate = 15.0,
            numberOfPeople = 3,
        )
        // 96 * 60 / 144 = 40 sq.ft per slab
        assertEquals(40.0, calc.areaPerSlabSqft, 0.001)
        assertEquals(80.0, calc.totalSqft, 0.001)
        assertEquals(1200.0, calc.totalAmount, 0.001)
        assertEquals(400.0, calc.perPersonWage, 0.001)
    }

    @Test
    fun perSlabRateIgnoresAreaForTotalAmount() {
        val calc = SlabWageCalculator.calculate(
            width = 10.0,
            height = 6.0,
            unit = DimensionUnit.FEET,
            slabCount = 5,
            rateMode = SlabRateMode.PER_SLAB,
            manualRate = 300.0,
            numberOfPeople = 5,
        )
        assertEquals(60.0, calc.areaPerSlabSqft, 0.001)
        assertEquals(300.0, calc.totalSqft, 0.001)
        assertEquals(1500.0, calc.totalAmount, 0.001)
        assertEquals(300.0, calc.perPersonWage, 0.001)
    }

    @Test
    fun slabCsvExporterProducesExact13ColumnsAndTotals() {
        val entries = listOf(
            SlabEntryEntity(
                id = 1L,
                date = "2026-12-30",
                driverName = "Vikram",
                materialName = "Italian Marble",
                dimensionUnit = "in",
                width = 96.0,
                height = 60.0,
                slabCount = 2,
                areaPerSlabSqft = 40.0,
                totalSqft = 80.0,
                rateMode = "SQFT",
                manualRate = 15.0,
                loadingPlace = "Yard A",
                shopName = "Marble Hub",
                unloadingPlace = "=Site 1",
                totalAmount = 1200.0,
                numberOfPeople = 4,
                perPersonWage = 300.0,
            ),
            SlabEntryEntity(
                id = 2L,
                date = "2026-12-30",
                driverName = "Raju, K",
                materialName = "Granite",
                dimensionUnit = "ft",
                width = 8.0,
                height = 4.0,
                slabCount = 3,
                areaPerSlabSqft = 32.0,
                totalSqft = 96.0,
                rateMode = "SLAB",
                manualRate = 250.0,
                loadingPlace = "",
                shopName = "",
                unloadingPlace = "",
                totalAmount = 750.0,
                numberOfPeople = 3,
                perPersonWage = 250.0,
            ),
        )
        val csv = SlabCsvExporter.buildCsvContent(entries)
        assertTrue(csv.startsWith("\uFEFF"))
        val lines = csv.removePrefix("\uFEFF").trim().split("\r\n")
        assertEquals(4, lines.size)
        assertTrue(lines[1].contains("'=Site 1"))
        assertTrue(lines[2].contains("\"Raju, K\""))

        val headerCols = lines[0].split(",")
        assertEquals(14, headerCols.size)
        assertTrue(lines[0].contains("Driver Name,Vehicle No.,Material"))

        val totalCols = lines[3].split(",")
        assertEquals(14, totalCols.size)
        assertEquals("TOTAL", totalCols[0])
        assertEquals("2 entries", totalCols[1])
        assertEquals("5", totalCols[5])
        assertEquals("176", totalCols[6])
        assertEquals("1950", totalCols[11])
    }
}
