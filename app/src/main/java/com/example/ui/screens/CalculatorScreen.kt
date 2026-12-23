package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.model.CalculationRecord
import com.example.ui.model.CalculatorCategory
import com.example.ui.model.CalculatorType
import com.example.ui.model.DunnOutput
import com.example.ui.model.EisOutput
import com.example.ui.theme.JetBrainsMonoFontFamily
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
    onExportDunnExcel: (DunnOutput) -> Unit,
    onExportEisExcel: (EisOutput) -> Unit,
    onImportCvExcel: () -> Unit,
    onImportGcdExcel: () -> Unit,
    onImportDunnExcel: () -> Unit,
    onImportEisExcel: () -> Unit,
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

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useTwoPane = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Canonical Tablet Sidebar Instrument Switcher
            if (useTwoPane) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .width(264.dp)
                        .fillMaxHeight(),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "LAB INSTRUMENTS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 0.9.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            CalculatorCategory.entries.forEach { cat ->
                                item(key = "header_${cat.name}") {
                                    Text(
                                        text = cat.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                        letterSpacing = 0.7.sp,
                                        modifier = Modifier.padding(start = 10.dp, top = 10.dp, bottom = 4.dp),
                                    )
                                }
                                items(
                                    items = CalculatorType.entries.filter { it.category == cat },
                                    key = { "side_${it.name}" },
                                ) { tool ->
                                    val selected = tool == active
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                                else Color.Transparent
                                            )
                                            .clickable { viewModel.selectCalculator(tool) }
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                            .testTag("sidebar_${tool.name.lowercase()}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = tool.icon,
                                            contentDescription = null,
                                            tint = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = tool.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = tool.primaryUnit,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                color = if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            // Main Calculator Detail Workspace
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = if (useTwoPane) 860.dp else 760.dp),
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (useTwoPane) 24.dp else 16.dp,
                                end = 8.dp,
                                top = 12.dp,
                                bottom = 4.dp,
                            ),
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
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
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

                    // Horizontal Calculator Switcher Chips (Phones & Compact Tablets)
                    if (!useTwoPane) {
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
                                    label = { Text(tool.shortTitle, maxLines = 1) },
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
                    }

                    // Active Calculator Body
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .imePadding()
                            .verticalScroll(scrollState)
                            .padding(
                                horizontal = if (useTwoPane) 24.dp else 16.dp,
                                vertical = 10.dp,
                            ),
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

                            CalculatorType.DUNN_METHOD -> DunnMethodPanel(
                                input = state.dunnInput,
                                result = state.dunnResult,
                                onUpdate = viewModel::updateDunn,
                                onLoadExample = {
                                    viewModel.loadDunnExample()
                                    onLoadExampleFeedback()
                                },
                                onClear = viewModel::clearDunn,
                                onCopy = onCopy,
                                onShare = onShare,
                                onSave = onSave,
                                onExportExcel = onExportDunnExcel,
                                onImportDunnExcel = onImportDunnExcel,
                                importedDunnNote = state.lastDunnImportNote,
                            )

                            CalculatorType.EIS_SPECTROSCOPY -> EisSpectroscopyPanel(
                                input = state.eisInput,
                                result = state.eisResult,
                                onUpdate = viewModel::updateEis,
                                onLoadExample = {
                                    viewModel.loadEisExample()
                                    onLoadExampleFeedback()
                                },
                                onClear = viewModel::clearEis,
                                onCopy = onCopy,
                                onShare = onShare,
                                onSave = onSave,
                                onExportExcel = onExportEisExcel,
                                onImportEisExcel = onImportEisExcel,
                                importedEisNote = state.lastEisImportNote,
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
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}
