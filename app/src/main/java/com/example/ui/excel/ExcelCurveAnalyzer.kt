package com.example.ui.excel

import com.example.ui.model.CalculationRecord
import com.example.ui.model.CalculatorType
import com.example.ui.model.CvAreaUnit
import com.example.ui.model.TimeUnit
import kotlin.math.abs

data class CvImportSummary(
    val pointCount: Int,
    val integratedArea: Double,
    val areaUnit: CvAreaUnit,
    val deltaV: Double,
    val fileName: String,
)

data class GcdImportSummary(
    val pointCount: Int,
    val dischargeTime: Double,
    val timeUnit: TimeUnit,
    val deltaV: Double,
    val irDrop: Double,
    val fileName: String,
)

/**
 * Analyzes raw potentiostat Excel/CSV data curves (CV loops & GCD charge-discharge profiles)
 * and parses exported VoltLab Excel session logs back into CalculationRecord lists.
 */
object ExcelCurveAnalyzer {

    /**
     * Integrates a closed cyclic voltammetry loop (Potential V vs Current I) using the
     * Shoelace polygon area formula: Area = 0.5 * |sum(x_i*y_{i+1} - x_{i+1}*y_i)|.
     * Note: for a standard full CV cycle (forward + reverse), this returns the exact enclosed
     * loop area in A·V or mA·V matching VoltLab's "Full Loop (÷2)" integration mode.
     */
    fun analyzeCvSheet(sheet: ParsedSpreadsheet): Result<CvImportSummary> {
        val rows = sheet.firstSheetRows
        if (rows.size < 4) {
            return Result.failure(IllegalArgumentException("Need at least 4 data rows (Potential, Current)."))
        }

        val headerRowIdx = findNumericStartRow(rows) - 1
        val header = if (headerRowIdx >= 0) rows[headerRowIdx].map { it.lowercase() } else emptyList()

        val vCol = findColumn(header, listOf("potential", "volt", "ewe", "e(", "v(")) ?: 0
        val iCol = findColumn(header, listOf("current", "curr", "<i", "i(", "ma", "amp"))
            ?.takeIf { it != vCol } ?: if (vCol == 0) 1 else 0

        val currentHeader = header.getOrNull(iCol).orEmpty()
        val isMilliAmp = currentHeader.contains("ma")

        val points = mutableListOf<Pair<Double, Double>>()
        for (idx in (headerRowIdx + 1).coerceAtLeast(0) until rows.size) {
            val row = rows[idx]
            val v = row.getOrNull(vCol)?.replace(",", ".")?.toDoubleOrNull() ?: continue
            val i = row.getOrNull(iCol)?.replace(",", ".")?.toDoubleOrNull() ?: continue
            if (v.isFinite() && i.isFinite()) {
                points.add(v to i)
            }
        }

        if (points.size < 4) {
            return Result.failure(IllegalArgumentException("Could not find enough numeric (Potential, Current) points."))
        }

        val minV = points.minOf { it.first }
        val maxV = points.maxOf { it.first }
        val deltaV = maxV - minV
        if (deltaV <= 0.0) {
            return Result.failure(IllegalArgumentException("Potential window (V_max − V_min) must be greater than zero."))
        }

        var shoelace = 0.0
        for (k in points.indices) {
            val (x1, y1) = points[k]
            val (x2, y2) = points[(k + 1) % points.size]
            shoelace += (x1 * y2) - (x2 * y1)
        }
        val enclosedArea = abs(shoelace) * 0.5
        if (enclosedArea <= 0.0) {
            return Result.failure(IllegalArgumentException("Integrated CV loop area is zero. Check column ordering."))
        }

        // Heuristic: if header didn't specify mA/A, choose mA·V when peak |I| > 0.5
        val maxAbsI = points.maxOf { abs(it.second) }
        val areaUnit = when {
            isMilliAmp -> CvAreaUnit.MA_V
            currentHeader.contains("(a)") || currentHeader.contains(" a") -> CvAreaUnit.A_V
            maxAbsI >= 0.5 -> CvAreaUnit.MA_V
            else -> CvAreaUnit.A_V
        }

        return Result.success(
            CvImportSummary(
                pointCount = points.size,
                integratedArea = enclosedArea,
                areaUnit = areaUnit,
                deltaV = deltaV,
                fileName = sheet.fileName,
            )
        )
    }

