package com.example.ui.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.StackedBarChart
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.ui.graphics.vector.ImageVector

enum class CalculatorCategory(val label: String) {
    CORE("Core Storage"),
    ELECTROCHEM("Electrochemistry"),
    PERFORMANCE("Performance & Life"),
}

enum class CalculatorType(
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val category: CalculatorCategory,
    val icon: ImageVector,
    val primaryUnit: String,
    val formulaEquation: String,
    val formulaNotes: String,
) {
    BATTERY_CAPACITY(
        title = "Battery Capacity",
        shortTitle = "Capacity",
        subtitle = "Discharge, specific & theoretical",
        category = CalculatorCategory.CORE,
        icon = Icons.Rounded.BatteryChargingFull,
        primaryUnit = "mAh / mAh·g⁻¹",
        formulaEquation = "C = I · t   |   C_sp = (I · Δt) / m   |   C_theo = (n · F) / (3.6 · M)",
        formulaNotes = "Faraday's constant F = 96,485.332 C/mol. Theoretical capacity assumes complete electrochemical conversion of n moles of electrons per mole of active material (molar mass M).",
    ),
    DEPTH_OF_DISCHARGE(
        title = "Depth of Discharge",
        shortTitle = "DoD / SoC",
        subtitle = "Usable window, reserve & runtime",
        category = CalculatorCategory.CORE,
        icon = Icons.Rounded.BatterySaver,
        primaryUnit = "% DoD",
        formulaEquation = "DoD = (C_dis / C_nom) × 100%   |   SoC = 100% − DoD",
        formulaNotes = "For SoC window mode, DoD = SoC_max − SoC_min. Lowering operational DoD substantially extends cycle life for lithium-ion and lead-acid storage systems.",
    ),
    CV_CAPACITANCE(
        title = "CV Capacitance",
        shortTitle = "CV",
        subtitle = "3-E & 2-E Swagelok Type 2",
        category = CalculatorCategory.ELECTROCHEM,
        icon = Icons.Rounded.ShowChart,
        primaryUnit = "F/g",
        formulaEquation = "C_s = k · (∫I·dV) / (d · m · v · ΔV)",
        formulaNotes = "3-Electrode System: k = 1 (WE mass). 2-Electrode Swagelok Cell (Type 2): k = 1 for full device C_cell (m₁ + m₂), k = 2 for single electrode using one electrode's mass (m₁), or k = 4 for single electrode using combined mass (m₁ + m₂). d = 2 for full closed loop, d = 1 for single sweep.",
    ),
    GCD_CAPACITANCE(
        title = "GCD Capacitance",
        shortTitle = "GCD",
        subtitle = "3-E & 2-E Swagelok Type 2",
        category = CalculatorCategory.ELECTROCHEM,
        icon = Icons.Rounded.Timeline,
        primaryUnit = "F/g",
        formulaEquation = "C_s = k · (I · Δt) / (m · (ΔV − ΔV_IR))",
        formulaNotes = "Supports 3-Electrode (k = 1) and 2-Electrode Swagelok Cell Type 2 (Cell ×1, 1-El. ×2, Total ×4) with ohmic IR-drop correction. Energy estimate uses full-cell C_cell = C_s / 4 for symmetric Swagelok modes.",
    ),
    DUNN_METHOD(
        title = "Dunn's Method",
        shortTitle = "Dunn",
        subtitle = "Capacitive vs diffusion & b-value",
        category = CalculatorCategory.ELECTROCHEM,
        icon = Icons.Rounded.StackedBarChart,
        primaryUnit = "% cap · b",
        formulaEquation = "i(V) = k₁·v + k₂·v¹ᐟ²   |   i/v¹ᐟ² = k₁·v¹ᐟ² + k₂   |   i = a·vᵇ",
        formulaNotes = "Linear regression of i/v¹ᐟ² vs v¹ᐟ² separates surface-controlled capacitive current (k₁·v) from diffusion-controlled Faradaic current (k₂·v¹ᐟ²). Power-law slope b = 0.5 indicates diffusion control, b = 1.0 indicates capacitive behavior.",
    ),
    EIS_SPECTROSCOPY(
        title = "EIS Spectroscopy",
        shortTitle = "EIS",
        subtitle = "Nyquist, Bode & equivalent circuit",
        category = CalculatorCategory.ELECTROCHEM,
        icon = Icons.Rounded.Hub,
        primaryUnit = "Ω · θ°",
        formulaEquation = "Z(ω) = Rₛ + [Z_CPE ‖ (R_ct + Z_w)]   |   Z_w = σ·ω⁻¹ᐟ²(1 − j)",
        formulaNotes = "Complex impedance solver for Randles, Modified Randles (CPE), R-RC, and 2-Time-Constant (SEI + CT + Warburg) circuits. Computes Brug C_eff, characteristic frequency f_c, time constant τ, ASR (Ω·cm²), exchange current density i₀, and RMSE against imported Excel spectra.",
    ),
    ENERGY_POWER_DENSITY(
        title = "Energy & Power Density",
        shortTitle = "Ragone",
        subtitle = "3-E, Swagelok Type 2 & P_max",
        category = CalculatorCategory.PERFORMANCE,
        icon = Icons.Rounded.ElectricBolt,
        primaryUnit = "Wh/kg · W/kg",
        formulaEquation = "E_cell = ½ · C_cell · ΔV² / 3.6   |   E_sym = ⅛ · C_s · ΔV² / 3.6   |   P = 3600 · E / Δt",
        formulaNotes = "For a symmetric 2-Electrode Swagelok Cell (Type 2), device energy density uses C_cell = C_s / 4 (giving ⅛ · C_s · ΔV² / 3.6). Note 1 Wh/kg = 3.6 J/g. Matched-load max power uses P_max = V² / (4 · ESR · m).",
    ),
    SYSTEM_EFFICIENCY(
        title = "System Efficiency",
        shortTitle = "Efficiency",
        subtitle = "Coulombic, voltaic & round-trip",
        category = CalculatorCategory.PERFORMANCE,
        icon = Icons.Rounded.Speed,
        primaryUnit = "% η",
        formulaEquation = "CE = Q_d/Q_c · 100   |   VE = V_d/V_c · 100   |   EE = CE · VE / 100",
        formulaNotes = "Round-trip ESS efficiency combines storage electrochemical efficiency with power conversion (PCS/inverter) efficiency and auxiliary/BOS parasitic losses.",
    ),
    CAPACITIVE_RETENTION(
        title = "Capacitive Retention",
        shortTitle = "Retention",
        subtitle = "Cycle fade & EoL projection",
        category = CalculatorCategory.PERFORMANCE,
        icon = Icons.Rounded.Bolt,
        primaryUnit = "% retained",
        formulaEquation = "Retention = (C_n / C_0) × 100%   |   Fade/cycle = (100 − R) / N",
        formulaNotes = "End-of-life (EoL) estimate uses a linear fade projection from initial capacity C_0 to target threshold (typically 80%). Real degradation may accelerate or stabilize depending on chemistry.",
    ),
}
