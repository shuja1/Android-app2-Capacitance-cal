package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.CellSystemSelectorCard
import com.example.ui.components.CvLoopChart
import com.example.ui.components.ExcelImportBannerCard
import com.example.ui.components.ExpandableFormulaCard
import com.example.ui.components.GcdCurveChart
import com.example.ui.components.NumericInputField
import com.example.ui.components.NumericInputWithUnit
import com.example.ui.components.QuickActionBar
import com.example.ui.components.ResultHeroCard
import com.example.ui.components.ResultPlaceholderCard
import com.example.ui.components.SecondaryMetric
import com.example.ui.components.SectionCard
import com.example.ui.components.SegmentedModeSelector
import com.example.ui.domain.EnergyStorageEngine
import com.example.ui.model.BatteryCapacityInput
import com.example.ui.model.BatteryCapacityOutput
import com.example.ui.model.BatteryMode
import com.example.ui.model.CalcResult
import com.example.ui.model.CalculationRecord
import com.example.ui.model.CalculatorType
import com.example.ui.model.CurrentUnit
import com.example.ui.model.CvAreaUnit
import com.example.ui.model.CvCapacitanceInput
import com.example.ui.model.CvCapacitanceOutput
import com.example.ui.model.ElectrodeConfig
import com.example.ui.model.GcdCapacitanceInput
import com.example.ui.model.GcdCapacitanceOutput
import com.example.ui.model.GcdInputMode
import com.example.ui.model.MassUnit
import com.example.ui.model.ScanRateUnit
import com.example.ui.model.TimeUnit