    /**
     * Extracts GCD discharge duration (Δt), total voltage window (ΔV), and initial ohmic IR drop
     * from a Time vs Voltage sheet exported from a potentiostat or battery cycler.
     */
    fun analyzeGcdSheet(sheet: ParsedSpreadsheet): Result<GcdImportSummary> {
        val rows = sheet.firstSheetRows
        if (rows.size < 4) {
            return Result.failure(IllegalArgumentException("Need at least 4 data rows (Time, Voltage)."))
        }

        val headerRowIdx = findNumericStartRow(rows) - 1
        val header = if (headerRowIdx >= 0) rows[headerRowIdx].map { it.lowercase() } else emptyList()

        val tCol = findColumn(header, listOf("time", "sec", "t(", "min", "hour")) ?: 0
        val vCol = findColumn(header, listOf("volt", "potential", "ewe", "v(", "e("))
            ?.takeIf { it != tCol } ?: if (tCol == 0) 1 else 0

        val timeHeader = header.getOrNull(tCol).orEmpty()
        val timeUnit = when {
            timeHeader.contains("min") -> TimeUnit.MIN
            timeHeader.contains("hour") || timeHeader.contains("(h)") -> TimeUnit.HOUR
            else -> TimeUnit.SEC
        }

        val points = mutableListOf<Pair<Double, Double>>()
        for (idx in (headerRowIdx + 1).coerceAtLeast(0) until rows.size) {
            val row = rows[idx]
            val t = row.getOrNull(tCol)?.replace(",", ".")?.toDoubleOrNull() ?: continue
            val v = row.getOrNull(vCol)?.replace(",", ".")?.toDoubleOrNull() ?: continue
            if (t.isFinite() && v.isFinite()) {
                points.add(t to v)
            }
        }

        if (points.size < 4) {
            return Result.failure(IllegalArgumentException("Could not find enough numeric (Time, Voltage) points."))
        }

        // Locate peak voltage index (end of charge / start of discharge)
        val peakIdx = points.indices.maxByOrNull { points[it].second } ?: 0
        val dischargePoints = if (peakIdx < points.lastIndex - 1) {
            points.subList(peakIdx, points.size)
        } else {
            // Pure discharge curve already sorted downward
            points
        }

        val peakV = dischargePoints.first().second
        val minV = dischargePoints.minOf { it.second }
        val deltaV = peakV - minV
        if (deltaV <= 0.0) {
            return Result.failure(IllegalArgumentException("Voltage window must be greater than zero."))
        }

        val endDischargeIdx = dischargePoints.indices.minByOrNull { dischargePoints[it].second } ?: dischargePoints.lastIndex
        val dt = (dischargePoints[endDischargeIdx].first - dischargePoints.first().first).let(::abs)
        if (dt <= 0.0) {
            return Result.failure(IllegalArgumentException("Discharge time span (Δt) is zero."))
        }

        // Estimate sharp ohmic IR drop on the first step if it's notably steeper than average slope
        val avgDropPerStep = deltaV / endDischargeIdx.coerceAtLeast(1)
        val firstStepDrop = (dischargePoints[0].second - dischargePoints.getOrElse(1) { dischargePoints[0] }.second)
            .coerceAtLeast(0.0)
        val irDrop = if (firstStepDrop > avgDropPerStep * 2.5 && firstStepDrop < deltaV * 0.45) {
            firstStepDrop
        } else {
            0.0
        }

        return Result.success(
            GcdImportSummary(
                pointCount = points.size,
                dischargeTime = dt,
                timeUnit = timeUnit,
                deltaV = deltaV,
                irDrop = irDrop,
                fileName = sheet.fileName,
            )
        )
    }

