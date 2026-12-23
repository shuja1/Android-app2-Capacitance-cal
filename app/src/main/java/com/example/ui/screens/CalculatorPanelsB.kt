package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.animation.AnimatedVisibility
import com.example.ui.components.CellArchitectureDiagram
import com.example.ui.components.DodBatteryBarChart
import com.example.ui.components.EfficiencyBreakdownBars
import com.example.ui.components.ExpandableFormulaCard
import com.example.ui.components.NumericInputField
import com.example.ui.components.NumericInputWithUnit
import com.example.ui.components.QuickActionBar
import com.example.ui.components.RagonePlotChart
import com.example.ui.components.ResultHeroCard
import com.example.ui.components.ResultPlaceholderCard
import com.example.ui.components.RetentionCurveChart
import com.example.ui.components.SecondaryMetric
import com.example.ui.components.SectionCard
import com.example.ui.components.SegmentedModeSelector
import com.example.ui.domain.EnergyStorageEngine
import com.example.ui.model.CalcResult
import com.example.ui.model.CalculationRecord
import com.example.ui.model.CalculatorType
import com.example.ui.model.CapacitanceUnit
import com.example.ui.model.CapacityUnit
import com.example.ui.model.CellSystem
import com.example.ui.model.DodInput
import com.example.ui.model.DodMode
import com.example.ui.model.DodOutput
import com.example.ui.model.EfficiencyMode
import com.example.ui.model.EnergyCapBasis
import com.example.ui.model.EnergyPowerInput
import com.example.ui.model.EnergyPowerMode
import com.example.ui.model.EnergyPowerOutput
import com.example.ui.model.EnergyUnit
import com.example.ui.model.MassUnit
import com.example.ui.model.PowerUnit
import com.example.ui.model.RetentionInput
import com.example.ui.model.RetentionOutput
import com.example.ui.model.SystemEfficiencyInput
import com.example.ui.model.SystemEfficiencyOutput
import com.example.ui.model.TimeUnit
import com.example.ui.theme.LocalVoltLabColors

