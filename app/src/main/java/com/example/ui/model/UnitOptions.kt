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

enum class ElectrodeConfig(val label: String, val shortLabel: String, val multiplier: Double) {
    THREE_ELECTRODE("3-Electrode (×1)", "3-E (×1)", 1.0),
    TWO_ELECTRODE_ONE_MASS("2-Electrode Sym (×2)", "2-E (×2)", 2.0),
    TWO_ELECTRODE_TOTAL_MASS("2-Electrode Total (×4)", "2-E (×4)", 4.0),
}