    /** Imports VoltLab-formatted or generic tabular rows from Excel/CSV into Session Log records. */
    fun importRecords(sheet: ParsedSpreadsheet): Result<List<CalculationRecord>> {
        val rows = sheet.firstSheetRows
        if (rows.isEmpty()) {
            return Result.failure(IllegalArgumentException("The selected Excel file is empty."))
        }

        // Locate header row containing Calculator / Result / Inputs
        val headerIdx = rows.indexOfFirst { row ->
            val joined = row.joinToString(" ").lowercase()
            (joined.contains("calculator") || joined.contains("type")) &&
                (joined.contains("result") || joined.contains("value"))
        }

        if (headerIdx < 0) {
            return Result.failure(
                IllegalArgumentException(
                    "Unrecognized columns. Use a VoltLab exported .xlsx file (columns: Calculator, Mode, Result, Unit, Inputs, Details)."
                )
            )
        }

        val headers = rows[headerIdx].map { it.lowercase() }
        val calcCol = findColumn(headers, listOf("calculator", "type", "tool")) ?: return Result.failure(IllegalArgumentException("Missing Calculator column."))
        val modeCol = findColumn(headers, listOf("mode", "system", "cell"))
        val resultCol = findColumn(headers, listOf("result", "value", "primary")) ?: return Result.failure(IllegalArgumentException("Missing Result column."))
        val unitCol = findColumn(headers, listOf("unit"))
        val inputsCol = findColumn(headers, listOf("input", "param"))
        val detailsCol = findColumn(headers, listOf("detail", "note"))

        val imported = mutableListOf<CalculationRecord>()
        for (i in headerIdx + 1 until rows.size) {
            val row = rows[i]
            val calcName = row.getOrNull(calcCol)?.trim().orEmpty()
            val resultVal = row.getOrNull(resultCol)?.trim().orEmpty()
            if (calcName.isBlank() || resultVal.isBlank()) continue

            val matchedType = matchCalculatorType(calcName)
            imported.add(
                CalculationRecord(
                    type = matchedType,
                    modeLabel = modeCol?.let { row.getOrNull(it) }?.takeIf { it.isNotBlank() } ?: "Imported",
                    primaryValue = resultVal,
                    primaryUnit = unitCol?.let { row.getOrNull(it) }.orEmpty(),
                    inputsSummary = inputsCol?.let { row.getOrNull(it) }?.takeIf { it.isNotBlank() } ?: calcName,
                    detailsSummary = detailsCol?.let { row.getOrNull(it) }.orEmpty(),
                )
            )
        }

        return if (imported.isNotEmpty()) {
            Result.success(imported)
        } else {
            Result.failure(IllegalArgumentException("No valid calculation rows found in this file."))
        }
    }

    private fun matchCalculatorType(raw: String): CalculatorType {
        val norm = raw.lowercase()
        return CalculatorType.entries.firstOrNull {
            it.title.lowercase() == norm || it.shortTitle.lowercase() == norm || it.name.lowercase() == norm
        } ?: when {
            norm.contains("dunn") || norm.contains("kinet") -> CalculatorType.DUNN_METHOD
            norm.contains("eis") || norm.contains("imped") || norm.contains("nyquist") || norm.contains("bode") -> CalculatorType.EIS_SPECTROSCOPY
            norm.contains("cv") || norm.contains("voltam") -> CalculatorType.CV_CAPACITANCE
            norm.contains("gcd") || norm.contains("galvano") -> CalculatorType.GCD_CAPACITANCE
            norm.contains("ragone") || norm.contains("energy") || norm.contains("power") -> CalculatorType.ENERGY_POWER_DENSITY
            norm.contains("eff") -> CalculatorType.SYSTEM_EFFICIENCY
            norm.contains("ret") || norm.contains("cycle") -> CalculatorType.CAPACITIVE_RETENTION
            norm.contains("dod") || norm.contains("discharge") || norm.contains("soc") -> CalculatorType.DEPTH_OF_DISCHARGE
            else -> CalculatorType.BATTERY_CAPACITY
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
