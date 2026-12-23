package com.example.ui.domain

import com.example.ui.model.CalcResult
import com.example.ui.model.DunnInput
import com.example.ui.model.DunnOutput
import com.example.ui.model.DunnPointBreakdown
import com.example.ui.model.EisCircuitType
import com.example.ui.model.EisInput
import com.example.ui.model.EisOutput
import com.example.ui.model.EisPoint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin electrochemical modeling engine for:
 * 1. Dunn's Method (i = k1*v + k2*v^0.5) & Power-Law b-value (i = a*v^b) kinetics deconvolution
 * 2. Electrochemical Impedance Spectroscopy (EIS) complex impedance solver for Nyquist & Bode plots
 */
object ElectrochemAdvancedEngine {
    private const val GAS_CONSTANT_R = 8.314462618 // J/(mol·K)
    private const val FARADAY_F = EnergyStorageEngine.FARADAY_CONSTANT // C/mol

    private data class Complex(val re: Double, val im: Double) {
        operator fun plus(o: Complex) = Complex(re + o.re, im + o.im)
        fun inv(): Complex {
            val denom = re * re + im * im
            return if (denom > 0.0) Complex(re / denom, -im / denom) else Complex(Double.POSITIVE_INFINITY, 0.0)
        }
        fun parallel(o: Complex): Complex = (this.inv() + o.inv()).inv()
        val mag: Double get() = hypot(re, im)
        val phaseDeg: Double get() = atan2(im, re) * 180.0 / PI
    }

    private data class LinearFit(val slope: Double, val intercept: Double, val rSquared: Double)

    private fun linearRegression(xs: List<Double>, ys: List<Double>): LinearFit? {
        val n = xs.size
        if (n < 2 || ys.size != n) return null
        val xMean = xs.average()
        val yMean = ys.average()
        var sxx = 0.0
        var sxy = 0.0
        var syy = 0.0
        for (i in 0 until n) {
            val dx = xs[i] - xMean
            val dy = ys[i] - yMean
            sxx += dx * dx
            sxy += dx * dy
            syy += dy * dy
        }
        if (sxx <= 1e-30) return null
        val slope = sxy / sxx
        val intercept = yMean - slope * xMean
        val r2 = if (syy <= 1e-30) 1.0 else {
            val ssRes = (0 until n).sumOf { i ->
                val pred = slope * xs[i] + intercept
                val err = ys[i] - pred
                err * err
            }
            (1.0 - ssRes / syy).coerceIn(0.0, 1.0)
        }
        return LinearFit(slope, intercept, r2)
    }

    // ==================== DUNN'S METHOD ====================