@Composable
fun EnergyPowerPanel(
    input: EnergyPowerInput,
    result: CalcResult<EnergyPowerOutput>,
    onUpdate: ((EnergyPowerInput) -> EnergyPowerInput) -> Unit,
    onLoadExample: () -> Unit,
    onClear: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onSave: (CalculationRecord) -> Unit,
    onExportExcel: (CalculationRecord) -> Unit,
) {
    val type = CalculatorType.ENERGY_POWER_DENSITY

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SegmentedModeSelector(
            options = EnergyPowerMode.entries,
            selected = input.mode,
            labelProvider = { it.label },
            onSelect = { m -> onUpdate { it.copy(mode = m) } },
        )

        QuickActionBar(onLoadExample = onLoadExample, onClear = onClear)

        SectionCard(title = "Device / Material Inputs") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (input.mode) {
                    EnergyPowerMode.SUPERCAPACITOR -> {
                        SegmentedModeSelector(
                            options = CellSystem.entries,
                            selected = input.cellSystem,
                            labelProvider = { it.label },
                            onSelect = { sys -> onUpdate { it.copy(cellSystem = sys) } },
                        )
                        CellArchitectureDiagram(system = input.cellSystem)
                        AnimatedVisibility(visible = input.cellSystem == CellSystem.SWAGELOK_2E) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SegmentedModeSelector(
                                    options = EnergyCapBasis.entries,
                                    selected = input.capBasis,
                                    labelProvider = { it.label },
                                    onSelect = { basis -> onUpdate { it.copy(capBasis = basis) } },
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = input.capBasis.hint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                        NumericInputWithUnit(
                            label = if (input.cellSystem == CellSystem.SWAGELOK_2E && input.capBasis == EnergyCapBasis.DEVICE_CELL) {
                                "Full-Cell Capacitance (C_cell)"
                            } else {
                                "Specific Capacitance (C_s)"
                            },
                            value = input.specificCap,
                            onValueChange = { v -> onUpdate { it.copy(specificCap = v) } },
                            placeholder = "e.g., 220",
                            selectedUnit = input.capUnit,
                            units = CapacitanceUnit.entries,
                            onUnitSelected = { u -> onUpdate { it.copy(capUnit = u) } },
                            testTag = "energy_cap_input",
                        )
                        NumericInputField(
                            label = "Operating Voltage (ΔV)",
                            value = input.voltageWindow,
                            onValueChange = { v -> onUpdate { it.copy(voltageWindow = v) } },
                            placeholder = "e.g., 2.5",
                            unitLabel = "V",
                            testTag = "energy_voltage_input",
                        )
                        NumericInputWithUnit(
                            label = "Discharge Time (Δt)",
                            value = input.dischargeTime,
                            onValueChange = { v -> onUpdate { it.copy(dischargeTime = v) } },
                            placeholder = "e.g., 120",
                            selectedUnit = input.timeUnit,
                            units = TimeUnit.entries,
                            onUnitSelected = { u -> onUpdate { it.copy(timeUnit = u) } },
                            testTag = "energy_time_input",
                        )
                        NumericInputField(
                            label = "ESR (Optional for P_max)",
                            value = input.esrOhm,
                            onValueChange = { v -> onUpdate { it.copy(esrOhm = v) } },
                            placeholder = "e.g., 1.2",
                            unitLabel = "Ω",
                            testTag = "energy_esr_input",
                        )
                        NumericInputWithUnit(
                            label = "Active Mass (Optional for P_max)",
                            value = input.mass,
                            onValueChange = { v -> onUpdate { it.copy(mass = v) } },
                            placeholder = "e.g., 10",
                            selectedUnit = input.massUnit,
                            units = MassUnit.entries,
                            onUnitSelected = { u -> onUpdate { it.copy(massUnit = u) } },
                            testTag = "energy_mass_input",
                        )
                    }

                    EnergyPowerMode.BATTERY -> {
                        NumericInputField(
                            label = "Specific Capacity (C_sp)",
                            value = input.specificCapacityMahG,
                            onValueChange = { v -> onUpdate { it.copy(specificCapacityMahG = v) } },
                            placeholder = "e.g., 170",
                            unitLabel = "mAh/g",
                            testTag = "energy_bat_cap_input",
                        )
                        NumericInputField(
                            label = "Avg Discharge Voltage (V_avg)",
                            value = input.avgVoltage,
                            onValueChange = { v -> onUpdate { it.copy(avgVoltage = v) } },
                            placeholder = "e.g., 3.7",
                            unitLabel = "V",
                            testTag = "energy_bat_voltage_input",
                        )
                        NumericInputWithUnit(
                            label = "Discharge Time (Δt)",
                            value = input.dischargeTime,
                            onValueChange = { v -> onUpdate { it.copy(dischargeTime = v) } },
                            placeholder = "e.g., 1.0",
                            selectedUnit = input.timeUnit,
                            units = TimeUnit.entries,
                            onUnitSelected = { u -> onUpdate { it.copy(timeUnit = u) } },
                            testTag = "energy_time_input",
                        )
                    }
                }
                NumericInputField(
                    label = "Electrode Density (Optional)",
                    value = input.densityGcm3,
                    onValueChange = { v -> onUpdate { it.copy(densityGcm3 = v) } },
                    placeholder = "e.g., 1.1",
                    unitLabel = "g/cm³",
                    helperText = "Enables volumetric energy (Wh/L) & power (W/L).",
                    testTag = "energy_density_input",
                    imeAction = ImeAction.Done,
                )
            }
        }

        when (result) {
            is CalcResult.Empty -> ResultPlaceholderCard()
            is CalcResult.Error -> ResultPlaceholderCard(errorMessage = result.message)
            is CalcResult.Success -> {
                val out = result.data
                val eStr = EnergyStorageEngine.formatValue(out.energyWhKg, 2)
                val pStr = EnergyStorageEngine.formatValue(out.powerWKg, 1)
                val metrics = buildList {
                    add(SecondaryMetric("Power Density", pStr, "W/kg"))
                    add(SecondaryMetric("Power (kW/kg)", EnergyStorageEngine.formatValue(out.powerKwKg, 2), "kW/kg"))
                    add(SecondaryMetric("Specific Energy", EnergyStorageEngine.formatValue(out.energyJg, 1), "J/g"))
                    if (input.mode == EnergyPowerMode.SUPERCAPACITOR && input.cellSystem == CellSystem.SWAGELOK_2E && input.capBasis == EnergyCapBasis.SYMMETRIC_ELECTRODE) {
                        out.effectiveCellCsFg?.let {
                            add(SecondaryMetric("Cell C_cell (÷4)", EnergyStorageEngine.formatValue(it, 2), "F/g"))
                        }
                    }
                    out.maxPowerEsrWKg?.let {
                        add(SecondaryMetric("Max Power (ESR)", EnergyStorageEngine.formatValue(it / 1000.0, 2), "kW/kg"))
                    }
                    out.energyVolWhL?.let {
                        add(SecondaryMetric("Vol. Energy", EnergyStorageEngine.formatValue(it, 1), "Wh/L"))
                    }
                    out.powerVolWL?.let {
                        add(SecondaryMetric("Vol. Power", EnergyStorageEngine.formatValue(it, 0), "W/L"))
                    }
                }
                val summary = when (input.mode) {
                    EnergyPowerMode.SUPERCAPACITOR -> "C=${input.specificCap} ${input.capUnit.label}, ΔV=${input.voltageWindow} V, t=${input.dischargeTime} ${input.timeUnit.label}"
                    EnergyPowerMode.BATTERY -> "C=${input.specificCapacityMahG} mAh/g, V=${input.avgVoltage} V, t=${input.dischargeTime} ${input.timeUnit.label}"
                }
                val record = CalculationRecord(
                    type = type,
                    modeLabel = input.mode.label,
                    primaryValue = eStr,
                    primaryUnit = "Wh/kg",
                    inputsSummary = summary,
                    detailsSummary = "P=$pStr W/kg · ${out.classificationLabel}",
                )

                ResultHeroCard(
                    label = "Energy Density",
                    primaryValue = eStr,
                    primaryUnit = "Wh/kg",
                    badgeText = out.classificationLabel,
                    secondaryMetrics = metrics,
                    onCopy = { onCopy("E = $eStr Wh/kg, P = $pStr W/kg") },
                    onShare = { onShare(record.toShareText()) },
                    onSave = { onSave(record) },
                    onExportExcel = { onExportExcel(record) },
                )

                RagonePlotChart(energyWhKg = out.energyWhKg, powerWKg = out.powerWKg)
            }
        }

        ExpandableFormulaCard(equation = type.formulaEquation, notes = type.formulaNotes)
    }
}

