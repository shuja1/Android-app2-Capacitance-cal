package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.model.CellSystem
import com.example.ui.model.ElectrodeConfig
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVoltLabColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CellSystemSelectorCard(
    selectedConfig: ElectrodeConfig,
    onSelectConfig: (ElectrodeConfig) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
) {
    val swagelokConfigs = listOf(
        ElectrodeConfig.SWAGELOK_2E_CELL,
        ElectrodeConfig.SWAGELOK_2E_ONE_MASS,
        ElectrodeConfig.SWAGELOK_2E_TOTAL_MASS,
    )

    SectionCard(title = "Cell System Architecture", modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SegmentedModeSelector(
                options = CellSystem.entries,
                selected = selectedConfig.system,
                labelProvider = { it.label },
                onSelect = { system ->
                    when (system) {
                        CellSystem.THREE_ELECTRODE -> onSelectConfig(ElectrodeConfig.THREE_ELECTRODE)
                        CellSystem.SWAGELOK_2E -> {
                            if (!selectedConfig.isSwagelok2E) {
                                onSelectConfig(ElectrodeConfig.SWAGELOK_2E_TOTAL_MASS)
                            }
                        }
                    }
                },
            )

            CellArchitectureDiagram(system = selectedConfig.system)

            AnimatedVisibility(
                visible = selectedConfig.isSwagelok2E,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Swagelok Type 2 — Mass & Capacitance Basis",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        swagelokConfigs.forEach { cfg ->
                            FilterChip(
                                selected = selectedConfig == cfg,
                                onClick = { onSelectConfig(cfg) },
                                label = { Text(cfg.chipLabel) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("${testTagPrefix}_${cfg.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = selectedConfig.massHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
            }
        }
    }
}

@Composable
fun CellArchitectureDiagram(
    system: CellSystem,
    modifier: Modifier = Modifier,
) {
    val ext = LocalVoltLabColors.current
    val outline = MaterialTheme.colorScheme.outline
    val containerBg = MaterialTheme.colorScheme.surfaceContainerLow
    val electrolyteColor = ext.chartTeal.copy(alpha = 0.14f)
    val weColor = ext.chartTeal
    val ceColor = ext.chartIndigo
    val reColor = ext.chartAmber
    val plungerColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
    val bodyColor = MaterialTheme.colorScheme.surfaceContainerHighest

    val cd = if (system == CellSystem.THREE_ELECTRODE) {
        "Three-electrode electrochemical cell schematic with working, reference, and counter electrodes"
    } else {
        "Two-electrode Swagelok Type 2 cell cross-section with plungers, working electrode, separator, and counter electrode"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(containerBg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .semantics { contentDescription = cd },
            ) {
                val w = size.width
                val h = size.height
                val cx = w / 2f

                if (system == CellSystem.THREE_ELECTRODE) {
                    // Beaker glass outline
                    val bW = (w * 0.50f).coerceIn(130.dp.toPx(), 230.dp.toPx())
                    val bLeft = cx - bW / 2f
                    val bRight = cx + bW / 2f
                    val bTop = h * 0.22f
                    val bBot = h * 0.90f
                    val liqTop = h * 0.44f

                    // Electrolyte fill
                    drawRoundRect(
                        color = electrolyteColor,
                        topLeft = Offset(bLeft + 2f, liqTop),
                        size = Size(bW - 4f, bBot - liqTop - 2f),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    )

                    // Electrolyte meniscus line
                    drawLine(
                        color = weColor.copy(alpha = 0.55f),
                        start = Offset(bLeft + 3f, liqTop),
                        end = Offset(bRight - 3f, liqTop),
                        strokeWidth = 2f,
                    )

                    // Beaker U-path
                    val beaker = Path().apply {
                        moveTo(bLeft, bTop)
                        lineTo(bLeft, bBot - 10.dp.toPx())
                        quadraticTo(bLeft, bBot, bLeft + 10.dp.toPx(), bBot)
                        lineTo(bRight - 10.dp.toPx(), bBot)
                        quadraticTo(bRight, bBot, bRight, bBot - 10.dp.toPx())
                        lineTo(bRight, bTop)
                    }
                    drawPath(beaker, outline, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))

                    // WE (Working Electrode - left)
                    val weX = cx - bW * 0.28f
                    drawLine(weColor, Offset(weX, h * 0.04f), Offset(weX, h * 0.40f), strokeWidth = 2.5.dp.toPx())
                    drawRoundRect(
                        color = weColor,
                        topLeft = Offset(weX - 7.dp.toPx(), h * 0.40f),
                        size = Size(14.dp.toPx(), h * 0.38f),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )

                    // RE (Reference Electrode - center, slightly higher)
                    drawLine(reColor, Offset(cx, h * 0.04f), Offset(cx, h * 0.62f), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(reColor, radius = 4.dp.toPx(), center = Offset(cx, h * 0.66f))

                    // CE (Counter Electrode - right)
                    val ceX = cx + bW * 0.28f
                    drawLine(ceColor, Offset(ceX, h * 0.04f), Offset(ceX, h * 0.40f), strokeWidth = 2.5.dp.toPx())
                    drawRoundRect(
                        color = ceColor,
                        topLeft = Offset(ceX - 6.dp.toPx(), h * 0.40f),
                        size = Size(12.dp.toPx(), h * 0.38f),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )
                } else {
                    // 2-Electrode Swagelok Cell (Type 2) horizontal cross-section
                    val bodyW = (w * 0.46f).coerceIn(120.dp.toPx(), 210.dp.toPx())
                    val bodyH = h * 0.56f
                    val bodyTop = (h - bodyH) / 2f
                    val bodyLeft = cx - bodyW / 2f
                    val bodyRight = cx + bodyW / 2f

                    // PTFE Outer Swagelok Union Body
                    drawRoundRect(
                        color = bodyColor,
                        topLeft = Offset(bodyLeft, bodyTop),
                        size = Size(bodyW, bodyH),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    )
                    drawRoundRect(
                        color = outline.copy(alpha = 0.7f),
                        topLeft = Offset(bodyLeft, bodyTop),
                        size = Size(bodyW, bodyH),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                        style = Stroke(width = 1.8.dp.toPx()),
                    )

                    // Stainless Steel Compression Ferrules / Hex Flanges
                    val ferruleW = 10.dp.toPx()
                    drawRoundRect(
                        color = plungerColor.copy(alpha = 0.5f),
                        topLeft = Offset(bodyLeft - ferruleW, bodyTop - 6.dp.toPx()),
                        size = Size(ferruleW, bodyH + 12.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )
                    drawRoundRect(
                        color = plungerColor.copy(alpha = 0.5f),
                        topLeft = Offset(bodyRight, bodyTop - 6.dp.toPx()),
                        size = Size(ferruleW, bodyH + 12.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )

                    // Inner cavity
                    val cavTop = bodyTop + 9.dp.toPx()
                    val cavH = bodyH - 18.dp.toPx()

                    // Left stainless-steel plunger rod (WE terminal)
                    drawRect(
                        color = plungerColor,
                        topLeft = Offset(bodyLeft - 38.dp.toPx(), h * 0.40f),
                        size = Size(38.dp.toPx() + bodyW * 0.34f, h * 0.20f),
                    )
                    // Right stainless-steel plunger rod (CE terminal)
                    drawRect(
                        color = plungerColor,
                        topLeft = Offset(bodyRight - bodyW * 0.34f, h * 0.40f),
                        size = Size(38.dp.toPx() + bodyW * 0.34f, h * 0.20f),
                    )

                    // Electrode stack centered inside Swagelok body
                    val elecW = 11.dp.toPx()
                    val sepW = 5.dp.toPx()

                    // WE disk
                    drawRoundRect(
                        color = weColor,
                        topLeft = Offset(cx - sepW / 2f - elecW - 2.dp.toPx(), cavTop),
                        size = Size(elecW, cavH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                    // Electrolyte-soaked porous separator
                    drawLine(
                        color = reColor,
                        start = Offset(cx, cavTop - 1.dp.toPx()),
                        end = Offset(cx, cavTop + cavH + 1.dp.toPx()),
                        strokeWidth = sepW,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)),
                    )
                    // CE disk
                    drawRoundRect(
                        color = ceColor,
                        topLeft = Offset(cx + sepW / 2f + 2.dp.toPx(), cavTop),
                        size = Size(elecW, cavH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (system == CellSystem.THREE_ELECTRODE) {
                    DiagramTag(color = weColor, text = "WE")
                    DiagramTag(color = reColor, text = "RE")
                    DiagramTag(color = ceColor, text = "CE")
                } else {
                    DiagramTag(color = weColor, text = "WE (+)")
                    DiagramTag(color = reColor, text = "Separator")
                    DiagramTag(color = ceColor, text = "CE (−)")
                }
            }
        }
    }
}

@Composable
private fun DiagramTag(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .sizeBox()
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun Modifier.sizeBox() = this
    .height(8.dp)
    .defaultMinSize(minWidth = 8.dp)
