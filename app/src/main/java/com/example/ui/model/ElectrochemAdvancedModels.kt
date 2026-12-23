package com.example.ui.model

// --- Dunn's Method (Capacitive vs. Diffusion-Controlled Kinetics) ---

data class DunnDataPoint(
    val id: String = java.util.UUID.randomUUID().toString(),
    val scanRate: String = "",
    val current: String = "",
)

data class DunnInput(
    val scanRateUnit: ScanRateUnit = ScanRateUnit.MV_S,
    val currentUnit: CurrentUnit = CurrentUnit.MA,
    val potentialLabel: String = "0.20",
    val points: List<DunnDataPoint> = listOf(
        DunnDataPoint(scanRate = "", current = ""),
        DunnDataPoint(scanRate = "", current = ""),
        DunnDataPoint(scanRate = "", current = ""),
    ),
)

data class DunnPointBreakdown(
    val scanRateVs: Double,
    val scanRateDisplay: Double,
    val sqrtV: Double,
    val measuredCurrentA: Double,
    val measuredCurrentDisplay: Double,
    val iOverSqrtV: Double,
    val capacitiveCurrentDisplay: Double,
    val diffusionCurrentDisplay: Double,
    val capacitivePct: Double,
    val diffusionPct: Double,
    val logV: Double,
    val logAbsI: Double,
)

data class DunnOutput(
    val k1: Double,              // Capacitive coefficient (A·s/V)
    val k2: Double,              // Diffusion coefficient (A·s^0.5/V^0.5)
    val rSquaredDunn: Double,    // R^2 for i/v^0.5 vs v^0.5
    val bValue: Double,          // Slope of log(|i|) vs log(v)
    val logA: Double,            // Intercept of log(|i|) vs log(v)
    val rSquaredB: Double,       // R^2 for power-law fit
    val avgCapacitivePct: Double,
    val avgDiffusionPct: Double,
    val dominantMechanism: String,
    val hasNegativeCoeffWarning: Boolean,
    val scanRateUnit: ScanRateUnit,
    val currentUnit: CurrentUnit,
    val potentialLabel: String,
    val breakdown: List<DunnPointBreakdown>,
)

// --- Electrochemical Impedance Spectroscopy (EIS) ---

enum class EisCircuitType(val label: String, val shortLabel: String, val notation: String) {
    RANDLES("Randles + Warburg", "Randles", "Rₛ + [C_dl ‖ (R_ct + Z_w)]"),
    RANDLES_CPE("Randles CPE + Warburg", "CPE+Zw", "Rₛ + [CPE ‖ (R_ct + Z_w)]"),
    SIMPLE_RC("Simple Randles (R-RC)", "R-RC", "Rₛ + [R_ct ‖ C_dl]"),
    TWO_TIME_CONSTANT("SEI + CT + Warburg", "2-TC", "Rₛ + [R_SEI ‖ C_SEI] + [R_ct ‖ CPE] + Z_w"),
}

data class EisPoint(
    val freqHz: Double,
    val omega: Double,
    val zReal: Double,       // Z' (Ohm)
    val zImag: Double,       // Z'' (Ohm, negative for capacitive)
    val zMag: Double,        // |Z| (Ohm)
    val phaseDeg: Double,    // Phase θ (deg, negative for capacitive)
    val seriesCapF: Double?, // Effective series capacitance -1/(ω·Z'')
)

data class EisInput(
    val circuit: EisCircuitType = EisCircuitType.RANDLES_CPE,
    val rsOhm: String = "",          // Solution/ohmic resistance (Ω)
    val rctOhm: String = "",         // Charge transfer resistance (Ω)
    val cdlUf: String = "",          // Double-layer capacitance (µF)
    val cpeQ: String = "",           // CPE admittance Q (mΩ⁻¹·sⁿ or S·sⁿ in μS·sⁿ)
    val cpeN: String = "0.88",       // CPE exponent (0 < n ≤ 1)
    val warburgSigma: String = "",   // Warburg coefficient σ (Ω·s^-0.5)
    val rSeiOhm: String = "",        // SEI film resistance (Ω) for 2-TC
    val cSeiUf: String = "",         // SEI film capacitance (µF) for 2-TC
    val fMinHz: String = "0.01",     // Min frequency (Hz)
    val fMaxHz: String = "100000",   // Max frequency (Hz)
    val pointsPerDecade: Int = 12,
    val electrodeAreaCm2: String = "", // Optional geometric area (cm²)
    val tempKelvin: String = "298.15", // Optional temperature (K)
    val measuredPoints: List<EisPoint> = emptyList(),
    val importedFileName: String? = null,
)

data class EisOutput(
    val circuit: EisCircuitType,
    val rsOhm: Double,
    val rctOhm: Double,
    val cdlF: Double?,
    val cpeQ: Double?,
    val cpeN: Double?,
    val cEffBrugF: Double?,
    val warburgSigma: Double?,
    val rSeiOhm: Double?,
    val cSeiF: Double?,
    val fCharHz: Double?,           // Characteristic CT frequency
    val tauSec: Double?,            // Relaxation time constant
    val maxZMagOhm: Double,
    val minZMagOhm: Double,
    val maxNegZImagOhm: Double,
    val peakPhaseDeg: Double,       // Most negative phase angle (magnitude shown as -θ)
    val peakPhaseFreqHz: Double,
    val kneeFreqHz: Double?,        // Warburg transition estimate
    val lowFreqSeriesCapF: Double?, // -1/(ω·Z'') at f_min
    val asrRsOhmCm2: Double?,
    val asrRctOhmCm2: Double?,
    val arealCapUfCm2: Double?,
    val exchangeCurrentA: Double?,
    val exchangeCurrentDensityMaCm2: Double?,
    val curve: List<EisPoint>,
    val measuredPoints: List<EisPoint>,
    val fitRmseOhm: Double?,        // RMSE if measured overlay exists
    val warburgSlopeRatio: Double?, // |ΔZ'' / ΔZ'| at lowest frequencies (~1.0 ideal)
)