    fun calculateDunn(input: DunnInput): CalcResult<DunnOutput> {
        val parsed = input.points.mapNotNull { pt ->
            val vRaw = EnergyStorageEngine.parsePositive(pt.scanRate) ?: return@mapNotNull null
            val iRaw = EnergyStorageEngine.parsePositive(pt.current) ?: return@mapNotNull null
            val vVs = vRaw * input.scanRateUnit.toBaseFactor
            val iA = iRaw * input.currentUnit.toBaseFactor
            Triple(vRaw, vVs, iA)
        }.sortedBy { it.second }

        if (input.points.all { it.scanRate.isBlank() && it.current.isBlank() }) {
            return CalcResult.Empty
        }
        if (parsed.size < 3) {
            return CalcResult.Error("Enter at least 3 valid positive (Scan Rate, Current) pairs to run Dunn's linear regression.")
        }
        val distinctScanRates = parsed.map { it.second }.distinct().size
        if (distinctScanRates < 3) {
            return CalcResult.Error("Use at least 3 distinct scan rates for a meaningful regression.")
        }

        val xDunn = parsed.map { sqrt(it.second) }             // v^0.5
        val yDunn = parsed.map { it.third / sqrt(it.second) }  // i / v^0.5
        val dunnFit = linearRegression(xDunn, yDunn)
            ?: return CalcResult.Error("Scan rates cannot be identical.")

        val logV = parsed.map { log10(it.second) }
        val logI = parsed.map { log10(abs(it.third)) }
        val bFit = linearRegression(logV, logI)
            ?: return CalcResult.Error("Could not compute power-law b-value.")

        val k1 = dunnFit.slope
        val k2 = dunnFit.intercept
        val hasWarning = k1 < 0.0 || k2 < 0.0

        val currentFactorFromA = 1.0 / input.currentUnit.toBaseFactor
        val breakdown = parsed.mapIndexed { idx, (vDisplay, vVs, iA) ->
            val sqV = xDunn[idx]
            val iCapA = k1 * vVs
            val iDiffA = k2 * sqV
            val absCap = abs(iCapA)
            val absDiff = abs(iDiffA)
            val denom = absCap + absDiff
            val capPct = if (hasWarning) {
                (iCapA.coerceAtLeast(0.0) / (iCapA.coerceAtLeast(0.0) + iDiffA.coerceAtLeast(0.0)).coerceAtLeast(1e-30)) * 100.0
            } else if (denom > 0.0) {
                (absCap / denom) * 100.0
            } else 50.0
            val diffPct = (100.0 - capPct).coerceIn(0.0, 100.0)
            DunnPointBreakdown(
                scanRateVs = vVs,
                scanRateDisplay = vDisplay,
                sqrtV = sqV,
                measuredCurrentA = iA,
                measuredCurrentDisplay = iA * currentFactorFromA,
                iOverSqrtV = yDunn[idx] * currentFactorFromA,
                capacitiveCurrentDisplay = iCapA * currentFactorFromA,
                diffusionCurrentDisplay = iDiffA * currentFactorFromA,
                capacitivePct = capPct.coerceIn(0.0, 100.0),
                diffusionPct = diffPct,
                logV = logV[idx],
                logAbsI = logI[idx],
            )
        }

        val avgCap = breakdown.map { it.capacitivePct }.average()
        val avgDiff = 100.0 - avgCap
        val mechanism = when {
            bFit.slope >= 0.85 -> "Capacitive-Dominated"
            bFit.slope <= 0.58 -> "Diffusion-Controlled"
            else -> "Mixed Kinetics"
        }

        return CalcResult.Success(
            DunnOutput(
                k1 = k1,
                k2 = k2,
                rSquaredDunn = dunnFit.rSquared,
                bValue = bFit.slope,
                logA = bFit.intercept,
                rSquaredB = bFit.rSquared,
                avgCapacitivePct = avgCap,
                avgDiffusionPct = avgDiff,
                dominantMechanism = mechanism,
                hasNegativeCoeffWarning = hasWarning,
                scanRateUnit = input.scanRateUnit,
                currentUnit = input.currentUnit,
                potentialLabel = input.potentialLabel.ifBlank { "0.0" },
                breakdown = breakdown,
            )
        )
    }

    // ==================== EIS EQUIVALENT CIRCUIT SOLVER ====================

