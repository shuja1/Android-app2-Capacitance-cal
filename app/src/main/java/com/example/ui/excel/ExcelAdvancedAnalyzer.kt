package com.example.ui.excel

import com.example.ui.domain.ElectrochemAdvancedEngine
import com.example.ui.domain.EnergyStorageEngine
import com.example.ui.model.CurrentUnit
import com.example.ui.model.DunnDataPoint
import com.example.ui.model.DunnOutput
import com.example.ui.model.EisOutput
import com.example.ui.model.EisPoint
import com.example.ui.model.ScanRateUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class DunnImportSummary(
    val pointCount: Int,
    val scanRateUnit: ScanRateUnit,
    val currentUnit: CurrentUnit,
    val points: List<DunnDataPoint>,
    val fileName: String,
)

data class EisImportSummary(
    val pointCount: Int,
    val points: List<EisPoint>,
    val estRsOhm: Double,
    val estRctOhm: Double,
    val fMinHz: Double,
    val fMaxHz: Double,
    val fileName: String,
)

object ExcelAdvancedAnalyzer {

    /**
     * Parses a spreadsheet containing (Scan Rate, Peak Current) pairs for Dunn's analysis.
     */
    fun analyzeDunnSheet(sheet: ParsedSpreadsheet): Result<DunnImportSummary> {
        val rows = sheet.firstSheetRows
        if (rows.size < 3) {
            return Result.failure(IllegalArgumentException("Need at least 3 rows of (Scan Rate, Current) data."))
        }
        val headerIdx = findNumericStartRow(rows) - 1
        val header = if (headerIdx >= 0) rows[headerIdx].map { it.lowercase() } else emptyList()

        val vCol = findColumn(header, listOf("scan", "rate", "mv/s", "v/s", "ν")) ?: 0
        val iCol = findColumn(header, listOf("current", "curr", "i(", "ma", "amp", "peak"))
            ?.takeIf { it != vCol } ?: if (vCol == 0) 1 else 0

        val vHeader = header.getOrNull(vCol).orEmpty()
        val iHeader = header.getOrNull(iCol).orEmpty()

        val scanUnit = if (vHeader.contains("mv")) ScanRateUnit.MV_S else if (vHeader.contains("v/s") || vHeader.contains("(v/s)")) ScanRateUnit.V_S else ScanRateUnit.MV_S
        val currentUnit = when {
            iHeader.contains("ua") || iHeader.contains("µa") -> CurrentUnit.MA // normalized below
            iHeader.contains("ma") -> CurrentUnit.MA
            iHeader.contains("(a)") || iHeader.endsWith(" a") -> CurrentUnit.A
            else -> CurrentUnit.MA
        }
        val isMicroAmp = iHeader.contains("ua") || iHeader.contains("µa")

        val points = mutableListOf<DunnDataPoint>()
        for (idx in (headerIdx + 1).coerceAtLeast(0) until rows.size) {
            val row = rows[idx]
            val v = row.getOrNull(vCol)?.replace(",", ".")?.toDoubleOrNull() ?: continue
            val iRaw = row.getOrNull(iCol)?.replace(",", ".")?.toDoubleOrNull() ?: continue
            if (v > 0.0 && iRaw != 0.0 && v.isFinite() && iRaw.isFinite()) {
                val scaledI = if (isMicroAmp) abs(iRaw) / 1000.0 else abs(iRaw)
                points.add(
                    DunnDataPoint(
                        scanRate = EnergyStorageEngine.formatValue(v, 3),
                        current = EnergyStorageEngine.formatValue(scaledI, 4),
                    )
                )
            }
        }

        if (points.size < 3) {
            return Result.failure(IllegalArgumentException("Found fewer than 3 valid positive (Scan Rate, Current) rows."))
        }
        return Result.success(
            DunnImportSummary(
                pointCount = points.size,
                scanRateUnit = scanUnit,
                currentUnit = currentUnit,
                points = points,
                fileName = sheet.fileName,
            )
        )
    }