@Composable
fun SystemEfficiencyPanel(
    input: SystemEfficiencyInput,
    result: CalcResult<SystemEfficiencyOutput>,
    onUpdate: ((SystemEfficiencyInput) -> SystemEfficiencyInput) -> Unit,
    onLoadExample: () -> Unit,
    onClear: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onSave: (CalculationRecord) -> Unit,
    onExportExcel: (CalculationRecord) -> Unit,
) {
    val type = CalculatorType.SYSTEM_EFFICIENCY
    val ext = LocalVoltLabColors.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SegmentedModeSelector(
            options = EfficiencyMode.entries,
            selected = input.mode,
            labelProvider = { it.label },
            onSelect = { m -> onUpdate { it.copy(mode = m) } },
        )

        QuickActionBar(onLoadExample = onLoadExample, onClear = onClear)

        SectionCard(title = "Efficiency Measurements") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (input.mode) {
                    EfficiencyMode.CELL -> {
                        NumericInputWithUnit(
                            label = "Charge Capacity (Q_c)",
                            value = input.chargeCap,
                            onValueChange = { v -> onUpdate { it.copy(chargeCap = v) } },
                            placeholder = "e.g., 3200",
                            selectedUnit = input.capUnit,
                            units = CapacityUnit.entries,
                            onUnitSelected = { u -> onUpdate { it.copy(capUnit = u) } },
                            testTag = "eff_qc_input",
                        )
                        NumericInputWithUnit(
                            label = "Discharge Capacity (Q_d)",
                            value = input.dischargeCap,
                            onValueChange = { v -> onUpdate { it.copy(dischargeCap = v) } },
                            placeholder = "e.g., 3168",
                            selectedUnit = input.capUnit,
                            units = CapacityUnit.entries,
                            onUnitSelected = { u -> onUpdate { it.copy(capUnit = u) } },
                            testTag = "eff_qd_input",
                        )
                        NumericInputField(
                            label = "Average Charge Voltage (V_c)",
                            value = input.avgChargeV,
                            onValueChange = { v -> onUpdate { it.copy(avgChargeV = v) } },
                            placeholder = "e.g., 3.85",
                            unitLabel = "V",
                            testTag = "eff_vc_input",
                        )
                        NumericInputField(
                            label = "Average Discharge Voltage (V_d)",
                            value = input.avgDischargeV,
                            onValueChange = { v -> onUpdate { it.copy(avgDischargeV = v) } },
                            placeholder = "e.g., 3.68",
                            unitLabel = "V",
                            testTag = "eff_vd_input",
                            imeAction = ImeAction.Done,
                        )
                    }

                    EfficiencyMode.ROUND_TRIP -> {
                        NumericInputWithUnit(
                            label = "Total Energy Input (E_in)",
                            value = input.energyIn,
                            onValueChange = { v -> onUpdate { it.copy(energyIn = v) } },
                            placeholder = "e.g., 100",
                            selectedUnit = input.energyUnit,
                            units = EnergyUnit.entries,
                            onUnitSelected = { u -> onUpdate { it.copy(energyUnit = u) } },
                            testTag = "eff_ein_input",
                        )
                        NumericInputWithUnit(
                            label = "Storage Energy Output (E_out)",
                            value = input.energyOut,
                            onValueChange = { v -> onUpdate { it.copy(energyOut = v) } },
                            placeholder = "e.g., 91.5",
                            selectedUnit = input.energyUnit,
                            units = EnergyUnit.entries,
                            onUnitSelected = { u -> onUpdate { it.copy(energyUnit = u) } },
                            testTag = "eff_eout_input",
                        )
                        NumericInputField(
                            label = "Inverter / PCS Efficiency",
                            value = input.pcsEfficiencyPct,
                            onValueChange = { v -> onUpdate { it.copy(pcsEfficiencyPct = v) } },
                            placeholder = "e.g., 96.5",
                            unitLabel = "%",
                            testTag = "eff_pcs_input",
                        )
                        NumericInputField(
                            label = "Auxiliary / BOS Loss",
                            value = input.auxLossPct,
                            onValueChange = { v -> onUpdate { it.copy(auxLossPct = v) } },
                            placeholder = "e.g., 2.0",
                            unitLabel = "%",
                            testTag = "eff_aux_input",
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
                val valStr = EnergyStorageEngine.formatValue(out.primaryEfficiencyPct, 2)
                val badge = when {
                    out.primaryEfficiencyPct >= 90 -> "Optimal"
                    out.primaryEfficiencyPct >= 78 -> "Good"
                    else -> "High Loss"
                }
                val metrics = buildList {
                    out.coulombicPct?.let { add(SecondaryMetric("Coulombic (CE)", EnergyStorageEngine.formatValue(it, 2), "%")) }
                    out.voltaicPct?.let { add(SecondaryMetric("Voltaic (VE)", EnergyStorageEngine.formatValue(it, 2), "%")) }
                    out.storageOnlyPct?.let { add(SecondaryMetric("Cell / Bank η", EnergyStorageEngine.formatValue(it, 2), "%")) }
                    out.pcsEffPct?.let { add(SecondaryMetric("PCS Efficiency", EnergyStorageEngine.formatValue(it, 1), "%")) }
                    add(SecondaryMetric("Total Loss", EnergyStorageEngine.formatValue(out.totalLossPct, 2), "%"))
                    out.energyLostAmount?.let {
                        add(SecondaryMetric("Energy Lost", EnergyStorageEngine.formatValue(it, 2), out.energyUnitLabel ?: ""))
                    }
                }
                val record = CalculationRecord(
                    type = type,
                    modeLabel = input.mode.label,
                    primaryValue = valStr,
                    primaryUnit = "%",
                    inputsSummary = if (input.mode == EfficiencyMode.CELL) {
                        "Q=${input.dischargeCap}/${input.chargeCap} ${input.capUnit.label}, V=${input.avgDischargeV}/${input.avgChargeV} V"
                    } else {
                        "E=${input.energyOut}/${input.energyIn} ${input.energyUnit.label}, PCS=${input.pcsEfficiencyPct}%, Aux=${input.auxLossPct}%"
                    },
                    detailsSummary = "Loss: ${EnergyStorageEngine.formatValue(out.totalLossPct, 2)}%",
                )

                ResultHeroCard(
                    label = if (input.mode == EfficiencyMode.CELL) "Energy Efficiency (EE)" else "Round-Trip System Efficiency",
                    primaryValue = valStr,
                    primaryUnit = "%",
                    badgeText = badge,
                    secondaryMetrics = metrics,
                    onCopy = { onCopy("$valStr%") },
                    onShare = { onShare(record.toShareText()) },
                    onSave = { onSave(record) },
                    onExportExcel = { onExportExcel(record) },
                )

                val bars = buildList {
                    out.coulombicPct?.let { add(Triple("Coulombic Efficiency (CE)", it, ext.chartTeal)) }
                    out.voltaicPct?.let { add(Triple("Voltaic Efficiency (VE)", it, ext.chartIndigo)) }
                    out.storageOnlyPct?.let { add(Triple("Storage Stage η", it, ext.chartTeal)) }
                    out.pcsEffPct?.let { add(Triple("PCS / Inverter η", it, ext.chartIndigo)) }
                    add(Triple("Overall Energy Efficiency", out.energyEffPct, ext.statusGood))
                    add(Triple("System Losses", out.totalLossPct, ext.statusAlert))
                }
                EfficiencyBreakdownBars(items = bars)
            }
        }

        ExpandableFormulaCard(equation = type.formulaEquation, notes = type.formulaNotes)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CapacitiveRetentionPanel(
    input: RetentionInput,
    result: CalcResult<RetentionOutput>,
    onUpdate: ((RetentionInput) -> RetentionInput) -> Unit,
    onLoadExample: () -> Unit,
    onClear: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onSave: (CalculationRecord) -> Unit,
    onExportExcel: (CalculationRecord) -> Unit,
) {
    val type = CalculatorType.CAPACITIVE_RETENTION
    val units = listOf("F/g", "mAh/g", "Ah", "mF/cm²")

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        QuickActionBar(onLoadExample = onLoadExample, onClear = onClear)

        SectionCard(title = "Cycle Stability Inputs") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Metric Unit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    units.forEach { u ->
                        FilterChip(
                            selected = input.unitLabel == u,
                            onClick = { onUpdate { it.copy(unitLabel = u) } },
                            label = { Text(u) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        )
                    }
                }
                NumericInputField(
                    label = "Initial Value (C₀)",
                    value = input.initialCap,
                    onValueChange = { v -> onUpdate { it.copy(initialCap = v) } },
                    placeholder = "e.g., 310",
                    unitLabel = input.unitLabel,
                    testTag = "ret_c0_input",
                )
                NumericInputField(
                    label = "Value After Cycling (Cₙ)",
                    value = input.finalCap,
                    onValueChange = { v -> onUpdate { it.copy(finalCap = v) } },
                    placeholder = "e.g., 276",
                    unitLabel = input.unitLabel,
                    testTag = "ret_cn_input",
                )
                NumericInputField(
                    label = "Cycle Count (N, Optional)",
                    value = input.cycleCount,
                    onValueChange = { v -> onUpdate { it.copy(cycleCount = v) } },
                    placeholder = "e.g., 5000",
                    unitLabel = "cycles",
                    helperText = "Enables fade rate & End-of-Life projection.",
                    testTag = "ret_cycles_input",
                )
                NumericInputField(
                    label = "End-of-Life Threshold",
                    value = input.eolTargetPct,
                    onValueChange = { v -> onUpdate { it.copy(eolTargetPct = v) } },
                    placeholder = "80",
                    unitLabel = "%",
                    testTag = "ret_eol_input",
                    imeAction = ImeAction.Done,
                )
            }
        }

        when (result) {
            is CalcResult.Empty -> ResultPlaceholderCard()
            is CalcResult.Error -> ResultPlaceholderCard(errorMessage = result.message)
            is CalcResult.Success -> {
                val out = result.data
                val valStr = EnergyStorageEngine.formatValue(out.retentionPct, 2)
                val badge = when {
                    out.isActivationGain -> "Activation Gain"
                    out.retentionPct >= out.eolTargetPct -> "Above EoL"
                    else -> "Below EoL"
                }
                val metrics = buildList {
                    add(
                        SecondaryMetric(
                            if (out.isActivationGain) "Gain" else "Total Fade",
                            EnergyStorageEngine.formatValue(kotlin.math.abs(out.fadePct), 2),
                            "%",
                        )
                    )
                    out.fadePer1000Pct?.let {
                        add(SecondaryMetric("Fade / 1k Cycles", EnergyStorageEngine.formatValue(it, 2), "%"))
                    }
                    out.estimatedEolCycle?.let {
                        add(SecondaryMetric("Est. EoL Life", EnergyStorageEngine.formatValue(it, 0), "cyc"))
                    }
                    out.remainingCyclesToEol?.let {
                        add(SecondaryMetric("Remaining Cycles", EnergyStorageEngine.formatValue(it, 0), "cyc"))
                    }
                }
                val record = CalculationRecord(
                    type = type,
                    modeLabel = if (input.cycleCount.isNotBlank()) "${input.cycleCount} cyc" else "Direct",
                    primaryValue = valStr,
                    primaryUnit = "%",
                    inputsSummary = "C₀=${input.initialCap}, Cₙ=${input.finalCap} ${input.unitLabel}",
                    detailsSummary = out.estimatedEolCycle?.let { "Est. EoL (${out.eolTargetPct.toInt()}%): ${EnergyStorageEngine.formatValue(it, 0)} cycles" } ?: "",
                )

                ResultHeroCard(
                    label = "Capacitive Retention",
                    primaryValue = valStr,
                    primaryUnit = "%",
                    badgeText = badge,
                    secondaryMetrics = metrics,
                    onCopy = { onCopy("$valStr%") },
                    onShare = { onShare(record.toShareText()) },
                    onSave = { onSave(record) },
                    onExportExcel = { onExportExcel(record) },
                )

                RetentionCurveChart(
                    retentionPct = out.retentionPct,
                    cycleCount = out.cycleCount,
                    eolTargetPct = out.eolTargetPct,
                    estimatedEolCycle = out.estimatedEolCycle,
                )
            }
        }

        ExpandableFormulaCard(equation = type.formulaEquation, notes = type.formulaNotes)
    }
}

