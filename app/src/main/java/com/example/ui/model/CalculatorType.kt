package com.example.ui.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Speed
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
        subtitle = "Cyclic voltammetry loop area",
        category = CalculatorCategory.ELECTROCHEM,
        icon = Icons.Rounded.ShowChart,
        primaryUnit = "F/g",
        formulaEquation = "C_s = k · (∫I·dV) / (d · m · v · ΔV)",
        formulaNotes = "k = 1 for 3-electrode or full 2-electrode cell; k = 2 or 4 for single-electrode capacitance in symmetric 2-electrode cells. d = 2 when entering the full closed CV loop area, d = 1 for a single anodic/cathodic sweep.",
    ),
    GCD_CAPACITANCE(
        title = "GCD Capacitance",
        shortTitle = "GCD",
        subtitle = "Charge-discharge & IR drop",
        category = CalculatorCategory.ELECTROCHEM,
        icon = Icons.Rounded.Timeline,
        primaryUnit = "F/g",
        formulaEquation = "C_s = k · (I · Δt) / (m · (ΔV − ΔV_IR))",
        formulaNotes = "Calculates gravimetric specific capacitance from constant-current discharge curves. Subtracting the ohmic IR drop yields true electrode capacitance free from ESR polarization loss.",
    ),
    ENERGY_POWER_DENSITY(
        title = "Energy & Power Density",
        shortTitle = "Ragone",
        subtitle = "Gravimetric, volumetric & P_max",
        category = CalculatorCategory.PERFORMANCE,
        icon = Icons.Rounded.ElectricBolt,
        primaryUnit = "Wh/kg · W/kg",
        formulaEquation = "E = ½ · C_s · ΔV² / 3.6   |   P = 3600 · E / Δt   |   E_bat = C_sp · V_avg",
        formulaNotes = "Converts capacitance in F/g and potential window in V to specific energy (Wh/kg). Note 1 Wh/kg = 3.6 J/g. Maximum matched-load power uses P_max = V² / (4 · ESR · m).",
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
