package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.ui.domain.ElectrochemAdvancedEngine
import com.example.ui.domain.EnergyStorageEngine
import com.example.ui.excel.DunnImportSummary
import com.example.ui.excel.EisImportSummary
import com.example.ui.model.BatteryCapacityInput
import com.example.ui.model.BatteryCapacityOutput
import com.example.ui.model.BatteryMode
import com.example.ui.model.CalcResult
import com.example.ui.model.CalculationRecord
import com.example.ui.model.CalculatorType
import com.example.ui.model.CapacitanceUnit
import com.example.ui.model.CapacityUnit
import com.example.ui.model.CurrentUnit
import com.example.ui.model.CvAreaUnit
import com.example.ui.model.CvCapacitanceInput
import com.example.ui.model.CvCapacitanceOutput
import com.example.ui.model.DodInput
import com.example.ui.model.DodMode
import com.example.ui.model.DodOutput
import com.example.ui.model.DunnDataPoint
import com.example.ui.model.DunnInput
import com.example.ui.model.DunnOutput
import com.example.ui.model.EfficiencyMode
import com.example.ui.model.EisCircuitType
import com.example.ui.model.EisInput
import com.example.ui.model.EisOutput
import com.example.ui.model.ElectrodeConfig
import com.example.ui.model.EnergyPowerInput
import com.example.ui.model.EnergyPowerMode
import com.example.ui.model.EnergyPowerOutput
import com.example.ui.model.EnergyUnit
import com.example.ui.model.GcdCapacitanceInput
import com.example.ui.model.GcdCapacitanceOutput
import com.example.ui.model.GcdInputMode
import com.example.ui.model.MassUnit
import com.example.ui.model.PowerUnit
import com.example.ui.model.RetentionInput
import com.example.ui.model.RetentionOutput
import com.example.ui.model.ScanRateUnit
import com.example.ui.model.SystemEfficiencyInput
import com.example.ui.model.SystemEfficiencyOutput
import com.example.ui.model.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppTab {
    HUB,
    CALCULATE,
    HISTORY,
}

data class VoltLabUiState(
    val activeTab: AppTab = AppTab.HUB,
    val activeCalculator: CalculatorType = CalculatorType.CV_CAPACITANCE,
    val isDarkTheme: Boolean = false,
    val hasUserToggledTheme: Boolean = false,

    val batteryInput: BatteryCapacityInput = BatteryCapacityInput(),
    val batteryResult: CalcResult<BatteryCapacityOutput> = CalcResult.Empty,

    val cvInput: CvCapacitanceInput = CvCapacitanceInput(),
    val cvResult: CalcResult<CvCapacitanceOutput> = CalcResult.Empty,

    val gcdInput: GcdCapacitanceInput = GcdCapacitanceInput(),
    val gcdResult: CalcResult<GcdCapacitanceOutput> = CalcResult.Empty,

    val energyPowerInput: EnergyPowerInput = EnergyPowerInput(),
    val energyPowerResult: CalcResult<EnergyPowerOutput> = CalcResult.Empty,

    val efficiencyInput: SystemEfficiencyInput = SystemEfficiencyInput(),
    val efficiencyResult: CalcResult<SystemEfficiencyOutput> = CalcResult.Empty,

    val retentionInput: RetentionInput = RetentionInput(),
    val retentionResult: CalcResult<RetentionOutput> = CalcResult.Empty,

    val dodInput: DodInput = DodInput(),
    val dodResult: CalcResult<DodOutput> = CalcResult.Empty,

    val dunnInput: DunnInput = DunnInput(),
    val dunnResult: CalcResult<DunnOutput> = CalcResult.Empty,

    val eisInput: EisInput = EisInput(),
    val eisResult: CalcResult<EisOutput> = CalcResult.Empty,

    val history: List<CalculationRecord> = emptyList(),
    val lastCvImportNote: String? = null,
    val lastGcdImportNote: String? = null,
    val lastDunnImportNote: String? = null,
    val lastEisImportNote: String? = null,
)

class VoltLabViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(VoltLabUiState())
    val uiState: StateFlow<VoltLabUiState> = _uiState.asStateFlow()

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun openCalculator(type: CalculatorType) {
        _uiState.update { it.copy(activeCalculator = type, activeTab = AppTab.CALCULATE) }
    }

    fun selectCalculator(type: CalculatorType) {
        _uiState.update { it.copy(activeCalculator = type) }
    }

    fun toggleTheme(currentSystemDark: Boolean) {
        _uiState.update { state ->
            val current = if (state.hasUserToggledTheme) state.isDarkTheme else currentSystemDark
            state.copy(isDarkTheme = !current, hasUserToggledTheme = true)
        }
    }

    // 1. Battery Capacity
    fun updateBattery(transform: (BatteryCapacityInput) -> BatteryCapacityInput) {
        _uiState.update { state ->
            val next = transform(state.batteryInput)
            state.copy(
                batteryInput = next,
                batteryResult = EnergyStorageEngine.calculateBatteryCapacity(next),
            )
        }
    }

    fun loadBatteryExample() {
        updateBattery { input ->
            when (input.mode) {
                BatteryMode.DISCHARGE -> input.copy(
                    current = "500",
                    currentUnit = CurrentUnit.MA,
                    time = "6.4",
                    timeUnit = TimeUnit.HOUR,
                    nominalVoltage = "3.7",
                )
                BatteryMode.SPECIFIC -> input.copy(
                    current = "2.5",
                    currentUnit = CurrentUnit.MA,
                    time = "10",
                    timeUnit = TimeUnit.HOUR,
                    mass = "150",
                    massUnit = MassUnit.MG,
                    nominalVoltage = "3.6",
                )
                BatteryMode.THEORETICAL -> input.copy(
                    electronsN = "1",
                    molarMass = "97.87", // LiCoO2
                    nominalVoltage = "3.9",
                )
            }
        }
    }

    fun clearBattery() {
        _uiState.update {
            val cleared = BatteryCapacityInput(mode = it.batteryInput.mode)
            it.copy(batteryInput = cleared, batteryResult = CalcResult.Empty)
        }
    }

    // 2. CV Capacitance
    fun updateCv(transform: (CvCapacitanceInput) -> CvCapacitanceInput) {
        _uiState.update { state ->
            val next = transform(state.cvInput)
            state.copy(
                cvInput = next,
                cvResult = EnergyStorageEngine.calculateCvCapacitance(next),
            )
        }
    }

    fun loadCvExample() {
        updateCv {
            CvCapacitanceInput(
                area = "16.8",
                areaUnit = CvAreaUnit.MA_V,
                isFullLoop = true,
                mass = "2.0",
                massUnit = MassUnit.MG,
                scanRate = "10",
                scanRateUnit = ScanRateUnit.MV_S,
                voltageWindow = "1.0",
                config = ElectrodeConfig.THREE_ELECTRODE,
            )
        }
    }

    fun clearCv() {
        _uiState.update {
            val cleared = CvCapacitanceInput(config = it.cvInput.config)
            it.copy(cvInput = cleared, cvResult = CalcResult.Empty)
        }
    }

    // 3. GCD Capacitance
    fun updateGcd(transform: (GcdCapacitanceInput) -> GcdCapacitanceInput) {
        _uiState.update { state ->
            val next = transform(state.gcdInput)
            state.copy(
                gcdInput = next,
                gcdResult = EnergyStorageEngine.calculateGcdCapacitance(next),
            )
        }
    }

    fun loadGcdExample() {
        updateGcd { input ->
            when (input.mode) {
                GcdInputMode.CURRENT_MASS -> input.copy(
                    current = "4.0",
                    currentUnit = CurrentUnit.MA,
                    dischargeTime = "185",
                    timeUnit = TimeUnit.SEC,
                    mass = "2.0",
                    massUnit = MassUnit.MG,
                    voltageWindow = "1.0",
                    irDrop = "0.05",
                    config = ElectrodeConfig.THREE_ELECTRODE,
                )
                GcdInputMode.CURRENT_DENSITY -> input.copy(
                    currentDensityAg = "1.0",
                    dischargeTime = "240",
                    timeUnit = TimeUnit.SEC,
                    voltageWindow = "0.8",
                    irDrop = "0.03",
                    config = ElectrodeConfig.THREE_ELECTRODE,
                )
            }
        }
    }

    fun clearGcd() {
        _uiState.update {
            val cleared = GcdCapacitanceInput(mode = it.gcdInput.mode, config = it.gcdInput.config)
            it.copy(gcdInput = cleared, gcdResult = CalcResult.Empty)
        }
    }

    /** Handoff GCD or CV result straight into the Energy & Power Density calculator */
    fun sendCapacitanceToEnergyPower(
        csFg: Double,
        deltaV: Double,
        dischargeTimeS: Double? = null,
        cellSystem: com.example.ui.model.CellSystem = com.example.ui.model.CellSystem.THREE_ELECTRODE,
    ) {
        val nextInput = EnergyPowerInput(
            mode = EnergyPowerMode.SUPERCAPACITOR,
            cellSystem = cellSystem,
            capBasis = com.example.ui.model.EnergyCapBasis.DEVICE_CELL,
            specificCap = EnergyStorageEngine.formatValue(csFg, 2),
            capUnit = CapacitanceUnit.F_G,
            voltageWindow = EnergyStorageEngine.formatValue(deltaV, 2),
            dischargeTime = dischargeTimeS?.let { EnergyStorageEngine.formatValue(it, 1) } ?: _uiState.value.energyPowerInput.dischargeTime,
            timeUnit = TimeUnit.SEC,
            mass = _uiState.value.energyPowerInput.mass,
            massUnit = _uiState.value.energyPowerInput.massUnit,
            esrOhm = _uiState.value.energyPowerInput.esrOhm,
            densityGcm3 = _uiState.value.energyPowerInput.densityGcm3,
        )
        _uiState.update {
            it.copy(
                activeCalculator = CalculatorType.ENERGY_POWER_DENSITY,
                energyPowerInput = nextInput,
                energyPowerResult = EnergyStorageEngine.calculateEnergyPower(nextInput),
            )
        }
    }

    // 4. Energy & Power Density
    fun updateEnergyPower(transform: (EnergyPowerInput) -> EnergyPowerInput) {
        _uiState.update { state ->
            val next = transform(state.energyPowerInput)
            state.copy(
                energyPowerInput = next,
                energyPowerResult = EnergyStorageEngine.calculateEnergyPower(next),
            )
        }
    }

    fun loadEnergyPowerExample() {
        updateEnergyPower { input ->
            when (input.mode) {
                EnergyPowerMode.SUPERCAPACITOR -> input.copy(
                    specificCap = "220",
                    capUnit = CapacitanceUnit.F_G,
                    voltageWindow = "2.5",
                    dischargeTime = "120",
                    timeUnit = TimeUnit.SEC,
                    esrOhm = "1.2",
                    mass = "10",
                    massUnit = MassUnit.MG,
                    densityGcm3 = "1.1",
                )
                EnergyPowerMode.BATTERY -> input.copy(
                    specificCapacityMahG = "170",
                    avgVoltage = "3.7",
                    dischargeTime = "1.0",
                    timeUnit = TimeUnit.HOUR,
                    densityGcm3 = "2.4",
                )
            }
        }
    }

    fun clearEnergyPower() {
        _uiState.update {
            val cleared = EnergyPowerInput(mode = it.energyPowerInput.mode)
            it.copy(energyPowerInput = cleared, energyPowerResult = CalcResult.Empty)
        }
    }

    // 5. System Efficiency
    fun updateEfficiency(transform: (SystemEfficiencyInput) -> SystemEfficiencyInput) {
        _uiState.update { state ->
            val next = transform(state.efficiencyInput)
            state.copy(
                efficiencyInput = next,
                efficiencyResult = EnergyStorageEngine.calculateEfficiency(next),
            )
        }
    }

    fun loadEfficiencyExample() {
        updateEfficiency { input ->
            when (input.mode) {
                EfficiencyMode.CELL -> input.copy(
                    chargeCap = "3200",
                    dischargeCap = "3168",
                    capUnit = CapacityUnit.MAH,
                    avgChargeV = "3.85",
                    avgDischargeV = "3.68",
                )
                EfficiencyMode.ROUND_TRIP -> input.copy(
                    energyIn = "100",
                    energyOut = "91.5",
                    energyUnit = EnergyUnit.KWH,
                    pcsEfficiencyPct = "96.5",
                    auxLossPct = "2.0",
                )
            }
        }
    }

    fun clearEfficiency() {
        _uiState.update {
            val cleared = SystemEfficiencyInput(mode = it.efficiencyInput.mode)
            it.copy(efficiencyInput = cleared, efficiencyResult = CalcResult.Empty)
        }
    }

    // 6. Retention
    fun updateRetention(transform: (RetentionInput) -> RetentionInput) {
        _uiState.update { state ->
            val next = transform(state.retentionInput)
            state.copy(
                retentionInput = next,
                retentionResult = EnergyStorageEngine.calculateRetention(next),
            )
        }
    }

    fun loadRetentionExample() {
        updateRetention {
            RetentionInput(
                initialCap = "310",
                finalCap = "276",
                unitLabel = "F/g",
                cycleCount = "5000",
                eolTargetPct = "80",
            )
        }
    }

    fun clearRetention() {
        _uiState.update {
            it.copy(retentionInput = RetentionInput(), retentionResult = CalcResult.Empty)
        }
    }

    // 7. Depth of Discharge
    fun updateDod(transform: (DodInput) -> DodInput) {
        _uiState.update { state ->
            val next = transform(state.dodInput)
            state.copy(
                dodInput = next,
                dodResult = EnergyStorageEngine.calculateDod(next),
            )
        }
    }

    fun loadDodExample() {
        updateDod { input ->
            when (input.mode) {
                DodMode.BY_CAPACITY -> input.copy(
                    nominalCap = "100",
                    dischargedCap = "65",
                    capUnit = CapacityUnit.AH,
                    nominalVoltage = "48",
                    loadPower = "1.2",
                    powerUnit = PowerUnit.KW,
                )
                DodMode.BY_SOC_WINDOW -> input.copy(
                    nominalCap = "200",
                    capUnit = CapacityUnit.AH,
                    nominalVoltage = "51.2",
                    socMaxPct = "90",
                    socMinPct = "20",
                    loadPower = "1.5",
                    powerUnit = PowerUnit.KW,
                )
            }
        }
    }

    fun clearDod() {
        _uiState.update {
            val cleared = DodInput(mode = it.dodInput.mode)
            it.copy(dodInput = cleared, dodResult = CalcResult.Empty)
        }
    }

    // 8. Dunn's Method
    fun updateDunn(transform: (DunnInput) -> DunnInput) {
        _uiState.update { state ->
            val next = transform(state.dunnInput)
            state.copy(
                dunnInput = next,
                dunnResult = ElectrochemAdvancedEngine.calculateDunn(next),
            )
        }
    }

    fun loadDunnExample() {
        // Synthetic pseudocapacitive electrode with k1=0.045 A·s/V, k2=0.0085 A·s^0.5/V^0.5
        updateDunn {
            DunnInput(
                scanRateUnit = ScanRateUnit.MV_S,
                currentUnit = CurrentUnit.MA,
                potentialLabel = "0.20",
                points = listOf(
                    DunnDataPoint(scanRate = "1", current = "0.314"),
                    DunnDataPoint(scanRate = "2", current = "0.470"),
                    DunnDataPoint(scanRate = "5", current = "0.826"),
                    DunnDataPoint(scanRate = "10", current = "1.30"),
                    DunnDataPoint(scanRate = "20", current = "2.10"),
                ),
            )
        }
    }

    fun clearDunn() {
        _uiState.update {
            it.copy(
                dunnInput = DunnInput(),
                dunnResult = CalcResult.Empty,
                lastDunnImportNote = null,
            )
        }
    }

    fun applyDunnImport(summary: DunnImportSummary) {
        _uiState.update { state ->
            val next = state.dunnInput.copy(
                scanRateUnit = summary.scanRateUnit,
                currentUnit = summary.currentUnit,
                points = summary.points,
            )
            val note = "${summary.fileName} · ${summary.pointCount} scan rates (${summary.scanRateUnit.label}, ${summary.currentUnit.label})"
            state.copy(
                dunnInput = next,
                dunnResult = ElectrochemAdvancedEngine.calculateDunn(next),
                lastDunnImportNote = note,
            )
        }
    }

    // 9. EIS Spectroscopy
    fun updateEis(transform: (EisInput) -> EisInput) {
        _uiState.update { state ->
            val next = transform(state.eisInput)
            state.copy(
                eisInput = next,
                eisResult = ElectrochemAdvancedEngine.calculateEis(next),
            )
        }
    }

    fun loadEisExample() {
        updateEis { input ->
            when (input.circuit) {
                EisCircuitType.SIMPLE_RC -> input.copy(
                    rsOhm = "2.4",
                    rctOhm = "26.0",
                    cdlUf = "85",
                    fMinHz = "0.1",
                    fMaxHz = "100000",
                    electrodeAreaCm2 = "1.54",
                    tempKelvin = "298.15",
                )
                EisCircuitType.RANDLES -> input.copy(
                    rsOhm = "2.5",
                    rctOhm = "28.0",
                    cdlUf = "90",
                    warburgSigma = "12.0",
                    fMinHz = "0.01",
                    fMaxHz = "100000",
                    electrodeAreaCm2 = "1.54",
                    tempKelvin = "298.15",
                )
                EisCircuitType.RANDLES_CPE -> input.copy(
                    rsOhm = "2.5",
                    rctOhm = "32.0",
                    cpeQ = "180",
                    cpeN = "0.86",
                    warburgSigma = "14.0",
                    fMinHz = "0.01",
                    fMaxHz = "100000",
                    electrodeAreaCm2 = "1.54",
                    tempKelvin = "298.15",
                )
                EisCircuitType.TWO_TIME_CONSTANT -> input.copy(
                    rsOhm = "2.2",
                    rSeiOhm = "10.5",
                    cSeiUf = "4.2",
                    rctOhm = "26.0",
                    cpeQ = "220",
                    cpeN = "0.84",
                    warburgSigma = "11.0",
                    fMinHz = "0.01",
                    fMaxHz = "100000",
                    electrodeAreaCm2 = "1.54",
                    tempKelvin = "298.15",
                )
            }
        }
    }

    fun clearEis() {
        _uiState.update {
            it.copy(
                eisInput = EisInput(circuit = it.eisInput.circuit),
                eisResult = CalcResult.Empty,
                lastEisImportNote = null,
            )
        }
    }

    fun applyEisImport(summary: EisImportSummary) {
        _uiState.update { state ->
            val next = state.eisInput.copy(
                rsOhm = if (state.eisInput.rsOhm.isBlank()) EnergyStorageEngine.formatValue(summary.estRsOhm, 2) else state.eisInput.rsOhm,
                rctOhm = if (state.eisInput.rctOhm.isBlank()) EnergyStorageEngine.formatValue(summary.estRctOhm, 2) else state.eisInput.rctOhm,
                fMinHz = EnergyStorageEngine.formatValue(summary.fMinHz, 3),
                fMaxHz = EnergyStorageEngine.formatValue(summary.fMaxHz, 1),
                measuredPoints = summary.points,
                importedFileName = summary.fileName,
            )
            val note = "${summary.fileName} · ${summary.pointCount} pts · est. Rₛ=${EnergyStorageEngine.formatValue(summary.estRsOhm, 2)} Ω, R_ct=${EnergyStorageEngine.formatValue(summary.estRctOhm, 1)} Ω"
            state.copy(
                eisInput = next,
                eisResult = ElectrochemAdvancedEngine.calculateEis(next),
                lastEisImportNote = note,
            )
        }
    }

    // History & Excel import management
    fun saveRecord(record: CalculationRecord) {
        _uiState.update { state ->
            state.copy(history = listOf(record) + state.history)
        }
    }

    fun importRecords(records: List<CalculationRecord>) {
        if (records.isEmpty()) return
        _uiState.update { state ->
            state.copy(history = records + state.history)
        }
    }

    fun applyCvImport(summary: com.example.ui.excel.CvImportSummary) {
        _uiState.update { state ->
            val next = state.cvInput.copy(
                area = EnergyStorageEngine.formatValue(summary.integratedArea, 3),
                areaUnit = summary.areaUnit,
                isFullLoop = true,
                voltageWindow = EnergyStorageEngine.formatValue(summary.deltaV, 3),
            )
            val note = "${summary.fileName} · ${summary.pointCount} pts · ∫I·dV=${EnergyStorageEngine.formatValue(summary.integratedArea, 2)} ${summary.areaUnit.label}, ΔV=${EnergyStorageEngine.formatValue(summary.deltaV, 2)} V"
            state.copy(
                cvInput = next,
                cvResult = EnergyStorageEngine.calculateCvCapacitance(next),
                lastCvImportNote = note,
            )
        }
    }

    fun applyGcdImport(summary: com.example.ui.excel.GcdImportSummary) {
        _uiState.update { state ->
            val next = state.gcdInput.copy(
                dischargeTime = EnergyStorageEngine.formatValue(summary.dischargeTime, 2),
                timeUnit = summary.timeUnit,
                voltageWindow = EnergyStorageEngine.formatValue(summary.deltaV, 3),
                irDrop = if (summary.irDrop > 0.0) EnergyStorageEngine.formatValue(summary.irDrop, 3) else "",
            )
            val irText = if (summary.irDrop > 0.0) ", IR=${EnergyStorageEngine.formatValue(summary.irDrop, 3)} V" else ""
            val note = "${summary.fileName} · ${summary.pointCount} pts · Δt=${EnergyStorageEngine.formatValue(summary.dischargeTime, 1)} ${summary.timeUnit.label}, ΔV=${EnergyStorageEngine.formatValue(summary.deltaV, 2)} V$irText"
            state.copy(
                gcdInput = next,
                gcdResult = EnergyStorageEngine.calculateGcdCapacitance(next),
                lastGcdImportNote = note,
            )
        }
    }

    fun deleteRecord(id: String) {
        _uiState.update { state ->
            state.copy(history = state.history.filterNot { it.id == id })
        }
    }

    fun clearAllHistory() {
        _uiState.update { it.copy(history = emptyList()) }
    }

    fun exportAllHistory(): String {
        val records = _uiState.value.history
        return buildString {
            appendLine("Elemensys VoltLab Cal — Session Calculation Report (${records.size} entries)")
            appendLine("=========================================")
            records.forEachIndexed { idx, rec ->
                appendLine()
                appendLine("#${idx + 1} [${rec.formattedTime}] ${rec.type.title} (${rec.modeLabel})")
                appendLine("  Result: ${rec.primaryValue} ${rec.primaryUnit}")
                appendLine("  Inputs: ${rec.inputsSummary}")
                if (rec.detailsSummary.isNotBlank()) {
                    appendLine("  Details: ${rec.detailsSummary}")
                }
            }
        }
    }
}