    /**
     * Parses EIS spectra exported from potentiostats (EC-Lab, Autolab, Gamry, etc.):
     * Supports either (Freq, Z', -Z"/Z") OR (Freq, |Z|, Phase°).
     */
    fun analyzeEisSheet(sheet: ParsedSpreadsheet): Result<EisImportSummary> {
        val rows = sheet.firstSheetRows
        if (rows.size < 4) {
            return Result.failure(IllegalArgumentException("Need at least 4 EIS data rows (Freq, Z', Z'' or Freq, |Z|, Phase)."))
        }
        val headerIdx = findNumericStartRow(rows) - 1
        val header = if (headerIdx >= 0) rows[headerIdx].map { it.lowercase() } else emptyList()

        val fCol = findColumn(header, listOf("freq", "hz", "f(")) ?: 0
        val zRealCol = findColumn(header, listOf("z'", "re(z", "zreal", "z_re", "real"))
            ?.takeIf { it != fCol }
        val zImagCol = findColumn(header, listOf("z\"", "z''", "im(z", "zimag", "z_im", "imag"))
            ?.takeIf { it != fCol && it != zRealCol }
        val zMagCol = findColumn(header, listOf("|z|", "zmod", "mag", "impedance"))
            ?.takeIf { it != fCol }
        val phaseCol = findColumn(header, listOf("phase", "deg", "theta", "θ", "angle"))
            ?.takeIf { it != fCol && it != zMagCol }

        val points = mutableListOf<EisPoint>()
        val useRealImag = zRealCol != null && zImagCol != null
        val useMagPhase = !useRealImag && zMagCol != null && phaseCol != null

        val imagHeader = zImagCol?.let { header.getOrNull(it) }.orEmpty()
        val headerIsNegImag = imagHeader.contains("-im") || imagHeader.contains("-z")

        // Fallback column mapping: col 0 = Freq, col 1 = Z', col 2 = -Z''
        val rC = zRealCol ?: if (!useMagPhase) 1 else -1
        val iC = zImagCol ?: if (!useMagPhase) 2 else -1

        val rawRows = mutableListOf<Triple<Double, Double, Double>>()
        for (idx in (headerIdx + 1).coerceAtLeast(0) until rows.size) {
            val row = rows[idx]
            val f = row.getOrNull(fCol)?.replace(",", ".")?.toDoubleOrNull() ?: continue
            if (!f.isFinite() || f <= 0.0) continue
            val c1 = if (useMagPhase) row.getOrNull(zMagCol)?.replace(",", ".")?.toDoubleOrNull()
            else row.getOrNull(rC)?.replace(",", ".")?.toDoubleOrNull()
            val c2 = if (useMagPhase) row.getOrNull(phaseCol)?.replace(",", ".")?.toDoubleOrNull()
            else row.getOrNull(iC)?.replace(",", ".")?.toDoubleOrNull()
            if (c1 != null && c2 != null && c1.isFinite() && c2.isFinite()) {
                rawRows.add(Triple(f, c1, c2))
            }
        }

        if (rawRows.size < 4) {
            return Result.failure(IllegalArgumentException("Could not find enough numeric EIS rows."))
        }

        // If Z'' wasn't explicitly labeled -Im(Z), flip sign if most values are positive (common -Z'' convention)
        val positiveImagCount = if (!useMagPhase) rawRows.count { it.third > 0.0 } else 0
        val shouldNegateImag = headerIsNegImag || (!useMagPhase && positiveImagCount > rawRows.size / 2)

        rawRows.sortedByDescending { it.first }.forEach { (f, a, b) ->
            val omega = 2.0 * PI * f
            val zr: Double
            val zi: Double
            if (useMagPhase) {
                val rad = b * PI / 180.0
                zr = a * cos(rad)
                zi = a * sin(rad)
            } else {
                zr = a
                zi = if (shouldNegateImag) -abs(b) else b
            }
            val mag = hypot(zr, zi)
            val phase = kotlin.math.atan2(zi, zr) * 180.0 / PI
            val cap = if (zi < -1e-12) -1.0 / (omega * zi) else null
            points.add(EisPoint(f, omega, zr, zi, mag, phase, cap))
        }

        val estRs = points.first().zReal.coerceAtLeast(0.0)
        // Estimate Rct from widest semicircle span (exclude steep low-freq Warburg tail by looking at upper 70% freq)
        val hfCutoff = (points.size * 0.7).toInt().coerceAtLeast(3)
        val hfSlice = points.take(hfCutoff)
        val peakImagIdx = hfSlice.indices.maxByOrNull { -hfSlice[it].zImag } ?: (hfSlice.size / 2)
        val estRct = ((hfSlice[peakImagIdx].zReal - estRs) * 2.0)
            .takeIf { it > 0.1 }
            ?: (hfSlice.last().zReal - estRs).coerceAtLeast(1.0)

        return Result.success(
            EisImportSummary(
                pointCount = points.size,
                points = points,
                estRsOhm = estRs,
                estRctOhm = estRct,
                fMinHz = points.minOf { it.freqHz },
                fMaxHz = points.maxOf { it.freqHz },
                fileName = sheet.fileName,
            )
        )
    }

