package com.example

import com.example.ui.excel.ExcelCurveAnalyzer
import com.example.ui.excel.ExcelSheet
import com.example.ui.excel.SpreadsheetEngine
import com.example.ui.model.CalculationRecord
import com.example.ui.model.CalculatorType
import com.example.ui.model.CvAreaUnit
import com.example.ui.model.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class SpreadsheetEngineTest {

    @Test
    fun xlsxRoundTrip_sessionReportAndReimport_preservesRecords() {
        val original = listOf(
            CalculationRecord(
                type = CalculatorType.CV_CAPACITANCE,
                modeLabel = "Swagelok ×4",
                primaryValue = "412.5",
                primaryUnit = "F/g",
                inputsSummary = "∫I·dV=16.5 mA·V, m=2.0 mg, v=10 mV/s, ΔV=1.0 V",
                detailsSummary = "Full-Cell C_cell: 103.1 F/g",
            ),
            CalculationRecord(
                type = CalculatorType.GCD_CAPACITANCE,
                modeLabel = "3-Electrode",
                primaryValue = "240.0",
                primaryUnit = "F/g",
                inputsSummary = "j=1.0 A/g, Δt=240 s, ΔV_eff=1.0 V",
                detailsSummary = "Est. E=33.3 Wh/kg",
            ),
        )

        val baos = ByteArrayOutputStream()
        SpreadsheetEngine.writeXlsx(SpreadsheetEngine.buildSessionReportWorkbook(original), baos)
        val bytes = baos.toByteArray()
        assertTrue(bytes.size > 200)
        // ZIP signature check ("PK")
        assertEquals(0x50.toByte(), bytes[0])
        assertEquals(0x4B.toByte(), bytes[1])

        val parsed = SpreadsheetEngine.readSpreadsheet(ByteArrayInputStream(bytes), "report.xlsx")
        val imported = ExcelCurveAnalyzer.importRecords(parsed)
        assertTrue(imported.isSuccess)
        val list = imported.getOrThrow()
        assertEquals(2, list.size)
        assertEquals(CalculatorType.CV_CAPACITANCE, list[0].type)
        assertEquals("412.5", list[0].primaryValue)
        assertEquals("F/g", list[0].primaryUnit)
        assertEquals(CalculatorType.GCD_CAPACITANCE, list[1].type)
        assertEquals("Swagelok ×4", list[0].modeLabel)
    }

    @Test
    fun cvCurveImport_rectangularLoop_computesExactShoelaceArea() {
        // Rectangle in (V, mA): [0, 1.0] x [-5, +5] -> exact area = 1.0 * 10 = 10 mA·V, ΔV = 1.0 V
        val rows = listOf(
            listOf("Potential (V)", "Current (mA)"),
            listOf("0.0", "-5.0"),
            listOf("0.0", "5.0"),
            listOf("1.0", "5.0"),
            listOf("1.0", "-5.0"),
        )
        val baos = ByteArrayOutputStream()
        SpreadsheetEngine.writeXlsx(listOf(ExcelSheet("CV", rows)), baos)
        val parsed = SpreadsheetEngine.readSpreadsheet(ByteArrayInputStream(baos.toByteArray()), "cv_test.xlsx")
        val res = ExcelCurveAnalyzer.analyzeCvSheet(parsed)
        assertTrue(res.isSuccess)
        val summary = res.getOrThrow()
        assertEquals(10.0, summary.integratedArea, 1e-4)
        assertEquals(1.0, summary.deltaV, 1e-4)
        assertEquals(CvAreaUnit.MA_V, summary.areaUnit)
    }

    @Test
    fun gcdCurveImport_triangleWithIrDrop_extractsDischargeTimeAndVoltage() {
        // Charge 0->100s (0V->1.0V), IR drop at 100s->101s (1.0V->0.9V), discharge to 200s (0V)
        val csv = """
            Time (s),Voltage (V)
            0,0.0
            50,0.5
            100,1.0
            101,0.9
            125,0.675
            150,0.45
            175,0.225
            200,0.0
        """.trimIndent()
        val parsed = SpreadsheetEngine.readSpreadsheet(ByteArrayInputStream(csv.toByteArray()), "gcd.csv")
        val res = ExcelCurveAnalyzer.analyzeGcdSheet(parsed)
        assertTrue(res.isSuccess)
        val summary = res.getOrThrow()
        assertEquals(100.0, summary.dischargeTime, 1e-3)
        assertEquals(1.0, summary.deltaV, 1e-3)
        assertEquals(TimeUnit.SEC, summary.timeUnit)
    }

    @Test
    fun columnHelpers_base26_accurate() {
        assertEquals("A", SpreadsheetEngine.columnName(0))
        assertEquals("Z", SpreadsheetEngine.columnName(25))
        assertEquals("AA", SpreadsheetEngine.columnName(26))
        assertEquals(0, SpreadsheetEngine.columnIndexFromRef("A1"))
        assertEquals(26, SpreadsheetEngine.columnIndexFromRef("AA42"))
    }
}
