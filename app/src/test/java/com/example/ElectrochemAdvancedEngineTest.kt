package com.example

import com.example.ui.domain.ElectrochemAdvancedEngine
import com.example.ui.excel.ExcelAdvancedAnalyzer
import com.example.ui.excel.ExcelSheet
import com.example.ui.excel.ParsedSpreadsheet
import com.example.ui.model.CalcResult
import com.example.ui.model.CurrentUnit
import com.example.ui.model.DunnDataPoint
import com.example.ui.model.DunnInput
import com.example.ui.model.EisCircuitType
import com.example.ui.model.EisInput
import com.example.ui.model.ScanRateUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sqrt

class ElectrochemAdvancedEngineTest {

    @Test
    fun dunnMethod_recoversExactK1K2FromSyntheticData() {
        val k1True = 0.045 // A·s/V
        val k2True = 0.008 // A·s^0.5/V^0.5
        val scanRatesMv = listOf(1.0, 2.0, 5.0, 10.0, 20.0)
        val pts = scanRatesMv.map { vMv ->
            val v = vMv * 1e-3
            val iMa = (k1True * v + k2True * sqrt(v)) * 1000.0
            DunnDataPoint(scanRate = vMv.toString(), current = iMa.toString())
        }
        val res = ElectrochemAdvancedEngine.calculateDunn(
            DunnInput(
                scanRateUnit = ScanRateUnit.MV_S,
                currentUnit = CurrentUnit.MA,
                potentialLabel = "0.25",
                points = pts,
            )
        )
        assertTrue(res is CalcResult.Success)
        val out = (res as CalcResult.Success).data
        assertEquals(k1True, out.k1, 1e-5)
        assertEquals(k2True, out.k2, 1e-5)
        assertEquals(1.0, out.rSquaredDunn, 1e-6)
        assertTrue(out.bValue in 0.5..1.0)
        // At higher scan rates capacitive % strictly increases
        assertTrue(out.breakdown.last().capacitivePct > out.breakdown.first().capacitivePct)
    }

    @Test
    fun dunnMethod_pureDiffusionGivesBHalf() {
        val scanRates = listOf(1.0, 4.0, 16.0, 64.0)
        val pts = scanRates.map { vMv ->
            val v = vMv * 1e-3
            val iMa = 0.01 * sqrt(v) * 1000.0
            DunnDataPoint(scanRate = vMv.toString(), current = iMa.toString())
        }
        val res = ElectrochemAdvancedEngine.calculateDunn(DunnInput(points = pts))
        assertTrue(res is CalcResult.Success)
        val out = (res as CalcResult.Success).data
        assertEquals(0.5, out.bValue, 1e-4)
        assertEquals(1.0, out.rSquaredB, 1e-6)
        assertEquals("Diffusion-Controlled", out.dominantMechanism)
    }

    @Test
    fun eisSimpleRc_matchesAnalyticalSemicirclePeakAndLimits() {
        val rs = 5.0
        val rct = 50.0
        val cdlF = 100e-6 // 100 uF
        val fcExpected = 1.0 / (2.0 * PI * rct * cdlF)

        val peakPt = ElectrochemAdvancedEngine.evaluateCircuit(
            circuit = EisCircuitType.SIMPLE_RC,
            freqHz = fcExpected,
            rs = rs,
            rct = rct,
            cdlF = cdlF,
            cpeQ = null,
            cpeN = null,
            sigma = null,
            rSei = null,
            cSeiF = null,
        )
        // At characteristic frequency ω = 1/(Rct*C): Z' = Rs + Rct/2, -Z'' = Rct/2
        assertEquals(rs + rct / 2.0, peakPt.zReal, 1e-4)
        assertEquals(-rct / 2.0, peakPt.zImag, 1e-4)

        val res = ElectrochemAdvancedEngine.calculateEis(
            EisInput(
                circuit = EisCircuitType.SIMPLE_RC,
                rsOhm = "5",
                rctOhm = "50",
                cdlUf = "100",
                fMinHz = "0.1",
                fMaxHz = "100000",
                electrodeAreaCm2 = "2.0",
            )
        )
        assertTrue(res is CalcResult.Success)
        val out = (res as CalcResult.Success).data
        assertEquals(fcExpected, out.fCharHz ?: 0.0, 1e-3)
        assertEquals(rs * 2.0, out.asrRsOhmCm2 ?: 0.0, 1e-4)
        assertEquals(rct * 2.0, out.asrRctOhmCm2 ?: 0.0, 1e-4)
        assertNotNull(out.exchangeCurrentDensityMaCm2)
    }

    @Test
    fun eisExcelAnalyzer_parsesMagPhaseAndRealImagFormats() {
        val randlesOut = (ElectrochemAdvancedEngine.calculateEis(
            EisInput(
                circuit = EisCircuitType.RANDLES,
                rsOhm = "2.5",
                rctOhm = "28.0",
                cdlUf = "90",
                warburgSigma = "12.0",
                fMinHz = "0.01",
                fMaxHz = "100000",
            )
        ) as CalcResult.Success).data

        val workbook = ExcelAdvancedAnalyzer.buildEisWorkbook(randlesOut)
        assertTrue(workbook.size >= 2)
        val spectrumSheet = ParsedSpreadsheet("eis_export.xlsx", listOf(workbook[1]))
        val imported = ExcelAdvancedAnalyzer.analyzeEisSheet(spectrumSheet)
        assertTrue(imported.isSuccess)
        val summary = imported.getOrThrow()
        assertEquals(randlesOut.curve.size, summary.pointCount)
        assertEquals(2.5, summary.estRsOhm, 0.5)
    }
}