    fun buildDunnWorkbook(out: DunnOutput): List<ExcelSheet> {
        val summary = listOf(
            listOf("Elemensys VoltLab Cal — Dunn's Method Report"),
            listOf("Parameter", "Value", "Unit"),
            listOf("Potential (V)", out.potentialLabel, "V"),
            listOf("Dominant Mechanism", out.dominantMechanism, ""),
            listOf("Capacitive Coeff (k₁)", String.format(java.util.Locale.US, "%.6e", out.k1), "A·s/V"),
            listOf("Diffusion Coeff (k₂)", String.format(java.util.Locale.US, "%.6e", out.k2), "A·s^0.5/V^0.5"),
            listOf("Dunn Fit R²", String.format(java.util.Locale.US, "%.5f", out.rSquaredDunn), ""),
            listOf("Power-law b-value", String.format(java.util.Locale.US, "%.4f", out.bValue), ""),
            listOf("Power-law Fit R²", String.format(java.util.Locale.US, "%.5f", out.rSquaredB), ""),
            listOf("Mean Capacitive %", String.format(java.util.Locale.US, "%.2f", out.avgCapacitivePct), "%"),
            listOf("Mean Diffusion %", String.format(java.util.Locale.US, "%.2f", out.avgDiffusionPct), "%"),
        )
        val table = buildList {
            add(
                listOf(
                    "Scan Rate (${out.scanRateUnit.label})",
                    "v (V/s)",
                    "v^0.5",
                    "I (${out.currentUnit.label})",
                    "I / v^0.5",
                    "I_cap (${out.currentUnit.label})",
                    "I_diff (${out.currentUnit.label})",
                    "Capacitive (%)",
                    "Diffusion (%)",
                )
            )
            out.breakdown.forEach { b ->
                add(
                    listOf(
                        String.format(java.util.Locale.US, "%.4f", b.scanRateDisplay),
                        String.format(java.util.Locale.US, "%.6f", b.scanRateVs),
                        String.format(java.util.Locale.US, "%.6f", b.sqrtV),
                        String.format(java.util.Locale.US, "%.5f", b.measuredCurrentDisplay),
                        String.format(java.util.Locale.US, "%.5f", b.iOverSqrtV),
                        String.format(java.util.Locale.US, "%.5f", b.capacitiveCurrentDisplay),
                        String.format(java.util.Locale.US, "%.5f", b.diffusionCurrentDisplay),
                        String.format(java.util.Locale.US, "%.2f", b.capacitivePct),
                        String.format(java.util.Locale.US, "%.2f", b.diffusionPct),
                    )
                )
            }
        }
        return listOf(ExcelSheet("Dunn Summary", summary), ExcelSheet("Deconvolution", table))
    }

