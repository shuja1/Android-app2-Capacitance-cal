package com.example.ui.model

interface UnitOption {
    val label: String
    val toBaseFactor: Double
}

enum class CurrentUnit(override val label: String, override val toBaseFactor: Double) : UnitOption {
    MA("mA", 1e-3),
    A("A", 1.0),
    UA("µA", 1e-6),
}

enum class TimeUnit(override val label: String, override val toBaseFactor: Double) : UnitOption {
    SEC("s", 1.0),
    MIN("min", 60.0),
    HOUR("h", 3600.0),
}

enum class MassUnit(override val label: String, override val toBaseFactor: Double) : UnitOption {
    MG("mg", 1e-3),
    G("g", 1.0),
    KG("kg", 1e3),
}

enum class ScanRateUnit(override val label: String, override val toBaseFactor: Double) : UnitOption {
    MV_S("mV/s", 1e-3),
    V_S("V/s", 1.0),
}

enum class CvAreaUnit(override val label: String, override val toBaseFactor: Double) : UnitOption {
    A_V("A·V", 1.0),
    MA_V("mA·V", 1e-3),
}

enum class CapacitanceUnit(override val label: String, override val toBaseFactor: Double) : UnitOption {
    F_G("F/g", 1.0),
    MF_G("mF/g", 1e-3),
}

enum class CapacityUnit(override val label: String, override val toBaseFactor: Double) : UnitOption {
    MAH("mAh", 1e-3), // base = Ah
    AH("Ah", 1.0),
}

enum class EnergyUnit(override val label: String, override val toBaseFactor: Double) : UnitOption {
    WH("Wh", 1.0), // base = Wh
    KWH("kWh", 1000.0),
}

enum class PowerUnit(override val label: String, override val toBaseFactor: Double) : UnitOption {
    W("W", 1.0), // base = W
    KW("kW", 1000.0),
}

enum class CellSystem(val label: String) {
    THREE_ELECTRODE("3-Electrode"),
    SWAGELOK_2E("2-E Swagelok (Type 2)"),
}

enum class ElectrodeConfig(
    val system: CellSystem,
    val label: String,
    val shortLabel: String,
    val chipLabel: String,
    val multiplier: Double,
    val massHint: String,
    val energyBasisFactor: Double, // converts reported C_s to full-cell specific C_cell (Wh/kg basis)
) {
    THREE_ELECTRODE(
        system = CellSystem.THREE_ELECTRODE,
        label = "3-Electrode System (×1)",
        shortLabel = "3-Electrode",
        chipLabel = "3-E (×1)",
        multiplier = 1.0,
        massHint = "Active mass of the single working electrode (WE). Uses CE and RE.",
        energyBasisFactor = 1.0,
    ),
    SWAGELOK_2E_CELL(
        system = CellSystem.SWAGELOK_2E,
        label = "2-E Swagelok Type 2 — Full Cell (×1)",
        shortLabel = "Swagelok ×1",
        chipLabel = "Cell (×1)",
        multiplier = 1.0,
        massHint = "Enter combined mass (m₁ + m₂). Outputs full-device C_cell for Ragone plots.",
        energyBasisFactor = 1.0,
    ),
    SWAGELOK_2E_ONE_MASS(
        system = CellSystem.SWAGELOK_2E,
        label = "2-E Swagelok Type 2 — 1-Electrode (×2)",
        shortLabel = "Swagelok ×2",
        chipLabel = "1-El. (×2)",
        multiplier = 2.0,
        massHint = "Enter mass of one electrode (m₁ = m₂). Outputs single-electrode C_s (C_cell = C_s / 4).",
        energyBasisFactor = 0.25,
    ),
    SWAGELOK_2E_TOTAL_MASS(
        system = CellSystem.SWAGELOK_2E,
        label = "2-E Swagelok Type 2 — Total Mass (×4)",
        shortLabel = "Swagelok ×4",
        chipLabel = "Total (×4)",
        multiplier = 4.0,
        massHint = "Enter combined mass (m₁ + m₂). Outputs single-electrode C_s (C_cell = C_s / 4).",
        energyBasisFactor = 0.25,
    );

    val isSwagelok2E: Boolean
        get() = system == CellSystem.SWAGELOK_2E
}

enum class EnergyCapBasis(
    val label: String,
    val factor: Double,
    val hint: String,
) {
    DEVICE_CELL("Full Cell C_cell", 1.0, "Direct device formula: E = ½ · C_cell · ΔV² / 3.6"),
    SYMMETRIC_ELECTRODE("Single-El. C_s (÷4)", 0.25, "2-E Swagelok Type 2 symmetric cell: E = ⅛ · C_s · ΔV² / 3.6"),
}