@Composable
fun DodPanel(
    input: DodInput,
    result: CalcResult<DodOutput>,
    onUpdate: ((DodInput) -> DodInput) -> Unit,
    onLoadExample: () -> Unit,
    onClear: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onSave: (CalculationRecord) -> Unit,
    onExportExcel: (CalculationRecord) -> Unit,
) {
    val type = CalculatorType.DEPTH_OF_DISCHARGE

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SegmentedModeSelector(
            options = DodMode.entries,
            selected = input.mode,
            labelProvider = { it.label },
            onSelect = { m -> onUpdate { it.copy(mode = m) } },
        )

        QuickActionBar(onLoadExample = onLoadExample, onClear = onClear)

        SectionCard(title = "Battery Pack & Discharge Inputs") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NumericInputWithUnit(
                    label = "Nominal Capacity (C_nom)",
                    value = input.nominalCap,
                    onValueChange = { v -> onUpdate { it.copy(nominalCap = v) } },
                    placeholder = "e.g., 100",
                    selectedUnit = input.capUnit,
                    units = CapacityUnit.entries,
                    onUnitSelected = { u -> onUpdate { it.copy(capUnit = u) } },
                    testTag = "dod_nom_input",
                )
                when (input.mode) {
                    DodMode.BY_CAPACITY -> {
                        NumericInputWithUnit(
                            label = "Discharged Capacity (C_dis)",
                            value = input.dischargedCap,
                            onValueChange = { v -> onUpdate { it.copy(dischargedCap = v) } },
                            placeholder = "e.g., 65",
                            selectedUnit = input.capUnit,
                            units = CapacityUnit.entries,
                            onUnitSelected = { u -> onUpdate { it.copy(capUnit = u) } },
                            testTag = "dod_dis_input",
                        )
                    }

                    DodMode.BY_SOC_WINDOW -> {
                        NumericInputField(
                            label = "Upper SoC Limit (SoC_max)",
                            value = input.socMaxPct,
                            onValueChange = { v -> onUpdate { it.copy(socMaxPct = v) } },
                            placeholder = "90",
                            unitLabel = "%",
                            testTag = "dod_soc_max_input",
                        )
                        NumericInputField(
                            label = "Lower SoC Limit (SoC_min)",
                            value = input.socMinPct,
                            onValueChange = { v -> onUpdate { it.copy(socMinPct = v) } },
                            placeholder = "20",
                            unitLabel = "%",
                            testTag = "dod_soc_min_input",
                        )
                    }
                }
                NumericInputField(
                    label = "Nominal Voltage (Optional)",
                    value = input.nominalVoltage,
                    onValueChange = { v -> onUpdate { it.copy(nominalVoltage = v) } },
                    placeholder = "e.g., 48",
                    unitLabel = "V",
                    helperText = "Needed for usable energy (Wh / kWh) & runtime.",
                    testTag = "dod_voltage_input",
                )
                NumericInputWithUnit(
                    label = "Load Power (Optional)",
                    value = input.loadPower,
                    onValueChange = { v -> onUpdate { it.copy(loadPower = v) } },
                    placeholder = "e.g., 1.2",
                    selectedUnit = input.powerUnit,
                    units = PowerUnit.entries,
                    onUnitSelected = { u -> onUpdate { it.copy(powerUnit = u) } },
                    testTag = "dod_power_input",
                    imeAction = ImeAction.Done,
                )
            }
        }

        when (result) {
            is CalcResult.Empty -> ResultPlaceholderCard()
            is CalcResult.Error -> ResultPlaceholderCard(errorMessage = result.message)
            is CalcResult.Success -> {
                val out = result.data
                val valStr = EnergyStorageEngine.formatValue(out.dodPct, 1)
                val badge = when {
                    out.dodPct <= 50 -> "Long-Life Window"
                    out.dodPct <= 80 -> "Balanced"
                    else -> "Deep Cycle"
                }
                val metrics = buildList {
                    add(SecondaryMetric("Remaining SoC", EnergyStorageEngine.formatValue(out.remainingSocPct, 1), "%"))
                    add(
                        SecondaryMetric(
                            if (input.mode == DodMode.BY_CAPACITY) "Remaining Cap." else "Usable Cap.",
                            EnergyStorageEngine.formatValue(
                                if (input.mode == DodMode.BY_CAPACITY) out.remainingCapAh else out.usableOrDischargedCapAh,
                                2,
                            ),
                            "Ah",
                        )
                    )
                    out.usableEnergyWh?.let {
                        val inKwh = it >= 1000.0
                        add(
                            SecondaryMetric(
                                if (input.mode == DodMode.BY_CAPACITY) "Discharged Energy" else "Usable Energy",
                                EnergyStorageEngine.formatValue(if (inKwh) it / 1000.0 else it, 2),
                                if (inKwh) "kWh" else "Wh",
                            )
                        )
                    }
                    out.runtimeHours?.let {
                        add(SecondaryMetric("Est. Runtime", EnergyStorageEngine.formatRuntime(it), ""))
                    }
                }
                val record = CalculationRecord(
                    type = type,
                    modeLabel = input.mode.label,
                    primaryValue = valStr,
                    primaryUnit = "% DoD",
                    inputsSummary = "Nom=${input.nominalCap} ${input.capUnit.label} · ${EnergyStorageEngine.formatValue(out.socMinPct, 0)}%–${EnergyStorageEngine.formatValue(out.socMaxPct, 0)}% SoC",
                    detailsSummary = out.usableEnergyWh?.let { "Usable: ${EnergyStorageEngine.formatValue(it / 1000.0, 2)} kWh" } ?: "",
                )

                ResultHeroCard(
                    label = "Depth of Discharge (DoD)",
                    primaryValue = valStr,
                    primaryUnit = "%",
                    badgeText = badge,
                    secondaryMetrics = metrics,
                    onCopy = { onCopy("$valStr% DoD (${EnergyStorageEngine.formatValue(out.remainingSocPct, 1)}% SoC remaining)") },
                    onShare = { onShare(record.toShareText()) },
                    onSave = { onSave(record) },
                    onExportExcel = { onExportExcel(record) },
                )

                DodBatteryBarChart(socMinPct = out.socMinPct, socMaxPct = out.socMaxPct)
            }
        }

        ExpandableFormulaCard(equation = type.formulaEquation, notes = type.formulaNotes)
    }
}