    fun calculateEis(input: EisInput): CalcResult<EisOutput> {
        val rsEmpty = input.rsOhm.isBlank()
        val rctEmpty = input.rctOhm.isBlank()
        if (rsEmpty && rctEmpty && input.measuredPoints.isEmpty()) return CalcResult.Empty

        val rs = EnergyStorageEngine.parseNonNegative(input.rsOhm)
            ?: return CalcResult.Error("Enter a valid non-negative solution resistance Rₛ (Ω).")
        val rct = EnergyStorageEngine.parsePositive(input.rctOhm)
            ?: return CalcResult.Error("Charge-transfer resistance R_ct must be greater than zero.")

        val fMin = EnergyStorageEngine.parsePositive(input.fMinHz)
            ?: return CalcResult.Error("Minimum frequency f_min must be greater than zero.")
        val fMax = EnergyStorageEngine.parsePositive(input.fMaxHz)
            ?: return CalcResult.Error("Maximum frequency f_max must be greater than zero.")
        if (fMax <= fMin) {
            return CalcResult.Error("f_max must be strictly greater than f_min.")
        }

        val usesCpe = input.circuit == EisCircuitType.RANDLES_CPE || input.circuit == EisCircuitType.TWO_TIME_CONSTANT
        val usesWarburg = input.circuit != EisCircuitType.SIMPLE_RC
        val usesSei = input.circuit == EisCircuitType.TWO_TIME_CONSTANT

        val cdlF: Double? = if (!usesCpe) {
            val uF = EnergyStorageEngine.parsePositive(input.cdlUf)
                ?: return CalcResult.Error("Enter a positive double-layer capacitance C_dl (µF).")
            uF * 1e-6
        } else null

        // CPE Q entered in µS·sⁿ (= µΩ⁻¹·sⁿ) -> convert to S·sⁿ
        val cpeQ: Double? = if (usesCpe) {
            val qMicro = EnergyStorageEngine.parsePositive(input.cpeQ)
                ?: return CalcResult.Error("Enter a positive CPE parameter Q (µS·sⁿ).")
            qMicro * 1e-6
        } else null

        val cpeN: Double? = if (usesCpe) {
            val nVal = EnergyStorageEngine.parsePositive(input.cpeN)
                ?: return CalcResult.Error("CPE exponent n must be between 0.1 and 1.0.")
            if (nVal < 0.1 || nVal > 1.0) {
                return CalcResult.Error("CPE exponent n must be in the range [0.1, 1.0].")
            }
            nVal
        } else null

        val sigma: Double? = if (usesWarburg) {
            EnergyStorageEngine.parseNonNegative(input.warburgSigma)
                ?: return CalcResult.Error("Enter a valid non-negative Warburg coefficient σ.")
        } else null

        val rSei: Double? = if (usesSei) {
            EnergyStorageEngine.parseNonNegative(input.rSeiOhm)
                ?: return CalcResult.Error("Enter a valid non-negative R_SEI (Ω).")
        } else null

        val cSeiF: Double? = if (usesSei) {
            val uF = EnergyStorageEngine.parsePositive(input.cSeiUf)
                ?: return CalcResult.Error("Enter a positive SEI capacitance C_SEI (µF).")
            uF * 1e-6
        } else null

        val areaCm2 = EnergyStorageEngine.parsePositive(input.electrodeAreaCm2)
        val tempK = EnergyStorageEngine.parsePositive(input.tempKelvin) ?: 298.15

        // Build logarithmically spaced frequency grid from fMax down to fMin
        val decades = log10(fMax / fMin)
        val totalPts = (decades * input.pointsPerDecade).toInt().coerceIn(24, 180)
        val curve = (0..totalPts).map { i ->
            val frac = i.toDouble() / totalPts.toDouble()
            val f = 10.0.pow(log10(fMax) - frac * decades)
            evaluateCircuit(
                circuit = input.circuit,
                freqHz = f,
                rs = rs,
                rct = rct,
                cdlF = cdlF,
                cpeQ = cpeQ,
                cpeN = cpeN,
                sigma = sigma,
                rSei = rSei,
                cSeiF = cSeiF,
            )
        }

        // Brug effective capacitance formula for CPE
        val cEffF: Double? = if (cpeQ != null && cpeN != null) {
            if (rs > 1e-9) {
                cpeQ.pow(1.0 / cpeN) * (1.0 / rs + 1.0 / rct).pow((cpeN - 1.0) / cpeN)
            } else {
                // Hsu-Mansfeld fallback when Rs = 0
                cpeQ.pow(1.0 / cpeN) * rct.pow((1.0 - cpeN) / cpeN)
            }
        } else cdlF

        val tauSec = cEffF?.let { rct * it }
        val fCharHz = if (cpeQ != null && cpeN != null) {
            val wc = (rct * cpeQ).pow(-1.0 / cpeN)
            wc / (2.0 * PI)
        } else if (cdlF != null) {
            1.0 / (2.0 * PI * rct * cdlF)
        } else null

        val maxZMag = curve.maxOf { it.zMag }
        val minZMag = curve.minOf { it.zMag }
        val maxNegImag = curve.maxOf { -it.zImag }
        val peakPhasePt = curve.minByOrNull { it.phaseDeg } ?: curve.first()
        val lowFreqPt = curve.last()

        // Estimate knee frequency where Warburg tail starts dominating charge transfer
        val kneeFreq = if (sigma != null && sigma > 0.0) {
            // |Zw| = sigma * sqrt(2/w) equals Rct when w = 2 * (sigma / Rct)^2
            val wKnee = 2.0 * (sigma / rct).pow(2.0)
            (wKnee / (2.0 * PI)).takeIf { it.isFinite() && it > 0.0 }
        } else null

        // Low-frequency slope check |ΔZ'' / ΔZ'| (ideal Warburg ≈ 1.0)
        val warburgSlopeRatio = if (curve.size >= 5) {
            val p1 = curve[curve.lastIndex - 3]
            val p2 = curve.last()
            val dzr = p2.zReal - p1.zReal
            val dzi = (-p2.zImag) - (-p1.zImag)
            if (abs(dzr) > 1e-6) abs(dzi / dzr) else null
        } else null

        // Exchange current I_0 = RT / (n F Rct) assuming n = 1 electron
        val exchangeCurrentA = (GAS_CONSTANT_R * tempK) / (FARADAY_F * rct)
        val i0MaCm2 = areaCm2?.let { (exchangeCurrentA * 1000.0) / it }

        // Optional RMSE against imported measured EIS points
        val fitRmse = if (input.measuredPoints.isNotEmpty()) {
            val sqErrs = input.measuredPoints.map { m ->
                val model = evaluateCircuit(
                    circuit = input.circuit,
                    freqHz = m.freqHz,
                    rs = rs,
                    rct = rct,
                    cdlF = cdlF,
                    cpeQ = cpeQ,
                    cpeN = cpeN,
                    sigma = sigma,
                    rSei = rSei,
                    cSeiF = cSeiF,
                )
                val dr = model.zReal - m.zReal
                val di = model.zImag - m.zImag
                dr * dr + di * di
            }
            sqrt(sqErrs.average())
        } else null

        return CalcResult.Success(
            EisOutput(
                circuit = input.circuit,
                rsOhm = rs,
                rctOhm = rct,
                cdlF = cdlF,
                cpeQ = cpeQ,
                cpeN = cpeN,
                cEffBrugF = cEffF,
                warburgSigma = sigma,
                rSeiOhm = rSei,
                cSeiF = cSeiF,
                fCharHz = fCharHz,
                tauSec = tauSec,
                maxZMagOhm = maxZMag,
                minZMagOhm = minZMag,
                maxNegZImagOhm = maxNegImag,
                peakPhaseDeg = peakPhasePt.phaseDeg,
                peakPhaseFreqHz = peakPhasePt.freqHz,
                kneeFreqHz = kneeFreq,
                lowFreqSeriesCapF = lowFreqPt.seriesCapF,
                asrRsOhmCm2 = areaCm2?.let { rs * it },
                asrRctOhmCm2 = areaCm2?.let { rct * it },
                arealCapUfCm2 = if (areaCm2 != null && cEffF != null) (cEffF * 1e6) / areaCm2 else null,
                exchangeCurrentA = exchangeCurrentA,
                exchangeCurrentDensityMaCm2 = i0MaCm2,
                curve = curve,
                measuredPoints = input.measuredPoints,
                fitRmseOhm = fitRmse,
                warburgSlopeRatio = warburgSlopeRatio,
            )
        )
    }

