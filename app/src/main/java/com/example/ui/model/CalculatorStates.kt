package com.example.ui.model

sealed class CalcResult<out T> {
    data object Empty : CalcResult<Nothing>()
    data class Error(val message: String) : CalcResult<Nothing>()
    data class Success<T>(val data: T) : CalcResult<T>()
}

// 1. Battery Capacity
enum class BatteryMode(val label: String) {
    DISCHARGE("I × t"),
    SPECIFIC("Specific"),
    THEORETICAL("Theoretical"),
}

data class BatteryCapacityInput(
    val mode: BatteryMode = BatteryMode.DISCHARGE,
    val current: String = "",
    val currentUnit: CurrentUnit = CurrentUnit.MA,
    val time: String = "",
    val timeUnit: TimeUnit = TimeUnit.HOUR,
    val mass: String = "",
    val massUnit: MassUnit = MassUnit.MG,
    val nominalVoltage: String = "",
    val electronsN: String = "",
    val molarMass: String = "",
)

data class BatteryCapacityOutput(
    val primaryValue: Double,
    val primaryUnit: String,
    val capacityAh: Double? = null,
    val capacityMah: Double? = null,
    val chargeCoulombs: Double? = null,
    val specificMahPerG: Double? = null,
    val specificCPerG: Double? = null,
    val energyWh: Double? = null,
    val energyJPerG: Double? = null,
    val note: String? = null,
)

// 2. CV Capacitance
data class CvCapacitanceInput(
    val area: String = "",
    val areaUnit: CvAreaUnit = CvAreaUnit.MA_V,
    val isFullLoop: Boolean = true,
    val mass: String = "",
    val massUnit: MassUnit = MassUnit.MG,
    val scanRate: String = "",
    val scanRateUnit: ScanRateUnit = ScanRateUnit.MV_S,
    val voltageWindow: String = "",
    val config: ElectrodeConfig = ElectrodeConfig.THREE_ELECTRODE,
)

data class CvCapacitanceOutput(
    val specificCapacitanceFg: Double,
    val specificCapacitanceMfg: Double,
    val deviceCellCapacitanceFg: Double,
    val specificChargeCg: Double,
    val equivalentMahPerG: Double,
    val cellCapacitanceF: Double,
    val voltageWindowV: Double,
    val scanRateVs: Double,
    val isSwagelok2E: Boolean,
)

// 3. GCD Capacitance
enum class GcdInputMode(val label: String) {
    CURRENT_MASS("I & m"),
    CURRENT_DENSITY("j (A/g)"),
}

data class GcdCapacitanceInput(
    val mode: GcdInputMode = GcdInputMode.CURRENT_MASS,
    val current: String = "",
    val currentUnit: CurrentUnit = CurrentUnit.MA,
    val currentDensityAg: String = "",
    val dischargeTime: String = "",
    val timeUnit: TimeUnit = TimeUnit.SEC,
    val mass: String = "",
    val massUnit: MassUnit = MassUnit.MG,
    val voltageWindow: String = "",
    val irDrop: String = "",
    val config: ElectrodeConfig = ElectrodeConfig.THREE_ELECTRODE,
)

data class GcdCapacitanceOutput(
    val specificCapacitanceFg: Double,
    val specificCapacitanceMfg: Double,
    val deviceCellCapacitanceFg: Double,
    val effectiveDeltaV: Double,
    val irDropV: Double,
    val dischargeTimeS: Double,
    val specificChargeCg: Double,
    val equivalentMahPerG: Double,
    val estEnergyWhKg: Double,
    val estPowerWKg: Double,
    val currentDensityAg: Double,
    val isSwagelok2E: Boolean,
)

// 4. Energy & Power Density
enum class EnergyPowerMode(val label: String) {
    SUPERCAPACITOR("Supercap"),
    BATTERY("Battery"),
}