@Composable
fun BatteryCapacityPanel(
    input: BatteryCapacityInput,
    result: CalcResult<BatteryCapacityOutput>,
    onUpdate: ((BatteryCapacityInput) -> BatteryCapacityInput) -> Unit,
    onLoadExample: () -> Unit,
    onClear: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onSave: (CalculationRecord) -> Unit,
    onExportExcel: (CalculationRecord) -> Unit,
) {
    val type = CalculatorType.BATTERY_CAPACITY

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SegmentedModeSelector(
            options = BatteryMode.entries,
            selected = input.mode,
            labelProvider = { it.label },
            onSelect = { mode -> onUpdate { it.copy(mode = mode) } },
        )

        QuickActionBar(onLoadExample = onLoadExample, onClear = onClear)

        SectionCard(title = "Parameters") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (input.mode) {
                    BatteryMode.DISCHARGE -> {
                        NumericInputWithUnit(
                            label = "Discharge Current (I)",
                            value = input.current,
                            onValueChange = { v -> onUpdate { it.copy(current = v) } },
                            placeholder = "e.g., 500",
                            selectedUnit = input.currentUnit,
                            units = CurrentUnit.entries,
                            onUnitSelected = { u -> onUpdate { it.copy(currentUnit = u) } },
                            testTag = "battery_current_input",
                        )
                        NumericInputWithUnit(
                            label = "Discharge Time (t)",
                            value = input.time,
                            onValueChange = { v -> onUpdate { it.copy(time = v) } },
                            placeholder = "e.g., 6.4",
                            selectedUnit = input.timeUnit,
                            units = TimeUnit.entries,
                            onUnitSelected = { u -> onUpdate { it.copy(timeUnit = u) } },
                            testTag = "battery_time_input",
                        )
                        NumericInputField(
                            label = "Nominal Voltage (Optional)",
                            value = input.nominalVoltage,
                            onValueChange = { v -> onUpdate { it.copy(nominalVoltage = v) } },
                            placeholder = "e.g., 3.7",
                            unitLabel = "V",
                            helperText = "Adds total energy in Wh.",
                            testTag = "battery_voltage_input",
                            imeAction = ImeAction.Done,
                        )
                    }

                    BatteryMode.SPECIFIC -> {
                        NumericInputWithUnit(
                            label = "Current (I)",
                            value = input.current,
                            onValueChange = { v -> onUpdate { it.copy(current = v) } },
                            placeholder = "e.g., 2.5",
                            selectedUnit = input.currentUnit,
                            units = CurrentUnit.entries,
                            onUnitSelected = { u -> onUpdate { it.copy(currentUnit = u) } },
                            testTag = "battery_current_input",
                        )
                        NumericInputWithUnit(
                            label = "Discharge Time (Δt)",
                            value = input.time,
                            onValueChange = { v -> onUpdate { it.copy(time = v) } },
                            placeholder = "e.g., 10",
                            selectedUnit = input.timeUnit,
                            units = TimeUnit.entries,
                            onUnitSelected = { u -> onUpdate { it.copy(timeUnit = u) } },
                            testTag = "battery_time_input",
                        )
                        NumericInputWithUnit(
                            label = "Active Mass (m)",
                            value = input.mass,
                            onValueChange = { v -> onUpdate { it.copy(mass = v) } },
                            placeholder = "e.g., 150",
                            selectedUnit = input.massUnit,
                            units = MassUnit.entries,
                            onUnitSelected = { u -> onUpdate { it.copy(massUnit = u) } },
                            testTag = "battery_mass_input",
                        )
                        NumericInputField(
                            label = "Average Voltage (Optional)",
                            value = input.nominalVoltage,
                            onValueChange = { v -> onUpdate { it.copy(nominalVoltage = v) } },
                            placeholder = "e.g., 3.6",
                            unitLabel = "V",
                            testTag = "battery_voltage_input",
                            imeAction = ImeAction.Done,
                        )
                    }

                    BatteryMode.THEORETICAL -> {
                        NumericInputField(
                            label = "Electrons Transferred (n)",
                            value = input.electronsN,
                            onValueChange = { v -> onUpdate { it.copy(electronsN = v) } },
                            placeholder = "e.g., 1",
                            unitLabel = "mol e⁻",
                            testTag = "battery_electrons_input",
                        )
                        NumericInputField(
                            label = "Molar Mass (M)",
                            value = input.molarMass,
                            onValueChange = { v -> onUpdate { it.copy(molarMass = v) } },
                            placeholder = "e.g., 97.87 (LiCoO₂)",
                            unitLabel = "g/mol",
                            helperText = "Uses F = 96,485.332 C/mol.",
                            testTag = "battery_molar_mass_input",
                        )
                        NumericInputField(
                            label = "Nominal Voltage (Optional)",
                            value = input.nominalVoltage,
                            onValueChange = { v -> onUpdate { it.copy(nominalVoltage = v) } },
                            placeholder = "e.g., 3.9",
                            unitLabel = "V",
                            testTag = "battery_voltage_input",
                            imeAction = ImeAction.Done,
                        )
                    }
                }
            }
        }

        when (result) {
            is CalcResult.Empty -> ResultPlaceholderCard()
            is CalcResult.Error -> ResultPlaceholderCard(errorMessage = result.message)
            is CalcResult.Success -> {
                val out = result.data
                val valStr = EnergyStorageEngine.formatValue(out.primaryValue, 2)
                val metrics = buildList {
                    out.capacityMah?.let { add(SecondaryMetric("Capacity (mAh)", EnergyStorageEngine.formatValue(it, 1), "mAh")) }
                    out.capacityAh?.let { add(SecondaryMetric("Capacity (Ah)", EnergyStorageEngine.formatValue(it, 3), "Ah")) }
                    out.chargeCoulombs?.let { add(SecondaryMetric("Charge (Q)", EnergyStorageEngine.formatValue(it, 1), "C")) }
                    out.specificCPerG?.let { add(SecondaryMetric("Specific Charge", EnergyStorageEngine.formatValue(it, 1), "C/g")) }
                    out.energyWh?.let { add(SecondaryMetric("Total Energy", EnergyStorageEngine.formatValue(it, 2), "Wh")) }
                    out.energyJPerG?.let { add(SecondaryMetric("Energy (J/g)", EnergyStorageEngine.formatValue(it, 1), "J/g")) }
                }
                val summary = when (input.mode) {
                    BatteryMode.DISCHARGE -> "${input.current} ${input.currentUnit.label} × ${input.time} ${input.timeUnit.label}"
                    BatteryMode.SPECIFIC -> "${input.current} ${input.currentUnit.label}, ${input.time} ${input.timeUnit.label}, ${input.mass} ${input.massUnit.label}"
                    BatteryMode.THEORETICAL -> "n=${input.electronsN}, M=${input.molarMass} g/mol"
                }
                val record = CalculationRecord(
                    type = type,
                    modeLabel = input.mode.label,
                    primaryValue = valStr,
                    primaryUnit = out.primaryUnit,
                    inputsSummary = summary,
                    detailsSummary = out.note ?: metrics.take(2).joinToString(" · ") { "${it.label}: ${it.value} ${it.unit}" },
                )

                ResultHeroCard(
                    label = if (input.mode == BatteryMode.THEORETICAL) "Theoretical Specific Capacity" else "Battery Capacity",
                    primaryValue = valStr,
                    primaryUnit = out.primaryUnit,
                    badgeText = input.mode.label,
                    secondaryMetrics = metrics,
                    onCopy = { onCopy("$valStr ${out.primaryUnit}") },
                    onShare = { onShare(record.toShareText()) },
                    onSave = { onSave(record) },
                    onExportExcel = { onExportExcel(record) },
                )
            }
        }

        ExpandableFormulaCard(equation = type.formulaEquation, notes = type.formulaNotes)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CvCapacitancePanel(
    input: CvCapacitanceInput,
    result: CalcResult<CvCapacitanceOutput>,
    onUpdate: ((CvCapacitanceInput) -> CvCapacitanceInput) -> Unit,
    onLoadExample: () -> Unit,
    onClear: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onSave: (CalculationRecord) -> Unit,
    onExportExcel: (CalculationRecord) -> Unit,
    onImportCvExcel: () -> Unit,
    importedCvNote: String? = null,
    onSendToEnergy: (csFg: Double, deltaV: Double, system: com.example.ui.model.CellSystem) -> Unit,
) {
    val type = CalculatorType.CV_CAPACITANCE

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        QuickActionBar(onLoadExample = onLoadExample, onClear = onClear)

        ExcelImportBannerCard(
            title = "Import CV Data from Excel",
            subtitle = "Auto-integrates loop area (Columns: Potential V, Current mA/A)",
            importedNote = importedCvNote,
            onImportClick = onImportCvExcel,
            testTag = "import_cv_excel_card",
        )

        CellSystemSelectorCard(
            selectedConfig = input.config,
            onSelectConfig = { cfg -> onUpdate { it.copy(config = cfg) } },
            testTagPrefix = "cv_config",
        )

        SectionCard(title = "Loop Area Integration") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Area Integration Type", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SegmentedModeSelector(
                    options = listOf(true, false),
                    selected = input.isFullLoop,
                    labelProvider = { if (it) "Full Loop (÷2)" else "Single Sweep (÷1)" },
                    onSelect = { full -> onUpdate { it.copy(isFullLoop = full) } },
                )
            }
        }

        SectionCard(title = "Cyclic Voltammetry Inputs") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NumericInputWithUnit(
                    label = "Integrated Area (∫I·dV)",
                    value = input.area,
                    onValueChange = { v -> onUpdate { it.copy(area = v) } },
                    placeholder = "e.g., 16.8",
                    selectedUnit = input.areaUnit,
                    units = CvAreaUnit.entries,
                    onUnitSelected = { u -> onUpdate { it.copy(areaUnit = u) } },
                    testTag = "cv_area_input",
                )
                NumericInputWithUnit(
                    label = "Active Mass (m)",
                    value = input.mass,
                    onValueChange = { v -> onUpdate { it.copy(mass = v) } },
                    placeholder = "e.g., 2.0",
                    selectedUnit = input.massUnit,
                    units = MassUnit.entries,
                    onUnitSelected = { u -> onUpdate { it.copy(massUnit = u) } },
                    testTag = "cv_mass_input",
                )
                NumericInputWithUnit(
                    label = "Scan Rate (v)",
                    value = input.scanRate,
                    onValueChange = { v -> onUpdate { it.copy(scanRate = v) } },
                    placeholder = "e.g., 10",
                    selectedUnit = input.scanRateUnit,
                    units = ScanRateUnit.entries,
                    onUnitSelected = { u -> onUpdate { it.copy(scanRateUnit = u) } },
                    testTag = "cv_scan_rate_input",
                )
                NumericInputField(
                    label = "Potential Window (ΔV)",
                    value = input.voltageWindow,
                    onValueChange = { v -> onUpdate { it.copy(voltageWindow = v) } },
                    placeholder = "e.g., 1.0",
                    unitLabel = "V",
                    testTag = "cv_voltage_input",
                    imeAction = ImeAction.Done,
                )
            }
        }

        when (result) {
            is CalcResult.Empty -> ResultPlaceholderCard()
            is CalcResult.Error -> ResultPlaceholderCard(errorMessage = result.message)
            is CalcResult.Success -> {
                val out = result.data
                val valStr = EnergyStorageEngine.formatValue(out.specificCapacitanceFg, 2)
                val record = CalculationRecord(
                    type = type,
                    modeLabel = input.config.shortLabel,
                    primaryValue = valStr,
                    primaryUnit = "F/g",
                    inputsSummary = "∫I·dV=${input.area} ${input.areaUnit.label}, m=${input.mass} ${input.massUnit.label}, v=${input.scanRate} ${input.scanRateUnit.label}, ΔV=${input.voltageWindow} V",
                    detailsSummary = "Q=${EnergyStorageEngine.formatValue(out.specificChargeCg, 1)} C/g · Cell C=${EnergyStorageEngine.formatValue(out.cellCapacitanceF, 3)} F",
                )

                val secondaryList = buildList {
                    if (out.isSwagelok2E) {
                        add(SecondaryMetric("Full-Cell C_cell", EnergyStorageEngine.formatValue(out.deviceCellCapacitanceFg, 2), "F/g"))
                    } else {
                        add(SecondaryMetric("Gravimetric (mF/g)", EnergyStorageEngine.formatValue(out.specificCapacitanceMfg, 1), "mF/g"))
                    }
                    add(SecondaryMetric("Specific Charge", EnergyStorageEngine.formatValue(out.specificChargeCg, 1), "C/g"))
                    add(SecondaryMetric("Equiv. Capacity", EnergyStorageEngine.formatValue(out.equivalentMahPerG, 2), "mAh/g"))
                    add(SecondaryMetric("Device Capacitance", EnergyStorageEngine.formatValue(out.cellCapacitanceF, 3), "F"))
                }

                ResultHeroCard(
                    label = if (out.isSwagelok2E) "Specific Capacitance · Swagelok Type 2" else "Specific Capacitance · 3-Electrode",
                    primaryValue = valStr,
                    primaryUnit = "F/g",
                    badgeText = input.config.shortLabel,
                    secondaryMetrics = secondaryList,
                    onCopy = { onCopy("$valStr F/g") },
                    onShare = { onShare(record.toShareText()) },
                    onSave = { onSave(record) },
                    onExportExcel = { onExportExcel(record) },
                    extraActionLabel = stringResource(R.string.action_send_to_energy),
                    onExtraAction = {
                        onSendToEnergy(out.deviceCellCapacitanceFg, out.voltageWindowV, input.config.system)
                    },
                )

                CvLoopChart(
                    voltageWindowV = out.voltageWindowV,
                    scanRateVs = out.scanRateVs,
                    isFullLoop = input.isFullLoop,
                )
            }
        }

        ExpandableFormulaCard(equation = type.formulaEquation, notes = type.formulaNotes)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GcdCapacitancePanel(
    input: GcdCapacitanceInput,
    result: CalcResult<GcdCapacitanceOutput>,
    onUpdate: ((GcdCapacitanceInput) -> GcdCapacitanceInput) -> Unit,
    onLoadExample: () -> Unit,
    onClear: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onSave: (CalculationRecord) -> Unit,
    onExportExcel: (CalculationRecord) -> Unit,
    onImportGcdExcel: () -> Unit,
    importedGcdNote: String? = null,
    onSendToEnergy: (csFg: Double, deltaV: Double, dischargeTimeS: Double, system: com.example.ui.model.CellSystem) -> Unit,
) {
    val type = CalculatorType.GCD_CAPACITANCE

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SegmentedModeSelector(
            options = GcdInputMode.entries,
            selected = input.mode,
            labelProvider = { it.label },
            onSelect = { m -> onUpdate { it.copy(mode = m) } },
        )

        QuickActionBar(onLoadExample = onLoadExample, onClear = onClear)

        ExcelImportBannerCard(
            title = "Import GCD Data from Excel",
            subtitle = "Auto-extracts Δt, ΔV & IR drop (Columns: Time s, Voltage V)",
            importedNote = importedGcdNote,
            onImportClick = onImportGcdExcel,
            testTag = "import_gcd_excel_card",
        )

        CellSystemSelectorCard(
            selectedConfig = input.config,
            onSelectConfig = { cfg -> onUpdate { it.copy(config = cfg) } },
            testTagPrefix = "gcd_config",
        )

        SectionCard(title = "Galvanostatic Discharge Inputs") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (input.mode) {
                    GcdInputMode.CURRENT_MASS -> {
                        NumericInputWithUnit(
                            label = "Discharge Current (I)",
                            value = input.current,
                            onValueChange = { v -> onUpdate { it.copy(current = v) } },
                            placeholder = "e.g., 4.0",
                            selectedUnit = input.currentUnit,
                            units = CurrentUnit.entries,
                            onUnitSelected = { u -> onUpdate { it.copy(currentUnit = u) } },
                            testTag = "gcd_current_input",
                        )
                        NumericInputWithUnit(
                            label = "Active Mass (m)",
                            value = input.mass,
                            onValueChange = { v -> onUpdate { it.copy(mass = v) } },
                            placeholder = "e.g., 2.0",
                            selectedUnit = input.massUnit,
                            units = MassUnit.entries,
                            onUnitSelected = { u -> onUpdate { it.copy(massUnit = u) } },
                            testTag = "gcd_mass_input",
                        )
                    }

                    GcdInputMode.CURRENT_DENSITY -> {
                        NumericInputField(
                            label = "Current Density (j)",
                            value = input.currentDensityAg,
                            onValueChange = { v -> onUpdate { it.copy(currentDensityAg = v) } },
                            placeholder = "e.g., 1.0",
                            unitLabel = "A/g",
                            testTag = "gcd_density_input",
                        )
                    }
                }
                NumericInputWithUnit(
                    label = "Discharge Time (Δt)",
                    value = input.dischargeTime,
                    onValueChange = { v -> onUpdate { it.copy(dischargeTime = v) } },
                    placeholder = "e.g., 185",
                    selectedUnit = input.timeUnit,
                    units = TimeUnit.entries,
                    onUnitSelected = { u -> onUpdate { it.copy(timeUnit = u) } },
                    testTag = "gcd_time_input",
                )
                NumericInputField(
                    label = "Potential Window (ΔV)",
                    value = input.voltageWindow,
                    onValueChange = { v -> onUpdate { it.copy(voltageWindow = v) } },
                    placeholder = "e.g., 1.0",
                    unitLabel = "V",
                    testTag = "gcd_voltage_input",
                )
                NumericInputField(
                    label = "IR Drop Correction (Optional)",
                    value = input.irDrop,
                    onValueChange = { v -> onUpdate { it.copy(irDrop = v) } },
                    placeholder = "e.g., 0.05",
                    unitLabel = "V",
                    helperText = "Uses ΔV_eff = ΔV − ΔV_IR for ohmic-corrected capacitance.",
                    testTag = "gcd_ir_drop_input",
                    imeAction = ImeAction.Done,
                )
            }
        }

        when (result) {
            is CalcResult.Empty -> ResultPlaceholderCard()
            is CalcResult.Error -> ResultPlaceholderCard(errorMessage = result.message)
            is CalcResult.Success -> {
                val out = result.data
                val valStr = EnergyStorageEngine.formatValue(out.specificCapacitanceFg, 2)
                val record = CalculationRecord(
                    type = type,
                    modeLabel = "${input.mode.label} · ${input.config.shortLabel}",
                    primaryValue = valStr,
                    primaryUnit = "F/g",
                    inputsSummary = "j=${EnergyStorageEngine.formatValue(out.currentDensityAg)} A/g, Δt=${EnergyStorageEngine.formatValue(out.dischargeTimeS, 1)} s, ΔV_eff=${EnergyStorageEngine.formatValue(out.effectiveDeltaV)} V",
                    detailsSummary = "Est. E=${EnergyStorageEngine.formatValue(out.estEnergyWhKg)} Wh/kg · P=${EnergyStorageEngine.formatValue(out.estPowerWKg, 0)} W/kg",
                )

                val gcdSecondary = buildList {
                    if (out.isSwagelok2E) {
                        add(SecondaryMetric("Full-Cell C_cell", EnergyStorageEngine.formatValue(out.deviceCellCapacitanceFg, 2), "F/g"))
                    } else {
                        add(SecondaryMetric("Effective ΔV", EnergyStorageEngine.formatValue(out.effectiveDeltaV, 3), "V"))
                    }
                    add(SecondaryMetric("Current Density", EnergyStorageEngine.formatValue(out.currentDensityAg, 2), "A/g"))
                    add(SecondaryMetric("Est. Energy Density", EnergyStorageEngine.formatValue(out.estEnergyWhKg, 2), "Wh/kg"))
                    add(SecondaryMetric("Est. Power Density", EnergyStorageEngine.formatValue(out.estPowerWKg, 1), "W/kg"))
                }

                ResultHeroCard(
                    label = if (out.isSwagelok2E) "GCD Capacitance · Swagelok Type 2" else "GCD Capacitance · 3-Electrode",
                    primaryValue = valStr,
                    primaryUnit = "F/g",
                    badgeText = if (out.irDropV > 0.0) "IR-corrected" else input.config.shortLabel,
                    secondaryMetrics = gcdSecondary,
                    onCopy = { onCopy("$valStr F/g") },
                    onShare = { onShare(record.toShareText()) },
                    onSave = { onSave(record) },
                    onExportExcel = { onExportExcel(record) },
                    extraActionLabel = stringResource(R.string.action_send_to_energy),
                    onExtraAction = {
                        onSendToEnergy(out.deviceCellCapacitanceFg, out.effectiveDeltaV, out.dischargeTimeS, input.config.system)
                    },
                )

                GcdCurveChart(
                    voltageWindowV = out.effectiveDeltaV + out.irDropV,
                    irDropV = out.irDropV,
                    dischargeTimeS = out.dischargeTimeS,
                )
            }
        }

        ExpandableFormulaCard(equation = type.formulaEquation, notes = type.formulaNotes)
    }
}