    fun evaluateCircuit(
        circuit: EisCircuitType,
        freqHz: Double,
        rs: Double,
        rct: Double,
        cdlF: Double?,
        cpeQ: Double?,
        cpeN: Double?,
        sigma: Double?,
        rSei: Double?,
        cSeiF: Double?,
    ): EisPoint {
        val omega = 2.0 * PI * freqHz
        val zRs = Complex(rs, 0.0)
        val zRct = Complex(rct, 0.0)
        val zWarburg = if (sigma != null && sigma > 0.0) {
            val mag = sigma / sqrt(omega)
            Complex(mag, -mag)
        } else Complex(0.0, 0.0)

        fun zCap(c: Double): Complex = Complex(0.0, -1.0 / (omega * c))
        fun zCpe(q: Double, n: Double): Complex {
            val angle = n * PI / 2.0
            val denom = q * omega.pow(n)
            return Complex(cos(angle) / denom, -sin(angle) / denom)
        }

        val zTotal = when (circuit) {
            EisCircuitType.SIMPLE_RC -> {
                zRs + zRct.parallel(zCap(cdlF ?: 1e-6))
            }
            EisCircuitType.RANDLES -> {
                val zFaradaic = zRct + zWarburg
                zRs + zFaradaic.parallel(zCap(cdlF ?: 1e-6))
            }
            EisCircuitType.RANDLES_CPE -> {
                val zFaradaic = zRct + zWarburg
                zRs + zFaradaic.parallel(zCpe(cpeQ ?: 1e-5, cpeN ?: 0.88))
            }
            EisCircuitType.TWO_TIME_CONSTANT -> {
                val zSei = if ((rSei ?: 0.0) > 0.0 && (cSeiF ?: 0.0) > 0.0) {
                    Complex(rSei!!, 0.0).parallel(zCap(cSeiF!!))
                } else Complex(0.0, 0.0)
                val zFaradaic = zRct + zWarburg
                zRs + zSei + zFaradaic.parallel(zCpe(cpeQ ?: 1e-5, cpeN ?: 0.88))
            }
        }

        val seriesCap = if (zTotal.im < -1e-12) -1.0 / (omega * zTotal.im) else null
        return EisPoint(
            freqHz = freqHz,
            omega = omega,
            zReal = zTotal.re,
            zImag = zTotal.im,
            zMag = zTotal.mag,
            phaseDeg = zTotal.phaseDeg,
            seriesCapF = seriesCap,
        )
    }

