package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.model.CalculationRecord
import com.example.ui.model.CalculatorType
import com.example.ui.viewmodel.VoltLabUiState
import com.example.ui.viewmodel.VoltLabViewModel

@Composable
fun CalculatorScreen(
    state: VoltLabUiState,
    viewModel: VoltLabViewModel,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onSave: (CalculationRecord) -> Unit,
    onExportRecordExcel: (CalculationRecord) -> Unit,
    onImportCvExcel: () -> Unit,
    onImportGcdExcel: () -> Unit,
    onLoadExampleFeedback: () -> Unit,
    onSentEnergyFeedback: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = state.activeCalculator
    val scrollState = rememberScrollState()
    val chipRowState = rememberLazyListState()

    // Scroll calculator content to top & center active chip on calculator switch
    LaunchedEffect(active) {
        scrollState.animateScrollTo(0)
        val idx = CalculatorType.entries.indexOf(active)
        if (idx >= 0) chipRowState.animateScrollToItem(idx)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = active.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = active.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("calc_theme_toggle"),
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = stringResource(R.string.action_toggle_theme),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            // Horizontal Calculator Switcher Chips
            LazyRow(
                state = chipRowState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(CalculatorType.entries, key = { it.name }) { tool ->
                    val selected = tool == active
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectCalculator(tool) },
                        label = { Text(tool.shortTitle) },
                        leadingIcon = {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("chip_${tool.name.lowercase()}"),
                    )
                }
            }

            // Active Calculator Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                when (active) {
                    CalculatorType.BATTERY_CAPACITY -> BatteryCapacityPanel(
                        input = state.batteryInput,
                        result = state.batteryResult,
                        onUpdate = viewModel::updateBattery,
                        onLoadExample = {
                            viewModel.loadBatteryExample()
                            onLoadExampleFeedback()
                        },
                        onClear = viewModel::clearBattery,
                        onCopy = onCopy,
                        onShare = onShare,
                        onSave = onSave,
                        onExportExcel = onExportRecordExcel,
                    )

                    CalculatorType.CV_CAPACITANCE -> CvCapacitancePanel(
                        input = state.cvInput,
                        result = state.cvResult,
                        onUpdate = viewModel::updateCv,
                        onLoadExample = {
                            viewModel.loadCvExample()
                            onLoadExampleFeedback()
                        },
                        onClear = viewModel::clearCv,
                        onCopy = onCopy,
                        onShare = onShare,
                        onSave = onSave,
                        onExportExcel = onExportRecordExcel,
                        onImportCvExcel = onImportCvExcel,
                        importedCvNote = state.lastCvImportNote,
                        onSendToEnergy = { cs, dv, system ->
                            viewModel.sendCapacitanceToEnergyPower(cs, dv, null, system)
                            onSentEnergyFeedback()
                        },
                    )

                    CalculatorType.GCD_CAPACITANCE -> GcdCapacitancePanel(
                        input = state.gcdInput,
                        result = state.gcdResult,
                        onUpdate = viewModel::updateGcd,
                        onLoadExample = {
                            viewModel.loadGcdExample()
                            onLoadExampleFeedback()
                        },
                        onClear = viewModel::clearGcd,
                        onCopy = onCopy,
                        onShare = onShare,
                        onSave = onSave,
                        onExportExcel = onExportRecordExcel,
                        onImportGcdExcel = onImportGcdExcel,
                        importedGcdNote = state.lastGcdImportNote,
                        onSendToEnergy = { cs, dv, t, system ->
                            viewModel.sendCapacitanceToEnergyPower(cs, dv, t, system)
                            onSentEnergyFeedback()
                        },
                    )

                    CalculatorType.ENERGY_POWER_DENSITY -> EnergyPowerPanel(
                        input = state.energyPowerInput,
                        result = state.energyPowerResult,
                        onUpdate = viewModel::updateEnergyPower,
                        onLoadExample = {
                            viewModel.loadEnergyPowerExample()
                            onLoadExampleFeedback()
                        },
                        onClear = viewModel::clearEnergyPower,
                        onCopy = onCopy,
                        onShare = onShare,
                        onSave = onSave,
                        onExportExcel = onExportRecordExcel,
                    )

                    CalculatorType.SYSTEM_EFFICIENCY -> SystemEfficiencyPanel(
                        input = state.efficiencyInput,
                        result = state.efficiencyResult,
                        onUpdate = viewModel::updateEfficiency,
                        onLoadExample = {
                            viewModel.loadEfficiencyExample()
                            onLoadExampleFeedback()
                        },
                        onClear = viewModel::clearEfficiency,
                        onCopy = onCopy,
                        onShare = onShare,
                        onSave = onSave,
                        onExportExcel = onExportRecordExcel,
                    )

                    CalculatorType.CAPACITIVE_RETENTION -> CapacitiveRetentionPanel(
                        input = state.retentionInput,
                        result = state.retentionResult,
                        onUpdate = viewModel::updateRetention,
                        onLoadExample = {
                            viewModel.loadRetentionExample()
                            onLoadExampleFeedback()
                        },
                        onClear = viewModel::clearRetention,
                        onCopy = onCopy,
                        onShare = onShare,
                        onSave = onSave,
                        onExportExcel = onExportRecordExcel,
                    )

                    CalculatorType.DEPTH_OF_DISCHARGE -> DodPanel(
                        input = state.dodInput,
                        result = state.dodResult,
                        onUpdate = viewModel::updateDod,
                        onLoadExample = {
                            viewModel.loadDodExample()
                            onLoadExampleFeedback()
                        },
                        onClear = viewModel::clearDod,
                        onCopy = onCopy,
                        onShare = onShare,
                        onSave = onSave,
                        onExportExcel = onExportRecordExcel,
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