    fun buildEisWorkbook(out: EisOutput): List<ExcelSheet> {
        val summary = buildList {
            add(listOf("Elemensys VoltLab Cal — EIS Analysis Report"))
            add(listOf("Parameter", "Value", "Unit"))
            add(listOf("Equivalent Circuit", out.circuit.label, out.circuit.notation))
            add(listOf("Solution Resistance Rₛ", String.format(java.util.Locale.US, "%.4f", out.rsOhm), "Ω"))
            add(listOf("Charge-Transfer R_ct", String.format(java.util.Locale.US, "%.4f", out.rctOhm), "Ω"))
            out.cdlF?.let { add(listOf("Double-Layer C_dl", ElectrochemAdvancedEngine.formatCap(it), "")) }
            out.cpeQ?.let { add(listOf("CPE Parameter Q", String.format(java.util.Locale.US, "%.4e", it), "S·sⁿ")) }
            out.cpeN?.let { add(listOf("CPE Exponent n", String.format(java.util.Locale.US, "%.4f", it), "")) }
            out.cEffBrugF?.let { add(listOf("Effective Cap C_eff (Brug)", String.format(java.util.Locale.US, "%.4e", it), "F")) }
            out.warburgSigma?.let { add(listOf("Warburg Coefficient σ", String.format(java.util.Locale.US, "%.4f", it), "Ω·s^-0.5")) }
            out.rSeiOhm?.let { add(listOf("SEI Resistance R_SEI", String.format(java.util.Locale.US, "%.4f", it), "Ω")) }
            out.cSeiF?.let { add(listOf("SEI Capacitance C_SEI", String.format(java.util.Locale.US, "%.4e", it), "F")) }
            out.fCharHz?.let { add(listOf("Characteristic Freq f_c", String.format(java.util.Locale.US, "%.4f", it), "Hz")) }
            out.tauSec?.let { add(listOf("Relaxation Time τ", String.format(java.util.Locale.US, "%.4e", it), "s")) }
            out.kneeFreqHz?.let { add(listOf("Warburg Knee Freq", String.format(java.util.Locale.US, "%.4f", it), "Hz")) }
            add(listOf("Peak Phase Angle", String.format(java.util.Locale.US, "%.2f", out.peakPhaseDeg), "deg"))
            add(listOf("Peak Phase Freq", String.format(java.util.Locale.US, "%.4f", out.peakPhaseFreqHz), "Hz"))
            add(listOf("Max |Z|", String.format(java.util.Locale.US, "%.4f", out.maxZMagOhm), "Ω"))
            out.asrRsOhmCm2?.let { add(listOf("ASR (Rₛ·A)", String.format(java.util.Locale.US, "%.4f", it), "Ω·cm²")) }
            out.asrRctOhmCm2?.let { add(listOf("ASR (R_ct·A)", String.format(java.util.Locale.US, "%.4f", it), "Ω·cm²")) }
            out.exchangeCurrentA?.let { add(listOf("Exchange Current I₀", String.format(java.util.Locale.US, "%.4e", it), "A")) }
            out.exchangeCurrentDensityMaCm2?.let { add(listOf("Exchange Current Density i₀", String.format(java.util.Locale.US, "%.4f", it), "mA/cm²")) }
            out.fitRmseOhm?.let { add(listOf("Fit RMSE vs Measured", String.format(java.util.Locale.US, "%.4f", it), "Ω")) }
        }

        val spectrum = buildList {
            add(listOf("Frequency (Hz)", "ω (rad/s)", "Z' Real (Ω)", "-Z'' Imag (Ω)", "|Z| Mag (Ω)", "Phase θ (°)", "Series C (F)"))
            out.curve.forEach { p ->
                add(
                    listOf(
                        String.format(java.util.Locale.US, "%.5e", p.freqHz),
                        String.format(java.util.Locale.US, "%.5e", p.omega),
                        String.format(java.util.Locale.US, "%.5f", p.zReal),
                        String.format(java.util.Locale.US, "%.5f", -p.zImag),
                        String.format(java.util.Locale.US, "%.5f", p.zMag),
                        String.format(java.util.Locale.US, "%.3f", p.phaseDeg),
                        p.seriesCapF?.let { String.format(java.util.Locale.US, "%.4e", it) }.orEmpty(),
                    )
                )
            }
        }

        return buildList {
            add(ExcelSheet("EIS Summary", summary))
            add(ExcelSheet("EIS Spectrum", spectrum))
            if (out.measuredPoints.isNotEmpty()) {
                val measured = buildList {
                    add(listOf("Frequency (Hz)", "Z' Real (Ω)", "-Z'' Imag (Ω)", "|Z| Mag (Ω)", "Phase θ (°)"))
                    out.measuredPoints.forEach { p ->
                        add(
                            listOf(
                                String.format(java.util.Locale.US, "%.5e", p.freqHz),
                                String.format(java.util.Locale.US, "%.5f", p.zReal),
                                String.format(java.util.Locale.US, "%.5f", -p.zImag),
                                String.format(java.util.Locale.US, "%.5f", p.zMag),
                                String.format(java.util.Locale.US, "%.3f", p.phaseDeg),
                            )
                        )
                    }
                }
                add(ExcelSheet("Measured Data", measured))
            }
        }
    }

    private fun findNumericStartRow(rows: List<List<String>>): Int {
        for (i in rows.indices) {
            val nums = rows[i].count { it.replace(",", ".").toDoubleOrNull()?.isFinite() == true }
            if (nums >= 2) return i
        }
        return 0
    }

    private fun findColumn(headers: List<String>, keywords: List<String>): Int? {
        headers.forEachIndexed { idx, h ->
            if (keywords.any { kw -> h.contains(kw) }) return idx
        }
        return null
    }
}