data class EnergyPowerInput(
    val mode: EnergyPowerMode = EnergyPowerMode.SUPERCAPACITOR,
    val cellSystem: CellSystem = CellSystem.THREE_ELECTRODE,
    val capBasis: EnergyCapBasis = EnergyCapBasis.DEVICE_CELL,
    val specificCap: String = "",
    val capUnit: CapacitanceUnit = CapacitanceUnit.F_G,
    val voltageWindow: String = "",
    val dischargeTime: String = "",
    val timeUnit: TimeUnit = TimeUnit.SEC,
    val esrOhm: String = "",
    val mass: String = "",
    val massUnit: MassUnit = MassUnit.MG,
    val specificCapacityMahG: String = "",
    val avgVoltage: String = "",
    val densityGcm3: String = "",
)

data class EnergyPowerOutput(
    val energyWhKg: Double,
    val powerWKg: Double,
    val energyJg: Double,
    val powerKwKg: Double,
    val effectiveCellCsFg: Double? = null,
    val energyVolWhL: Double? = null,
    val powerVolWL: Double? = null,
    val maxPowerEsrWKg: Double? = null,
    val classificationLabel: String,
)

// 5. System Efficiency
enum class EfficiencyMode(val label: String) {
    CELL("Cell (CE·VE·EE)"),
    ROUND_TRIP("Round-Trip ESS"),
}

data class SystemEfficiencyInput(
    val mode: EfficiencyMode = EfficiencyMode.CELL,
    val chargeCap: String = "",
    val dischargeCap: String = "",
    val capUnit: CapacityUnit = CapacityUnit.MAH,
    val avgChargeV: String = "",
    val avgDischargeV: String = "",
    val energyIn: String = "",
    val energyOut: String = "",
    val energyUnit: EnergyUnit = EnergyUnit.KWH,
    val pcsEfficiencyPct: String = "96",
    val auxLossPct: String = "0",
)

data class SystemEfficiencyOutput(
    val primaryEfficiencyPct: Double,
    val coulombicPct: Double? = null,
    val voltaicPct: Double? = null,
    val energyEffPct: Double,
    val storageOnlyPct: Double? = null,
    val pcsEffPct: Double? = null,
    val auxLossPct: Double? = null,
    val totalLossPct: Double,
    val energyLostAmount: Double? = null,
    val energyUnitLabel: String? = null,
)

// 6. Capacitive Retention
data class RetentionInput(
    val initialCap: String = "",
    val finalCap: String = "",
    val unitLabel: String = "F/g",
    val cycleCount: String = "",
    val eolTargetPct: String = "80",
)

data class RetentionOutput(
    val retentionPct: Double,
    val fadePct: Double,
    val isActivationGain: Boolean,
    val fadePerCyclePct: Double? = null,
    val fadePer1000Pct: Double? = null,
    val estimatedEolCycle: Double? = null,
    val remainingCyclesToEol: Double? = null,
    val cycleCount: Double? = null,
    val eolTargetPct: Double,
)

// 7. Depth of Discharge & SoC
enum class DodMode(val label: String) {
    BY_CAPACITY("By Capacity"),
    BY_SOC_WINDOW("SoC Window"),
}

data class DodInput(
    val mode: DodMode = DodMode.BY_CAPACITY,
    val nominalCap: String = "",
    val dischargedCap: String = "",
    val capUnit: CapacityUnit = CapacityUnit.AH,
    val nominalVoltage: String = "",
    val socMaxPct: String = "100",
    val socMinPct: String = "20",
    val loadPower: String = "",
    val powerUnit: PowerUnit = PowerUnit.W,
)

data class DodOutput(
    val dodPct: Double,
    val remainingSocPct: Double,
    val socMaxPct: Double,
    val socMinPct: Double,
    val usableOrDischargedCapAh: Double,
    val remainingCapAh: Double,
    val nominalCapAh: Double,
    val usableEnergyWh: Double? = null,
    val nominalEnergyWh: Double? = null,
    val runtimeHours: Double? = null,
)