    fun formatFreq(hz: Double): String = when {
        !hz.isFinite() || hz <= 0.0 -> "—"
        hz >= 1_000_000 -> String.format(java.util.Locale.US, "%.2f MHz", hz / 1_000_000)
        hz >= 1_000 -> String.format(java.util.Locale.US, "%.2f kHz", hz / 1_000)
        hz >= 1 -> String.format(java.util.Locale.US, "%.2f Hz", hz)
        else -> String.format(java.util.Locale.US, "%.2f mHz", hz * 1000)
    }

    fun formatTimeConst(sec: Double): String = when {
        !sec.isFinite() || sec <= 0.0 -> "—"
        sec >= 1.0 -> String.format(java.util.Locale.US, "%.2f s", sec)
        sec >= 1e-3 -> String.format(java.util.Locale.US, "%.2f ms", sec * 1e3)
        sec >= 1e-6 -> String.format(java.util.Locale.US, "%.2f µs", sec * 1e6)
        else -> String.format(java.util.Locale.US, "%.2e s", sec)
    }

    fun formatCap(farad: Double): String = when {
        !farad.isFinite() || farad <= 0.0 -> "—"
        farad >= 1.0 -> String.format(java.util.Locale.US, "%.2f F", farad)
        farad >= 1e-3 -> String.format(java.util.Locale.US, "%.2f mF", farad * 1e3)
        farad >= 1e-6 -> String.format(java.util.Locale.US, "%.2f µF", farad * 1e6)
        else -> String.format(java.util.Locale.US, "%.2f nF", farad * 1e9)
    }
}
