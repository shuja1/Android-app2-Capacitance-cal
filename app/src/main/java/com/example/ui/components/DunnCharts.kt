package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.domain.EnergyStorageEngine
import com.example.ui.model.DunnOutput
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVoltLabColors
import kotlin.math.max
import kotlin.math.min

@Composable
fun DunnContributionChart(
    output: DunnOutput,
    modifier: Modifier = Modifier,
) {
    val ext = LocalVoltLabColors.current
    val capColor = ext.chartTeal
    val diffColor = ext.chartAmber
    val cd = stringResource(R.string.cd_dunn_bar_chart)

    SectionCard(
        title = "Capacitive vs. Diffusion Contribution",
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                ChartLegendDot(color = capColor, label = "Cap.")
                ChartLegendDot(color = diffColor, label = "Diff.")
            }
        },
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = cd },
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            output.breakdown.forEach { b ->
                val capFrac = (b.capacitivePct / 100.0).toFloat().coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${EnergyStorageEngine.formatValue(b.scanRateDisplay, 1)} ${output.scanRateUnit.label}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${EnergyStorageEngine.formatValue(b.capacitivePct, 1)}% cap  ·  ${EnergyStorageEngine.formatValue(b.diffusionPct, 1)}% diff",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp)),
                    ) {
                        val w = size.width
                        val h = size.height
                        drawRect(color = diffColor.copy(alpha = 0.85f), size = Size(w, h))
                        if (capFrac > 0f) {
                            drawRoundRect(
                                color = capColor,
                                topLeft = Offset.Zero,
                                size = Size(w * capFrac, h),
                                cornerRadius = CornerRadius(4f, 4f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DunnLinearFitChart(
    output: DunnOutput,
    modifier: Modifier = Modifier,
) {
    val ext = LocalVoltLabColors.current
    val gridColor = ext.chartGrid
    val lineColor = ext.chartTeal
    val dotColor = ext.chartIndigo
    val cd = stringResource(R.string.cd_dunn_linear_chart)

    val xs = output.breakdown.map { it.sqrtV }
    val ys = output.breakdown.map { it.iOverSqrtV }
    val currentFactorFromA = 1.0 / output.currentUnit.toBaseFactor
    val k1Scaled = output.k1 * currentFactorFromA
    val k2Scaled = output.k2 * currentFactorFromA

    SectionCard(
        title = "Dunn Plot (i / v¹ᐟ² vs. v¹ᐟ²)",
        trailing = {
            Text(
                text = "R² = ${String.format(java.util.Locale.US, "%.4f", output.rSquaredDunn)}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = ext.chartTeal,
            )
        },
        modifier = modifier,
    ) {
        RegressionScatterCanvas(
            xs = xs,
            ys = ys,
            slope = k1Scaled,
            intercept = k2Scaled,
            gridColor = gridColor,
            lineColor = lineColor,
            dotColor = dotColor,
            contentDescription = cd,
        )
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = "x: v¹ᐟ² (V/s)¹ᐟ²  ·  y: I/v¹ᐟ² (${output.currentUnit.label}·s¹ᐟ²/V¹ᐟ²)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun DunnPowerLawChart(
    output: DunnOutput,
    modifier: Modifier = Modifier,
) {
    val ext = LocalVoltLabColors.current
    val gridColor = ext.chartGrid
    val lineColor = ext.chartAmber
    val dotColor = ext.chartIndigo
    val cd = stringResource(R.string.cd_dunn_power_chart)

    val xs = output.breakdown.map { it.logV }
    val ys = output.breakdown.map { it.logAbsI }

    SectionCard(
        title = "Power-Law Fit (log|i| vs. log v)",
        trailing = {
            Text(
                text = "b = ${String.format(java.util.Locale.US, "%.3f", output.bValue)} · R² = ${String.format(java.util.Locale.US, "%.3f", output.rSquaredB)}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = ext.chartAmber,
            )
        },
        modifier = modifier,
    ) {
        RegressionScatterCanvas(
            xs = xs,
            ys = ys,
            slope = output.bValue,
            intercept = output.logA,
            gridColor = gridColor,
            lineColor = lineColor,
            dotColor = dotColor,
            contentDescription = cd,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Slope b = 0.5 (diffusion)  ·  b = 1.0 (capacitive)  ·  Current in A",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RegressionScatterCanvas(
    xs: List<Double>,
    ys: List<Double>,
    slope: Double,
    intercept: Double,
    gridColor: Color,
    lineColor: Color,
    dotColor: Color,
    contentDescription: String,
) {
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(156.dp)
            .semantics { this.contentDescription = contentDescription },
    ) {
        if (xs.size < 2) return@Canvas
        val padL = 18.dp.toPx()
        val padR = 14.dp.toPx()
        val padT = 12.dp.toPx()
        val padB = 18.dp.toPx()
        val plotW = size.width - padL - padR
        val plotH = size.height - padT - padB

        val rawMinX = xs.min()
        val rawMaxX = xs.max()
        val xPad = max((rawMaxX - rawMinX) * 0.12, 1e-6)
        val minX = rawMinX - xPad
        val maxX = rawMaxX + xPad

        val yPreds = listOf(slope * minX + intercept, slope * maxX + intercept)
        val rawMinY = min(ys.min(), yPreds.min())
        val rawMaxY = max(ys.max(), yPreds.max())
        val yPad = max((rawMaxY - rawMinY) * 0.14, 1e-6)
        val minY = rawMinY - yPad
        val maxY = rawMaxY + yPad

        fun mapX(x: Double): Float = (padL + ((x - minX) / (maxX - minX)) * plotW).toFloat()
        fun mapY(y: Double): Float = (padT + (1.0 - (y - minY) / (maxY - minY)) * plotH).toFloat()

        // Grid
        for (i in 0..4) {
            val gx = padL + plotW * i / 4f
            val gy = padT + plotH * i / 4f
            drawLine(gridColor, Offset(gx, padT), Offset(gx, padT + plotH), strokeWidth = 1f)
            drawLine(gridColor, Offset(padL, gy), Offset(padL + plotW, gy), strokeWidth = 1f)
        }
        // Axes
        drawLine(axisColor, Offset(padL, padT + plotH), Offset(padL + plotW, padT + plotH), strokeWidth = 1.6f)
        drawLine(axisColor, Offset(padL, padT), Offset(padL, padT + plotH), strokeWidth = 1.6f)

        // Regression line
        drawLine(
            color = lineColor,
            start = Offset(mapX(minX), mapY(slope * minX + intercept)),
            end = Offset(mapX(maxX), mapY(slope * maxX + intercept)),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 6f)),
        )

        // Data points
        xs.indices.forEach { i ->
            val cx = mapX(xs[i])
            val cy = mapY(ys[i])
            drawCircle(color = dotColor.copy(alpha = 0.25f), radius = 8.dp.toPx(), center = Offset(cx, cy))
            drawCircle(color = dotColor, radius = 4.2.dp.toPx(), center = Offset(cx, cy))
        }
    }
}

@Composable
internal fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
