package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.domain.ElectrochemAdvancedEngine
import com.example.ui.domain.EnergyStorageEngine
import com.example.ui.model.EisCircuitType
import com.example.ui.model.EisOutput
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVoltLabColors
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min

/**
 * Vector schematic drawing accurate electrical symbols for EIS equivalent circuits:
 * - Resistors (zigzag)
 * - Capacitors (parallel plates)
 * - CPE (angled chevron double plates)
 * - Warburg impedance Z_w (W symbol box)
 */
@Composable
fun EisEquivalentCircuitDiagram(
    circuit: EisCircuitType,
    rsLabel: String,
    rctLabel: String,
    capOrCpeLabel: String,
    warburgLabel: String? = null,
    seiRLabel: String? = null,
    seiCLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    val ext = LocalVoltLabColors.current
    val wireColor = MaterialTheme.colorScheme.onSurface
    val resistorColor = ext.chartTeal
    val capColor = ext.chartIndigo
    val warburgColor = ext.chartAmber
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val subTextColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val cd = stringResource(R.string.cd_eis_circuit)

    SectionCard(
        title = "Equivalent Circuit Diagram",
        trailing = {
            Text(
                text = circuit.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = ext.chartTeal,
            )
        },
        modifier = modifier,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .semantics { contentDescription = cd },
        ) {
            val w = size.width
            val h = size.height
            val midY = h * 0.50f
            val topY = h * 0.25f
            val botY = h * 0.76f
            val stroke = 2.2.dp.toPx()

            val paintLabel = android.graphics.Paint().apply {
                isAntiAlias = true
                color = textColor
                textSize = 10.5.dp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
            }
            val paintVal = android.graphics.Paint().apply {
                isAntiAlias = true
                color = subTextColor
                textSize = 9.2.dp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                typeface = android.graphics.Typeface.MONOSPACE
            }

            fun label(text: String, sub: String?, x: Float, y: Float) {
                drawContext.canvas.nativeCanvas.drawText(text, x, y, paintLabel)
                if (!sub.isNullOrBlank()) {
                    drawContext.canvas.nativeCanvas.drawText(sub, x, y + 11.5.dp.toPx(), paintVal)
                }
            }

            // Left & right terminals
            val xStart = 12.dp.toPx()
            val xEnd = w - 12.dp.toPx()
            drawCircle(wireColor, radius = 3.5.dp.toPx(), center = Offset(xStart, midY), style = Stroke(stroke))
            drawCircle(wireColor, radius = 3.5.dp.toPx(), center = Offset(xEnd, midY), style = Stroke(stroke))

            val hasSei = circuit == EisCircuitType.TWO_TIME_CONSTANT
            val hasWarburg = circuit != EisCircuitType.SIMPLE_RC
            val usesCpe = circuit == EisCircuitType.RANDLES_CPE || circuit == EisCircuitType.TWO_TIME_CONSTANT

            // Horizontal layout anchors
            val rsLeft = xStart + 10.dp.toPx()
            val rsRight = if (hasSei) w * 0.22f else w * 0.28f
            drawLine(wireColor, Offset(xStart + 3.5.dp.toPx(), midY), Offset(rsLeft, midY), stroke)
            drawResistor(rsLeft, rsRight, midY, resistorColor, stroke)
            label("Rₛ", rsLabel, (rsLeft + rsRight) / 2f, midY - 18.dp.toPx())

            var curX = rsRight

            // Optional SEI parallel block
            if (hasSei) {
                val seiL = w * 0.28f
                val seiR = w * 0.50f
                drawLine(wireColor, Offset(curX, midY), Offset(seiL, midY), stroke)
                // Vertical splits
                drawLine(wireColor, Offset(seiL, topY), Offset(seiL, botY), stroke)
                drawLine(wireColor, Offset(seiR, topY), Offset(seiR, botY), stroke)
                // Top: C_SEI
                drawLine(wireColor, Offset(seiL, topY), Offset((seiL + seiR) / 2f - 5.dp.toPx(), topY), stroke)
                drawCapacitor((seiL + seiR) / 2f, topY, capColor, stroke, isCpe = false)
                drawLine(wireColor, Offset((seiL + seiR) / 2f + 5.dp.toPx(), topY), Offset(seiR, topY), stroke)
                label("C_SEI", seiCLabel, (seiL + seiR) / 2f, topY - 16.dp.toPx())
                // Bottom: R_SEI
                drawResistor(seiL + 8.dp.toPx(), seiR - 8.dp.toPx(), botY, resistorColor, stroke)
                drawLine(wireColor, Offset(seiL, botY), Offset(seiL + 8.dp.toPx(), botY), stroke)
                drawLine(wireColor, Offset(seiR - 8.dp.toPx(), botY), Offset(seiR, botY), stroke)
                label("R_SEI", seiRLabel, (seiL + seiR) / 2f, botY + 18.dp.toPx())
                curX = seiR
            }

            // Main Randles parallel block
            val parL = if (hasSei) w * 0.56f else w * 0.36f
            val parR = xEnd - 18.dp.toPx()
            drawLine(wireColor, Offset(curX, midY), Offset(parL, midY), stroke)
            drawLine(wireColor, Offset(parL, topY), Offset(parL, botY), stroke)
            drawLine(wireColor, Offset(parR, topY), Offset(parR, botY), stroke)
            drawLine(wireColor, Offset(parR, midY), Offset(xEnd - 3.5.dp.toPx(), midY), stroke)

            // Top branch: C_dl or CPE
            val capX = (parL + parR) / 2f
            drawLine(wireColor, Offset(parL, topY), Offset(capX - 6.dp.toPx(), topY), stroke)
            drawCapacitor(capX, topY, capColor, stroke, isCpe = usesCpe)
            drawLine(wireColor, Offset(capX + 6.dp.toPx(), topY), Offset(parR, topY), stroke)
            label(if (usesCpe) "CPE" else "C_dl", capOrCpeLabel, capX, topY - 16.dp.toPx())

            // Bottom branch: R_ct (+ Warburg Zw)
            if (hasWarburg) {
                val midSplit = parL + (parR - parL) * 0.52f
                val rL = parL + 6.dp.toPx()
                val rR = midSplit - 4.dp.toPx()
                drawLine(wireColor, Offset(parL, botY), Offset(rL, botY), stroke)
                drawResistor(rL, rR, botY, resistorColor, stroke)
                drawLine(wireColor, Offset(rR, botY), Offset(midSplit, botY), stroke)
                label("R_ct", rctLabel, (rL + rR) / 2f, botY + 18.dp.toPx())

                val wCenter = (midSplit + parR) / 2f
                val wHalf = 10.dp.toPx()
                drawLine(wireColor, Offset(midSplit, botY), Offset(wCenter - wHalf, botY), stroke)
                drawWarburg(wCenter, botY, warburgColor, stroke)
                drawLine(wireColor, Offset(wCenter + wHalf, botY), Offset(parR, botY), stroke)
                label("Z_w", warburgLabel, wCenter, botY + 18.dp.toPx())
            } else {
                val rL = parL + 18.dp.toPx()
                val rR = parR - 18.dp.toPx()
                drawLine(wireColor, Offset(parL, botY), Offset(rL, botY), stroke)
                drawResistor(rL, rR, botY, resistorColor, stroke)
                drawLine(wireColor, Offset(rR, botY), Offset(parR, botY), stroke)
                label("R_ct", rctLabel, (rL + rR) / 2f, botY + 18.dp.toPx())
            }
        }
        Text(
            text = "Notation: ${circuit.notation}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun DrawScope.drawResistor(left: Float, right: Float, y: Float, color: Color, stroke: Float) {
    val len = right - left
    val amp = 6.5.dp.toPx()
    val lead = len * 0.1f
    val path = Path().apply {
        moveTo(left, y)
        lineTo(left + lead, y)
        val bodyLen = len - 2 * lead
        val peaks = 6
        for (i in 1..peaks) {
            val px = left + lead + bodyLen * (i - 0.5f) / peaks
            val py = y + if (i % 2 == 1) -amp else amp
            lineTo(px, py)
        }
        lineTo(right - lead, y)
        lineTo(right, y)
    }
    drawPath(path, color = color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawCapacitor(cx: Float, y: Float, color: Color, stroke: Float, isCpe: Boolean) {
    val halfGap = 5.dp.toPx()
    val plateHalfH = 10.dp.toPx()
    if (isCpe) {
        // Angled chevron CPE symbol
        val bend = 5.dp.toPx()
        val p1 = Path().apply {
            moveTo(cx - halfGap - bend * 0.6f, y - plateHalfH)
            lineTo(cx - halfGap + bend * 0.6f, y)
            lineTo(cx - halfGap - bend * 0.6f, y + plateHalfH)
        }
        val p2 = Path().apply {
            moveTo(cx + halfGap - bend * 0.6f, y - plateHalfH)
            lineTo(cx + halfGap + bend * 0.6f, y)
            lineTo(cx + halfGap - bend * 0.6f, y + plateHalfH)
        }
        drawPath(p1, color = color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(p2, color = color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    } else {
        drawLine(color, Offset(cx - halfGap, y - plateHalfH), Offset(cx - halfGap, y + plateHalfH), stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(cx + halfGap, y - plateHalfH), Offset(cx + halfGap, y + plateHalfH), stroke, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawWarburg(cx: Float, y: Float, color: Color, stroke: Float) {
    val halfW = 9.dp.toPx()
    val halfH = 8.dp.toPx()
    val path = Path().apply {
        moveTo(cx - halfW, y - halfH * 0.6f)
        lineTo(cx - halfW * 0.5f, y + halfH)
        lineTo(cx, y - halfH * 0.3f)
        lineTo(cx + halfW * 0.5f, y + halfH)
        lineTo(cx + halfW, y - halfH * 0.6f)
    }
    drawPath(path, color = color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/**
 * Equal-aspect Nyquist Plot (-Z'' vs Z') so charge-transfer semicircles render faithfully.
 */
@Composable
fun NyquistPlotChart(
    output: EisOutput,
    modifier: Modifier = Modifier,
) {
    val ext = LocalVoltLabColors.current
    val gridColor = ext.chartGrid
    val curveColor = ext.chartTeal
    val measuredColor = ext.chartAmber
    val guideColor = ext.chartIndigo
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    val labelArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val cd = stringResource(R.string.cd_nyquist_chart)

    SectionCard(
        title = "Nyquist Plot (−Z'' vs. Z')",
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                ChartLegendDot(color = curveColor, label = "Model")
                if (output.measuredPoints.isNotEmpty()) {
                    ChartLegendDot(color = measuredColor, label = "Data")
                }
            }
        },
        modifier = modifier,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .semantics { contentDescription = cd },
        ) {
            val allPts = if (output.measuredPoints.isNotEmpty()) output.curve + output.measuredPoints else output.curve
            if (allPts.isEmpty()) return@Canvas

            val padL = 38.dp.toPx()
            val padR = 14.dp.toPx()
            val padT = 14.dp.toPx()
            val padB = 26.dp.toPx()
            val plotW = size.width - padL - padR
            val plotH = size.height - padT - padB

            val minReal = min(0.0, allPts.minOf { it.zReal })
            val maxReal = allPts.maxOf { it.zReal } * 1.08
            val maxNegImag = max(allPts.maxOf { -it.zImag } * 1.15, (maxReal - minReal) * 0.25)

            // Equal-scale units-per-pixel so semicircle stays circular!
            val spanX = max(maxReal - minReal, 1e-3)
            val spanY = max(maxNegImag, 1e-3)
            val scale = min(plotW.toDouble() / spanX, plotH.toDouble() / spanY)
            val usedSpanX = plotW.toDouble() / scale
            val usedSpanY = plotH.toDouble() / scale

            fun mapX(zr: Double): Float = padL + ((zr - minReal) * scale).toFloat()
            fun mapY(negZi: Double): Float = (padT + plotH) - (negZi * scale).toFloat()

            val tickPaint = android.graphics.Paint().apply {
                isAntiAlias = true
                color = labelArgb
                textSize = 9.dp.toPx()
                typeface = android.graphics.Typeface.MONOSPACE
            }

            // Grid + tick labels
            val steps = 4
            for (i in 0..steps) {
                val frac = i / steps.toFloat()
                val gx = padL + plotW * frac
                val gy = padT + plotH * (1f - frac)
                drawLine(gridColor, Offset(gx, padT), Offset(gx, padT + plotH), strokeWidth = 1f)
                drawLine(gridColor, Offset(padL, gy), Offset(padL + plotW, gy), strokeWidth = 1f)

                val xVal = minReal + usedSpanX * frac
                val yVal = usedSpanY * frac
                tickPaint.textAlign = android.graphics.Paint.Align.CENTER
                drawContext.canvas.nativeCanvas.drawText(EnergyStorageEngine.formatValue(xVal, 1), gx, padT + plotH + 13.dp.toPx(), tickPaint)
                tickPaint.textAlign = android.graphics.Paint.Align.RIGHT
                drawContext.canvas.nativeCanvas.drawText(EnergyStorageEngine.formatValue(yVal, 1), padL - 5.dp.toPx(), gy + 3.dp.toPx(), tickPaint)
            }

            // Axes
            drawLine(axisColor, Offset(padL, padT + plotH), Offset(padL + plotW, padT + plotH), strokeWidth = 1.6f)
            drawLine(axisColor, Offset(padL, padT), Offset(padL, padT + plotH), strokeWidth = 1.6f)

            // 45° Warburg slope reference guide from Rs+Rct if Warburg is enabled
            if ((output.warburgSigma ?: 0.0) > 0.0) {
                val startR = output.rsOhm + output.rctOhm
                val tailLen = min(usedSpanX - (startR - minReal), usedSpanY) * 0.72
                if (tailLen > 0) {
                    drawLine(
                        color = guideColor.copy(alpha = 0.45f),
                        start = Offset(mapX(startR), mapY(0.0)),
                        end = Offset(mapX(startR + tailLen), mapY(tailLen)),
                        strokeWidth = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
                    )
                }
            }

            // Model impedance curve
            val path = Path().apply {
                output.curve.forEachIndexed { idx, p ->
                    val x = mapX(p.zReal)
                    val y = mapY(-p.zImag)
                    if (idx == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            drawPath(path, color = curveColor, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

            // Measured Excel overlay points
            output.measuredPoints.forEach { m ->
                drawCircle(measuredColor, radius = 3.2.dp.toPx(), center = Offset(mapX(m.zReal), mapY(-m.zImag)))
            }

            // Highlight Rs intercept dot
            drawCircle(guideColor, radius = 4.5.dp.toPx(), center = Offset(mapX(output.rsOhm), mapY(0.0)))
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = "Z' Real (Ω)  ·  1:1 equal aspect ratio",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Rₛ = ${EnergyStorageEngine.formatValue(output.rsOhm, 2)} Ω",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = guideColor,
            )
        }
    }
}

/**
 * Dual Bode Plot: top panel = log10|Z| vs log10(f), bottom panel = -Phase θ (°) vs log10(f).
 */
@Composable
fun BodePlotChart(
    output: EisOutput,
    modifier: Modifier = Modifier,
) {
    val ext = LocalVoltLabColors.current
    val gridColor = ext.chartGrid
    val magColor = ext.chartTeal
    val phaseColor = ext.chartIndigo
    val measuredColor = ext.chartAmber
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val labelArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val cd = stringResource(R.string.cd_bode_chart)

    val allPts = if (output.measuredPoints.isNotEmpty()) output.curve + output.measuredPoints else output.curve
    if (allPts.isEmpty()) return

    val minLogF = floor(allPts.minOf { log10(it.freqHz) })
    val maxLogF = ceil(allPts.maxOf { log10(it.freqHz) }).coerceAtLeast(minLogF + 1.0)
    val minLogZ = floor(allPts.minOf { log10(it.zMag.coerceAtLeast(1e-6)) })
    val maxLogZ = ceil(allPts.maxOf { log10(it.zMag.coerceAtLeast(1e-6)) }).coerceAtLeast(minLogZ + 1.0)

    SectionCard(
        title = "Bode Plot (|Z| & Phase vs. Frequency)",
        trailing = {
            Text(
                text = "Peak: ${EnergyStorageEngine.formatValue(-output.peakPhaseDeg, 1)}°",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = phaseColor,
            )
        },
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = cd },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Magnitude Panel
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("log₁₀ |Z| (Ω)", style = MaterialTheme.typography.labelSmall, color = magColor, fontWeight = FontWeight.SemiBold)
                ChartLegendDot(color = magColor, label = "|Z|")
            }
            Canvas(modifier = Modifier.fillMaxWidth().height(112.dp)) {
                val padL = 32.dp.toPx()
                val padR = 10.dp.toPx()
                val padT = 8.dp.toPx()
                val padB = 14.dp.toPx()
                val plotW = size.width - padL - padR
                val plotH = size.height - padT - padB
                fun mapX(logF: Double) = (padL + ((logF - minLogF) / (maxLogF - minLogF)) * plotW).toFloat()
                fun mapY(logZ: Double) = (padT + (1.0 - (logZ - minLogZ) / (maxLogZ - minLogZ)) * plotH).toFloat()

                val tickPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = labelArgb
                    textSize = 8.5.dp.toPx()
                    typeface = android.graphics.Typeface.MONOSPACE
                    textAlign = android.graphics.Paint.Align.RIGHT
                }
                for (z in minLogZ.toInt()..maxLogZ.toInt()) {
                    val y = mapY(z.toDouble())
                    drawLine(gridColor, Offset(padL, y), Offset(padL + plotW, y), 1f)
                    drawContext.canvas.nativeCanvas.drawText("10^$z", padL - 4.dp.toPx(), y + 3.dp.toPx(), tickPaint)
                }
                for (f in minLogF.toInt()..maxLogF.toInt()) {
                    val x = mapX(f.toDouble())
                    drawLine(gridColor, Offset(x, padT), Offset(x, padT + plotH), 1f)
                }
                drawLine(axisColor, Offset(padL, padT + plotH), Offset(padL + plotW, padT + plotH), 1.4f)
                drawLine(axisColor, Offset(padL, padT), Offset(padL, padT + plotH), 1.4f)

                val path = Path().apply {
                    output.curve.forEachIndexed { i, p ->
                        val x = mapX(log10(p.freqHz))
                        val y = mapY(log10(p.zMag.coerceAtLeast(1e-6)))
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                drawPath(path, magColor, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                output.measuredPoints.forEach { m ->
                    drawCircle(measuredColor, radius = 2.6.dp.toPx(), center = Offset(mapX(log10(m.freqHz)), mapY(log10(m.zMag.coerceAtLeast(1e-6)))))
                }
            }

            // Phase Panel
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("−Phase Angle θ (°)", style = MaterialTheme.typography.labelSmall, color = phaseColor, fontWeight = FontWeight.SemiBold)
                Text("f_peak: ${ElectrochemAdvancedEngine.formatFreq(output.peakPhaseFreqHz)}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Canvas(modifier = Modifier.fillMaxWidth().height(112.dp)) {
                val padL = 32.dp.toPx()
                val padR = 10.dp.toPx()
                val padT = 8.dp.toPx()
                val padB = 22.dp.toPx()
                val plotW = size.width - padL - padR
                val plotH = size.height - padT - padB
                fun mapX(logF: Double) = (padL + ((logF - minLogF) / (maxLogF - minLogF)) * plotW).toFloat()
                fun mapY(negDeg: Double) = (padT + (1.0 - (negDeg.coerceIn(0.0, 90.0) / 90.0)) * plotH).toFloat()

                val tickPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = labelArgb
                    textSize = 8.5.dp.toPx()
                    typeface = android.graphics.Typeface.MONOSPACE
                }
                listOf(0, 30, 45, 60, 90).forEach { deg ->
                    val y = mapY(deg.toDouble())
                    drawLine(
                        color = if (deg == 45) ext.chartAmber.copy(alpha = 0.45f) else gridColor,
                        start = Offset(padL, y),
                        end = Offset(padL + plotW, y),
                        strokeWidth = 1f,
                        pathEffect = if (deg == 45) PathEffect.dashPathEffect(floatArrayOf(6f, 5f)) else null,
                    )
                    tickPaint.textAlign = android.graphics.Paint.Align.RIGHT
                    drawContext.canvas.nativeCanvas.drawText("$deg°", padL - 4.dp.toPx(), y + 3.dp.toPx(), tickPaint)
                }
                val fStep = max(1, ((maxLogF - minLogF) / 5.0).toInt())
                for (f in minLogF.toInt()..maxLogF.toInt()) {
                    val x = mapX(f.toDouble())
                    drawLine(gridColor, Offset(x, padT), Offset(x, padT + plotH), 1f)
                    if ((f - minLogF.toInt()) % fStep == 0 || f == maxLogF.toInt()) {
                        tickPaint.textAlign = android.graphics.Paint.Align.CENTER
                        drawContext.canvas.nativeCanvas.drawText("10^$f", x, padT + plotH + 12.dp.toPx(), tickPaint)
                    }
                }
                drawLine(axisColor, Offset(padL, padT + plotH), Offset(padL + plotW, padT + plotH), 1.4f)
                drawLine(axisColor, Offset(padL, padT), Offset(padL, padT + plotH), 1.4f)

                val path = Path().apply {
                    output.curve.forEachIndexed { i, p ->
                        val x = mapX(log10(p.freqHz))
                        val y = mapY(-p.phaseDeg)
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                drawPath(path, phaseColor, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                output.measuredPoints.forEach { m ->
                    drawCircle(measuredColor, radius = 2.6.dp.toPx(), center = Offset(mapX(log10(m.freqHz)), mapY(-m.phaseDeg)))
                }
            }
            Text(
                text = "Horizontal axis: log₁₀ Frequency (Hz)  ·  Dashed line marks 45° Warburg phase",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
