package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.domain.EnergyStorageEngine
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVoltLabColors

@Composable
fun CvLoopChart(
    voltageWindowV: Double,
    scanRateVs: Double,
    isFullLoop: Boolean,
    modifier: Modifier = Modifier,
) {
    val ext = LocalVoltLabColors.current
    val gridColor = ext.chartGrid
    val curveColor = ext.chartIndigo
    val fillColor = ext.chartTeal.copy(alpha = 0.22f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val cd = stringResource(R.string.cd_cv_chart)

    SectionCard(title = "Cyclic Voltammetry Profile (Schematic)", modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .semantics { contentDescription = cd },
        ) {
            val w = size.width
            val h = size.height
            val padX = 20.dp.toPx()
            val padY = 14.dp.toPx()
            val plotW = w - padX * 2
            val plotH = h - padY * 2

            // Grid lines
            for (i in 0..4) {
                val gx = padX + plotW * i / 4f
                val gy = padY + plotH * i / 4f
                drawLine(gridColor, Offset(gx, padY), Offset(gx, h - padY), strokeWidth = 1f)
                drawLine(gridColor, Offset(padX, gy), Offset(w - padX, gy), strokeWidth = 1f)
            }
            // Zero current axis
            drawLine(
                color = labelColor.copy(alpha = 0.45f),
                start = Offset(padX, padY + plotH / 2f),
                end = Offset(w - padX, padY + plotH / 2f),
                strokeWidth = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
            )

            // Stylized quasi-rectangular pseudocapacitive CV loop
            val path = Path().apply {
                val left = padX + plotW * 0.08f
                val right = padX + plotW * 0.92f
                val top = padY + plotH * 0.14f
                val mid = padY + plotH * 0.50f
                val bot = padY + plotH * 0.86f
                moveTo(left, mid)
                cubicTo(left + plotW * 0.03f, top, padX + plotW * 0.25f, top + 6f, padX + plotW * 0.48f, top - 6f)
                cubicTo(padX + plotW * 0.68f, top - 14f, right - plotW * 0.10f, top + 10f, right, top + plotH * 0.12f)
                lineTo(right, mid + 2f)
                cubicTo(right - plotW * 0.04f, bot, padX + plotW * 0.72f, bot - 8f, padX + plotW * 0.50f, bot + 6f)
                cubicTo(padX + plotW * 0.30f, bot + 14f, left + plotW * 0.08f, bot - 12f, left, mid)
                close()
            }

            if (isFullLoop) {
                drawPath(path, color = fillColor)
            } else {
                // Highlight upper anodic half-sweep
                val halfPath = Path().apply {
                    val left = padX + plotW * 0.08f
                    val right = padX + plotW * 0.92f
                    val top = padY + plotH * 0.14f
                    val mid = padY + plotH * 0.50f
                    moveTo(left, mid)
                    cubicTo(left + plotW * 0.03f, top, padX + plotW * 0.25f, top + 6f, padX + plotW * 0.48f, top - 6f)
                    cubicTo(padX + plotW * 0.68f, top - 14f, right - plotW * 0.10f, top + 10f, right, top + plotH * 0.12f)
                    lineTo(right, mid)
                    close()
                }
                drawPath(halfPath, color = fillColor)
            }

            drawPath(path, color = curveColor, style = Stroke(width = 3.2f, cap = StrokeCap.Round))
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (isFullLoop) "Shaded: Full Loop (÷2)" else "Shaded: Single Sweep (÷1)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "ΔV = ${EnergyStorageEngine.formatValue(voltageWindowV)} V · v = ${EnergyStorageEngine.formatValue(scanRateVs * 1000, 1)} mV/s",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
fun GcdCurveChart(
    voltageWindowV: Double,
    irDropV: Double,
    dischargeTimeS: Double,
    modifier: Modifier = Modifier,
) {
    val ext = LocalVoltLabColors.current
    val gridColor = ext.chartGrid
    val chargeColor = ext.chartTeal
    val dischargeColor = ext.chartAmber
    val irColor = ext.statusAlert
    val cd = stringResource(R.string.cd_gcd_chart)
    val irFraction = EnergyStorageEngine.gcdIrDropFraction(irDropV, voltageWindowV)

    SectionCard(title = "GCD Triangle Curve & IR Drop", modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .semantics { contentDescription = cd },
        ) {
            val w = size.width
            val h = size.height
            val padX = 20.dp.toPx()
            val padY = 16.dp.toPx()
            val plotW = w - padX * 2
            val plotH = h - padY * 2

            for (i in 0..4) {
                val gx = padX + plotW * i / 4f
                val gy = padY + plotH * i / 4f
                drawLine(gridColor, Offset(gx, padY), Offset(gx, h - padY), strokeWidth = 1f)
                drawLine(gridColor, Offset(padX, gy), Offset(w - padX, gy), strokeWidth = 1f)
            }

            val startX = padX + plotW * 0.06f
            val peakX = padX + plotW * 0.48f
            val endX = padX + plotW * 0.94f
            val baseY = h - padY - plotH * 0.06f
            val peakY = padY + plotH * 0.08f
            val dropY = peakY + (baseY - peakY) * irFraction

            // Charge leg
            drawLine(chargeColor, Offset(startX, baseY), Offset(peakX, peakY), strokeWidth = 3.5f, cap = StrokeCap.Round)
            // IR Drop vertical step
            if (irFraction > 0.005f) {
                drawLine(irColor, Offset(peakX, peakY), Offset(peakX, dropY), strokeWidth = 4f, cap = StrokeCap.Round)
            }
            // Discharge leg
            drawLine(dischargeColor, Offset(peakX, dropY), Offset(endX, baseY), strokeWidth = 3.5f, cap = StrokeCap.Round)
            // Highlight ΔV_eff dotted guide
            drawLine(
                color = dischargeColor.copy(alpha = 0.5f),
                start = Offset(peakX, dropY),
                end = Offset(endX, dropY),
                strokeWidth = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )
            // Key nodes
            drawCircle(chargeColor, radius = 5f, center = Offset(peakX, peakY))
            drawCircle(dischargeColor, radius = 5f, center = Offset(peakX, dropY))
            drawCircle(dischargeColor, radius = 5f, center = Offset(endX, baseY))
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot(color = chargeColor, text = "Charge")
                LegendDot(color = dischargeColor, text = "Discharge")
                if (irDropV > 0.0) LegendDot(color = irColor, text = "IR Drop")
            }
            Text(
                text = "Δt = ${EnergyStorageEngine.formatValue(dischargeTimeS, 1)} s",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun RagonePlotChart(
    energyWhKg: Double,
    powerWKg: Double,
    modifier: Modifier = Modifier,
) {
    val ext = LocalVoltLabColors.current
    val gridColor = ext.chartGrid
    val dotColor = ext.chartAmber
    val ringColor = ext.chartAmber.copy(alpha = 0.30f)
    val capBand = ext.chartIndigo.copy(alpha = 0.22f)
    val supercapBand = ext.chartTeal.copy(alpha = 0.22f)
    val batBand = ext.statusGood.copy(alpha = 0.22f)
    val cd = stringResource(R.string.cd_ragone_chart)

    // Log axes: X = Power Density 10^1 .. 10^6 W/kg; Y = Energy Density 10^-1 .. 10^3 Wh/kg
    SectionCard(title = "Ragone Plot Position (Log-Log)", modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .semantics { contentDescription = cd },
        ) {
            val w = size.width
            val h = size.height
            val padL = 22.dp.toPx()
            val padR = 14.dp.toPx()
            val padT = 14.dp.toPx()
            val padB = 18.dp.toPx()
            val plotW = w - padL - padR
            val plotH = h - padT - padB

            // Log grid
            for (i in 0..5) {
                val x = padL + plotW * i / 5f
                drawLine(gridColor, Offset(x, padT), Offset(x, h - padB), strokeWidth = 1f)
            }
            for (i in 0..4) {
                val y = padT + plotH * i / 4f
                drawLine(gridColor, Offset(padL, y), Offset(w - padR, y), strokeWidth = 1f)
            }

            // Reference regime ovals (Power x: 1..6, Energy y: -1..3)
            fun toPt(pExp: Float, eExp: Float): Offset {
                val x = padL + plotW * ((pExp - 1f) / 5f)
                val y = padT + plotH * (1f - (eExp - (-1f)) / 4f)
                return Offset(x, y)
            }

            // Capacitors (high power, low energy)
            drawRoundRect(
                color = capBand,
                topLeft = toPt(4.2f, 0.4f),
                size = Size(plotW * 0.34f, plotH * 0.30f),
                cornerRadius = CornerRadius(24f, 24f),
            )
            // Supercapacitors (mid-high power, mid energy)
            drawRoundRect(
                color = supercapBand,
                topLeft = toPt(2.3f, 1.55f),
                size = Size(plotW * 0.42f, plotH * 0.28f),
                cornerRadius = CornerRadius(24f, 24f),
            )
            // Batteries (high energy, lower-mid power)
            drawRoundRect(
                color = batBand,
                topLeft = toPt(1.1f, 2.75f),
                size = Size(plotW * 0.42f, plotH * 0.28f),
                cornerRadius = CornerRadius(24f, 24f),
            )

            // User calculated point
            val px = padL + plotW * EnergyStorageEngine.logPosition(powerWKg, 1.0, 6.0)
            val py = padT + plotH * (1f - EnergyStorageEngine.logPosition(energyWhKg, -1.0, 3.0))

            drawLine(dotColor.copy(alpha = 0.4f), Offset(px, h - padB), Offset(px, py), strokeWidth = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)))
            drawLine(dotColor.copy(alpha = 0.4f), Offset(padL, py), Offset(px, py), strokeWidth = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)))
            drawCircle(ringColor, radius = 16f, center = Offset(px, py))
            drawCircle(dotColor, radius = 7.5f, center = Offset(px, py))
            drawCircle(Color.White, radius = 3f, center = Offset(px, py))
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LegendDot(color = ext.statusGood, text = "Battery")
                LegendDot(color = ext.chartTeal, text = "Supercap")
                LegendDot(color = ext.chartIndigo, text = "Cap")
            }
            Text(
                text = "P: 10¹–10⁶ W/kg",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun EfficiencyBreakdownBars(
    items: List<Triple<String, Double, Color>>,
    modifier: Modifier = Modifier,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val cd = stringResource(R.string.cd_efficiency_chart)

    SectionCard(title = "Efficiency Breakdown", modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = cd },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items.forEach { (label, pct, color) ->
                val clamped = (pct / 100.0).toFloat().coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = "${EnergyStorageEngine.formatValue(pct, 2)}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = color,
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp)),
                    ) {
                        drawRoundRect(trackColor, cornerRadius = CornerRadius(size.height, size.height))
                        drawRoundRect(
                            color = color,
                            size = Size(size.width * clamped, size.height),
                            cornerRadius = CornerRadius(size.height, size.height),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RetentionCurveChart(
    retentionPct: Double,
    cycleCount: Double?,
    eolTargetPct: Double,
    estimatedEolCycle: Double?,
    modifier: Modifier = Modifier,
) {
    val ext = LocalVoltLabColors.current
    val gridColor = ext.chartGrid
    val lineColor = if (retentionPct >= eolTargetPct) ext.statusGood else ext.statusAlert
    val eolColor = ext.statusWarn
    val cd = stringResource(R.string.cd_retention_chart)

    SectionCard(title = "Retention Decay Trajectory", modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .semantics { contentDescription = cd },
        ) {
            val w = size.width
            val h = size.height
            val padX = 18.dp.toPx()
            val padY = 14.dp.toPx()
            val plotW = w - padX * 2
            val plotH = h - padY * 2

            // Y range 50%..115%
            val minY = 50f
            val maxY = 115f
            fun yAt(pct: Double): Float {
                val frac = ((pct.toFloat() - minY) / (maxY - minY)).coerceIn(0f, 1f)
                return padY + plotH * (1f - frac)
            }

            // Grid
            for (i in 0..4) {
                val gy = padY + plotH * i / 4f
                drawLine(gridColor, Offset(padX, gy), Offset(w - padX, gy), strokeWidth = 1f)
            }

            // EoL dashed threshold line
            val eolY = yAt(eolTargetPct)
            drawLine(
                color = eolColor,
                start = Offset(padX, eolY),
                end = Offset(w - padX, eolY),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f)),
            )

            // Measured span (cycle 0 -> N)
            val measuredEndX = if (estimatedEolCycle != null && cycleCount != null && estimatedEolCycle > cycleCount) {
                padX + plotW * (cycleCount / (estimatedEolCycle * 1.15)).toFloat().coerceIn(0.25f, 0.85f)
            } else {
                padX + plotW * 0.72f
            }

            val startPt = Offset(padX, yAt(100.0))
            val measuredPt = Offset(measuredEndX, yAt(retentionPct))

            drawLine(lineColor, startPt, measuredPt, strokeWidth = 4f, cap = StrokeCap.Round)

            // Projected dashed line if fading
            if (estimatedEolCycle != null && cycleCount != null && estimatedEolCycle > cycleCount) {
                val endX = padX + plotW * 0.96f
                val slope = (100.0 - retentionPct) / cycleCount
                val maxProjCycles = estimatedEolCycle * 1.15
                val endPct = 100.0 - slope * maxProjCycles
                drawLine(
                    color = lineColor.copy(alpha = 0.55f),
                    start = measuredPt,
                    end = Offset(endX, yAt(endPct)),
                    strokeWidth = 2.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
                )
            }

            drawCircle(lineColor, radius = 5.5f, center = startPt)
            drawCircle(lineColor, radius = 7f, center = measuredPt)
            drawCircle(Color.White, radius = 2.8f, center = measuredPt)
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendDot(color = lineColor, text = "Measured")
                LegendDot(color = eolColor, text = "EoL ${EnergyStorageEngine.formatValue(eolTargetPct, 0)}%")
            }
            if (estimatedEolCycle != null) {
                Text(
                    text = "EoL ≈ ${EnergyStorageEngine.formatValue(estimatedEolCycle, 0)} cycles",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun DodBatteryBarChart(
    socMinPct: Double,
    socMaxPct: Double,
    modifier: Modifier = Modifier,
) {
    val ext = LocalVoltLabColors.current
    val reserveColor = ext.chartIndigo.copy(alpha = 0.35f)
    val usableColor = ext.chartTeal
    val upperUnusedColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val borderColor = MaterialTheme.colorScheme.outline
    val cd = stringResource(R.string.cd_dod_chart)

    SectionCard(title = "State of Charge & DoD Window", modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .semantics { contentDescription = cd },
        ) {
            val w = size.width - 14.dp.toPx()
            val h = size.height
            val capY = h * 0.16f
            val capH = h * 0.68f
            val r = 10.dp.toPx()

            // Outer battery terminal nub
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(w + 2.dp.toPx(), h * 0.34f),
                size = Size(8.dp.toPx(), h * 0.32f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )

            // Full cell track
            drawRoundRect(
                color = upperUnusedColor,
                topLeft = Offset(0f, capY),
                size = Size(w, capH),
                cornerRadius = CornerRadius(r, r),
            )

            val minFrac = (socMinPct / 100.0).toFloat().coerceIn(0f, 1f)
            val maxFrac = (socMaxPct / 100.0).toFloat().coerceIn(0f, 1f)

            // Lower reserve buffer
            if (minFrac > 0.005f) {
                drawRoundRect(
                    color = reserveColor,
                    topLeft = Offset(0f, capY),
                    size = Size(w * minFrac, capH),
                    cornerRadius = CornerRadius(r, r),
                )
            }

            // Active DoD usable window
            val activeW = (w * (maxFrac - minFrac)).coerceAtLeast(0f)
            if (activeW > 1f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(usableColor, ext.statusGood),
                        startX = w * minFrac,
                        endX = w * maxFrac,
                    ),
                    topLeft = Offset(w * minFrac, capY),
                    size = Size(activeW, capH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
            }

            // Cell outline
            drawRoundRect(
                color = borderColor.copy(alpha = 0.6f),
                topLeft = Offset(0f, capY),
                size = Size(w, capH),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendDot(color = reserveColor, text = "Reserve")
                LegendDot(color = usableColor, text = "Usable DoD")
            }
            Text(
                text = "${EnergyStorageEngine.formatValue(socMinPct, 0)}% → ${EnergyStorageEngine.formatValue(socMaxPct, 0)}%",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Spacer(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
