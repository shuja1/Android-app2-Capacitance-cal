package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.BodePlotChart
import com.example.ui.components.DunnContributionChart
import com.example.ui.components.DunnLinearFitChart
import com.example.ui.components.DunnPowerLawChart
import com.example.ui.components.EisEquivalentCircuitDiagram
import com.example.ui.components.ExcelImportBannerCard
import com.example.ui.components.ExpandableFormulaCard
import com.example.ui.components.NumericInputField
import com.example.ui.components.NyquistPlotChart
import com.example.ui.components.QuickActionBar
import com.example.ui.components.ResultHeroCard
import com.example.ui.components.ResultPlaceholderCard
import com.example.ui.components.SecondaryMetric
import com.example.ui.components.SectionCard
import com.example.ui.components.SegmentedModeSelector
import com.example.ui.domain.ElectrochemAdvancedEngine
import com.example.ui.domain.EnergyStorageEngine
import com.example.ui.model.CalcResult
import com.example.ui.model.CalculationRecord
import com.example.ui.model.CalculatorType
import com.example.ui.model.CurrentUnit
import com.example.ui.model.DunnDataPoint
import com.example.ui.model.DunnInput
import com.example.ui.model.DunnOutput
import com.example.ui.model.EisCircuitType
import com.example.ui.model.EisInput
import com.example.ui.model.EisOutput
import com.example.ui.model.ScanRateUnit
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun DunnMethodPanel(
    input: DunnInput,
    result: CalcResult<DunnOutput>,
    onUpdate: ((DunnInput) -> DunnInput) -> Unit,
    onLoadExample: () -> Unit,
    onClear: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onSave: (CalculationRecord) -> Unit,
    onExportExcel: (DunnOutput) -> Unit,
    onImportDunnExcel: () -> Unit,
    importedDunnNote: String?,
) {
    val type = CalculatorType.DUNN_METHOD
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        QuickActionBar(onLoadExample = onLoadExample, onClear = onClear)

        ExcelImportBannerCard(
            title = "Import Scan Rate / Current Data",
            subtitle = "Load .xlsx/.csv columns (Scan Rate, Current) at fixed potential",
            importedNote = importedDunnNote,
            onImportClick = onImportDunnExcel,
            testTag = "import_dunn_excel_button",
        )

        SectionCard(title = "Units & Fixed Potential") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NumericInputField(
                    label = "Reference Potential V",
                    value = input.potentialLabel,
                    onValueChange = { v -> onUpdate { it.copy(potentialLabel = v) } },
                    placeholder = "0.20",
                    unitLabel = "V",
                    testTag = "dunn_potential_input",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Scan rate unit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        SegmentedModeSelector(
                            options = listOf(ScanRateUnit.MV_S, ScanRateUnit.V_S),
                            selected = input.scanRateUnit,
                            labelProvider = { it.label },
                            onSelect = { u -> onUpdate { it.copy(scanRateUnit = u) } },
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Current unit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        SegmentedModeSelector(
                            options = listOf(CurrentUnit.MA, CurrentUnit.A),
                            selected = input.currentUnit,
                            labelProvider = { it.label },
                            onSelect = { u -> onUpdate { it.copy(currentUnit = u) } },
                        )
                    }
                }
            }
        }

        SectionCard(
            title = "CV Points (min. 3 scan rates)",
            trailing = {
                Text(
                    text = "${input.points.size} pts",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.primary,
                )
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                input.points.forEachIndexed { idx, pt ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = pt.scanRate,
                            onValueChange = { next ->
                                if (next.isEmpty() || next.matches(Regex("^[0-9]*[.,]?[0-9]*$"))) {
                                    onUpdate { s ->
                                        s.copy(points = s.points.toMutableList().also { it[idx] = pt.copy(scanRate = next) })
                                    }
                                }
                            },
                            label = { Text("v (${input.scanRateUnit.label})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dunn_v_input_$idx"),
                        )
                        OutlinedTextField(
                            value = pt.current,
                            onValueChange = { next ->
                                if (next.isEmpty() || next.matches(Regex("^[0-9]*[.,]?[0-9]*$"))) {
                                    onUpdate { s ->
                                        s.copy(points = s.points.toMutableList().also { it[idx] = pt.copy(current = next) })
                                    }
                                }
                            },
                            label = { Text("I (${input.currentUnit.label})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dunn_i_input_$idx"),
                        )
                        IconButton(
                            onClick = {
                                if (input.points.size > 3) {
                                    onUpdate { s -> s.copy(points = s.points.filterIndexed { i, _ -> i != idx }) }
                                }
                            },
                            enabled = input.points.size > 3,
                            modifier = Modifier.testTag("dunn_delete_row_$idx"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove scan rate row ${idx + 1}",
                                tint = if (input.points.size > 3) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        onUpdate { s -> s.copy(points = s.points + DunnDataPoint()) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("dunn_add_row_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Scan Rate Point")
                }
            }
        }

        when (result) {
            is CalcResult.Empty -> ResultPlaceholderCard()
            is CalcResult.Error -> ResultPlaceholderCard(errorMessage = result.message)
            is CalcResult.Success -> {
                val out = result.data
                val record = CalculationRecord(
                    type = type,
                    modeLabel = "V=${out.potentialLabel}V (${out.breakdown.size} pts)",
                    primaryValue = EnergyStorageEngine.formatValue(out.avgCapacitivePct, 1),
                    primaryUnit = "% cap",
                    inputsSummary = "b=${String.format(java.util.Locale.US, "%.3f", out.bValue)}, k₁=${String.format(java.util.Locale.US, "%.2e", out.k1)}, k₂=${String.format(java.util.Locale.US, "%.2e", out.k2)}",
                    detailsSummary = "${out.dominantMechanism} | R²(Dunn)=${String.format(java.util.Locale.US, "%.4f", out.rSquaredDunn)}, R²(b)=${String.format(java.util.Locale.US, "%.4f", out.rSquaredB)}",
                )

                ResultHeroCard(
                    label = "Mean Capacitive Contribution",
                    primaryValue = EnergyStorageEngine.formatValue(out.avgCapacitivePct, 1),
                    primaryUnit = "% cap",
                    badgeText = out.dominantMechanism,
                    secondaryMetrics = listOf(
                        SecondaryMetric("Power-Law b", String.format(java.util.Locale.US, "%.3f", out.bValue)),
                        SecondaryMetric("Diffusion Avg", EnergyStorageEngine.formatValue(out.avgDiffusionPct, 1), "%"),
                        SecondaryMetric("Slope k₁", String.format(java.util.Locale.US, "%.2e", out.k1), "A·s/V"),
                        SecondaryMetric("Intercept k₂", String.format(java.util.Locale.US, "%.2e", out.k2), "A·s½/V½"),
                        SecondaryMetric("Dunn Fit R²", String.format(java.util.Locale.US, "%.4f", out.rSquaredDunn)),
                        SecondaryMetric("b-Fit R²", String.format(java.util.Locale.US, "%.4f", out.rSquaredB)),
                    ),
                    onCopy = { onCopy(record.toShareText()) },
                    onShare = { onShare(record.toShareText()) },
                    onSave = { onSave(record) },
                    onExportExcel = { onExportExcel(out) },
                )

                if (out.hasNegativeCoeffWarning) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Negative k₁ or k₂ detected (common with ohmic polarization or peak shift across scan rates). Inspect the Dunn plot before reporting.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }

                DunnContributionChart(output = out)
                DunnLinearFitChart(output = out)
                DunnPowerLawChart(output = out)
            }
        }

        ExpandableFormulaCard(equation = type.formulaEquation, notes = type.formulaNotes)
    }
}

@Composable
fun EisSpectroscopyPanel(
    input: EisInput,
    result: CalcResult<EisOutput>,
    onUpdate: ((EisInput) -> EisInput) -> Unit,
    onLoadExample: () -> Unit,
    onClear: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onSave: (CalculationRecord) -> Unit,
    onExportExcel: (EisOutput) -> Unit,
    onImportEisExcel: () -> Unit,
    importedEisNote: String?,
) {
    val type = CalculatorType.EIS_SPECTROSCOPY
    val usesCpe = input.circuit == EisCircuitType.RANDLES_CPE || input.circuit == EisCircuitType.TWO_TIME_CONSTANT
    val usesWarburg = input.circuit != EisCircuitType.SIMPLE_RC
    val usesSei = input.circuit == EisCircuitType.TWO_TIME_CONSTANT

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        QuickActionBar(onLoadExample = onLoadExample, onClear = onClear)

        ExcelImportBannerCard(
            title = "Import EIS Spectrum (Nyquist / Bode)",
            subtitle = "Load .xlsx/.csv (Freq, Z', −Z'' or Freq, |Z|, Phase°) to overlay & estimate Rₛ/R_ct",
            importedNote = importedEisNote,
            onImportClick = onImportEisExcel,
            testTag = "import_eis_excel_button",
        )

        SectionCard(title = "Equivalent Circuit Model") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SegmentedModeSelector(
                    options = EisCircuitType.entries,
                    selected = input.circuit,
                    labelProvider = { it.shortLabel },
                    onSelect = { c -> onUpdate { it.copy(circuit = c) } },
                )
                Text(
                    text = "${input.circuit.label}:  ${input.circuit.notation}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Live Circuit Schematic Preview (even before full result is valid)
        EisEquivalentCircuitDiagram(
            circuit = input.circuit,
            rsLabel = if (input.rsOhm.isNotBlank()) "${input.rsOhm} Ω" else "Rₛ",
            rctLabel = if (input.rctOhm.isNotBlank()) "${input.rctOhm} Ω" else "R_ct",
            capOrCpeLabel = if (usesCpe) {
                val nTxt = input.cpeN.ifBlank { "n" }
                if (input.cpeQ.isNotBlank()) "${input.cpeQ}µS·s^$nTxt" else "Q, n=$nTxt"
            } else {
                if (input.cdlUf.isNotBlank()) "${input.cdlUf} µF" else "C_dl"
            },
            warburgLabel = if (usesWarburg) {
                if (input.warburgSigma.isNotBlank()) "σ=${input.warburgSigma}" else "σ"
            } else null,
            seiRLabel = if (usesSei) {
                if (input.rSeiOhm.isNotBlank()) "${input.rSeiOhm} Ω" else "R_SEI"
            } else null,
            seiCLabel = if (usesSei) {
                if (input.cSeiUf.isNotBlank()) "${input.cSeiUf} µF" else "C_SEI"
            } else null,
        )

        SectionCard(title = "Circuit Parameters") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumericInputField(
                        label = "Solution Rₛ",
                        value = input.rsOhm,
                        onValueChange = { v -> onUpdate { it.copy(rsOhm = v) } },
                        placeholder = "2.5",
                        unitLabel = "Ω",
                        testTag = "eis_rs_input",
                        modifier = Modifier.weight(1f),
                    )
                    NumericInputField(
                        label = "Charge-Transfer R_ct",
                        value = input.rctOhm,
                        onValueChange = { v -> onUpdate { it.copy(rctOhm = v) } },
                        placeholder = "28",
                        unitLabel = "Ω",
                        testTag = "eis_rct_input",
                        modifier = Modifier.weight(1f),
                    )
                }

                if (usesCpe) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumericInputField(
                            label = "CPE Q",
                            value = input.cpeQ,
                            onValueChange = { v -> onUpdate { it.copy(cpeQ = v) } },
                            placeholder = "120",
                            unitLabel = "µS·sⁿ",
                            testTag = "eis_cpe_q_input",
                            modifier = Modifier.weight(1f),
                        )
                        NumericInputField(
                            label = "CPE n (0.1–1)",
                            value = input.cpeN,
                            onValueChange = { v -> onUpdate { it.copy(cpeN = v) } },
                            placeholder = "0.88",
                            unitLabel = "—",
                            testTag = "eis_cpe_n_input",
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    NumericInputField(
                        label = "Double-Layer C_dl",
                        value = input.cdlUf,
                        onValueChange = { v -> onUpdate { it.copy(cdlUf = v) } },
                        placeholder = "85",
                        unitLabel = "µF",
                        testTag = "eis_cdl_input",
                    )
                }

                if (usesWarburg) {
                    NumericInputField(
                        label = "Warburg Coefficient σ",
                        value = input.warburgSigma,
                        onValueChange = { v -> onUpdate { it.copy(warburgSigma = v) } },
                        placeholder = "12",
                        unitLabel = "Ω·s⁻½",
                        helperText = "Set 0 for pure charge-transfer semicircle",
                        testTag = "eis_warburg_input",
                    )
                }

                if (usesSei) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumericInputField(
                            label = "SEI R_SEI",
                            value = input.rSeiOhm,
                            onValueChange = { v -> onUpdate { it.copy(rSeiOhm = v) } },
                            placeholder = "10",
                            unitLabel = "Ω",
                            testTag = "eis_rsei_input",
                            modifier = Modifier.weight(1f),
                        )
                        NumericInputField(
                            label = "SEI C_SEI",
                            value = input.cSeiUf,
                            onValueChange = { v -> onUpdate { it.copy(cSeiUf = v) } },
                            placeholder = "4.5",
                            unitLabel = "µF",
                            testTag = "eis_csei_input",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        SectionCard(title = "Frequency Sweep & Optional Electrode Info") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumericInputField(
                        label = "f_min",
                        value = input.fMinHz,
                        onValueChange = { v -> onUpdate { it.copy(fMinHz = v) } },
                        placeholder = "0.01",
                        unitLabel = "Hz",
                        testTag = "eis_fmin_input",
                        modifier = Modifier.weight(1f),
                    )
                    NumericInputField(
                        label = "f_max",
                        value = input.fMaxHz,
                        onValueChange = { v -> onUpdate { it.copy(fMaxHz = v) } },
                        placeholder = "100000",
                        unitLabel = "Hz",
                        testTag = "eis_fmax_input",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumericInputField(
                        label = "Electrode Area (opt.)",
                        value = input.electrodeAreaCm2,
                        onValueChange = { v -> onUpdate { it.copy(electrodeAreaCm2 = v) } },
                        placeholder = "1.54",
                        unitLabel = "cm²",
                        testTag = "eis_area_input",
                        modifier = Modifier.weight(1f),
                    )
                    NumericInputField(
                        label = "Temp T (opt.)",
                        value = input.tempKelvin,
                        onValueChange = { v -> onUpdate { it.copy(tempKelvin = v) } },
                        placeholder = "298.15",
                        unitLabel = "K",
                        testTag = "eis_temp_input",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        when (result) {
            is CalcResult.Empty -> ResultPlaceholderCard()
            is CalcResult.Error -> ResultPlaceholderCard(errorMessage = result.message)
            is CalcResult.Success -> {
                val out = result.data
                val metrics = buildList {
                    add(SecondaryMetric("Rₛ (Ohmic)", EnergyStorageEngine.formatValue(out.rsOhm, 2), "Ω"))
                    add(SecondaryMetric("Max |Z|", EnergyStorageEngine.formatValue(out.maxZMagOhm, 2), "Ω"))
                    out.fCharHz?.let { add(SecondaryMetric("Char. Freq f_c", ElectrochemAdvancedEngine.formatFreq(it))) }
                    out.tauSec?.let { add(SecondaryMetric("Time Const τ", ElectrochemAdvancedEngine.formatTimeConst(it))) }
                    out.cEffBrugF?.let {
                        val lbl = if (usesCpe) "C_eff (Brug)" else "Double-Layer C_dl"
                        add(SecondaryMetric(lbl, ElectrochemAdvancedEngine.formatCap(it)))
                    }
                    add(SecondaryMetric("Peak −θ", EnergyStorageEngine.formatValue(-out.peakPhaseDeg, 1), "°"))
                    out.kneeFreqHz?.let { add(SecondaryMetric("Warburg Knee", ElectrochemAdvancedEngine.formatFreq(it))) }
                    out.lowFreqSeriesCapF?.let { add(SecondaryMetric("LF Series C", ElectrochemAdvancedEngine.formatCap(it))) }
                    out.exchangeCurrentA?.let { add(SecondaryMetric("Exchange I₀", String.format(java.util.Locale.US, "%.2e", it), "A")) }
                    out.exchangeCurrentDensityMaCm2?.let { add(SecondaryMetric("Exchange i₀", EnergyStorageEngine.formatValue(it, 3), "mA/cm²")) }
                    out.asrRsOhmCm2?.let { add(SecondaryMetric("ASR (Rₛ·A)", EnergyStorageEngine.formatValue(it, 2), "Ω·cm²")) }
                    out.asrRctOhmCm2?.let { add(SecondaryMetric("ASR (R_ct·A)", EnergyStorageEngine.formatValue(it, 2), "Ω·cm²")) }
                    out.arealCapUfCm2?.let { add(SecondaryMetric("Areal C_eff", EnergyStorageEngine.formatValue(it, 1), "µF/cm²")) }
                    out.warburgSlopeRatio?.let { add(SecondaryMetric("LF |ΔZ''/ΔZ'|", EnergyStorageEngine.formatValue(it, 2))) }
                    out.fitRmseOhm?.let { add(SecondaryMetric("Fit RMSE", EnergyStorageEngine.formatValue(it, 3), "Ω")) }
                }

                val record = CalculationRecord(
                    type = type,
                    modeLabel = out.circuit.shortLabel,
                    primaryValue = EnergyStorageEngine.formatValue(out.rctOhm, 2),
                    primaryUnit = "Ω R_ct",
                    inputsSummary = "Rₛ=${EnergyStorageEngine.formatValue(out.rsOhm, 2)}Ω, R_ct=${EnergyStorageEngine.formatValue(out.rctOhm, 2)}Ω" +
                        (out.warburgSigma?.let { ", σ=${EnergyStorageEngine.formatValue(it, 1)}" }.orEmpty()),
                    detailsSummary = "f_c=${out.fCharHz?.let(ElectrochemAdvancedEngine::formatFreq) ?: "—"} | τ=${out.tauSec?.let(ElectrochemAdvancedEngine::formatTimeConst) ?: "—"} | Peak=${EnergyStorageEngine.formatValue(-out.peakPhaseDeg, 1)}°",
                )

                ResultHeroCard(
                    label = "Charge-Transfer Resistance (R_ct)",
                    primaryValue = EnergyStorageEngine.formatValue(out.rctOhm, 2),
                    primaryUnit = "Ω",
                    badgeText = out.circuit.shortLabel,
                    secondaryMetrics = metrics,
                    onCopy = { onCopy(record.toShareText()) },
                    onShare = { onShare(record.toShareText()) },
                    onSave = { onSave(record) },
                    onExportExcel = { onExportExcel(out) },
                )

                NyquistPlotChart(output = out)
                BodePlotChart(output = out)
            }
        }

        ExpandableFormulaCard(equation = type.formulaEquation, notes = type.formulaNotes)
    }
}
