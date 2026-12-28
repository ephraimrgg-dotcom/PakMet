package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.example.core.UnitsAndMath
import com.example.domain.HourlyConsensusPoint
import com.example.domain.HourlyPoint
import com.example.domain.ModelFetchStatus
import com.example.domain.ModelForecastResult
import com.example.domain.UpperAirLevelData
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ModelPalette
import com.example.ui.theme.SlateDim
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Multi-model temperature consensus envelope chart:
 * draws shaded min–max spread band, individual NWP traces, and bold consensus mean curve.
 */
@Composable
fun ConsensusTemperatureEnvelopeChart(
    consensusPoints: List<HourlyConsensusPoint>,
    models: List<ModelForecastResult>,
    modifier: Modifier = Modifier
) {
    val sliced = consensusPoints.take(36)
    if (sliced.size < 2) return

    val allVals = sliced.flatMap { listOfNotNull(it.minTempC, it.maxTempC, it.meanTempC) }
    if (allVals.isEmpty()) return
    val minV = (allVals.minOrNull() ?: 0.0) - 2.0
    val maxV = (allVals.maxOrNull() ?: 10.0) + 2.0
    val span = (maxV - minV).coerceAtLeast(1.0)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
    ) {
        val leftPad = 42f
        val rightPad = 14f
        val topPad = 18f
        val bottomPad = 28f
        val chartW = size.width - leftPad - rightPad
        val chartH = size.height - topPad - bottomPad

        fun xAt(i: Int): Float = leftPad + chartW * (i.toFloat() / (sliced.size - 1).coerceAtLeast(1))
        fun yAt(v: Double): Float = topPad + chartH * (1f - ((v - minV) / span).toFloat())

        // Horizontal grid lines + labels
        val textPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#94A3B8")
            textSize = 24f
            isAntiAlias = true
            typeface = android.graphics.Typeface.MONOSPACE
        }
        val steps = 4
        for (s in 0..steps) {
            val valAt = minV + span * (s.toFloat() / steps)
            val y = yAt(valAt)
            drawLine(
                color = Color(0x2294A3B8),
                start = Offset(leftPad, y),
                end = Offset(size.width - rightPad, y),
                strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            )
            drawContext.canvas.nativeCanvas.drawText("${valAt.roundToInt()}°", 2f, y + 8f, textPaint)
        }

        // Shaded min–max envelope polygon
        val bandPath = Path()
        var started = false
        for (i in sliced.indices) {
            val hi = sliced[i].maxTempC ?: continue
            val x = xAt(i)
            val y = yAt(hi)
            if (!started) {
                bandPath.moveTo(x, y)
                started = true
            } else bandPath.lineTo(x, y)
        }
        for (i in sliced.indices.reversed()) {
            val lo = sliced[i].minTempC ?: continue
            bandPath.lineTo(xAt(i), yAt(lo))
        }
        bandPath.close()
        drawPath(
            path = bandPath,
            brush = Brush.verticalGradient(
                listOf(Color(0x4038BDF8), Color(0x120EA5E9))
            )
        )

        // Individual model faint traces
        val activeModels = models.filter { it.status == ModelFetchStatus.AVAILABLE }
        val timeIndexMap = sliced.mapIndexed { idx, pt -> pt.timeIso to idx }.toMap()
        activeModels.forEachIndexed { mIdx, model ->
            val color = ModelPalette[mIdx % ModelPalette.size].copy(alpha = 0.55f)
            val p = Path()
            var traceStarted = false
            for (h in model.hourly) {
                val i = timeIndexMap[h.timeIso] ?: continue
                val t = h.temperatureC ?: continue
                val x = xAt(i)
                val y = yAt(t)
                if (!traceStarted) {
                    p.moveTo(x, y)
                    traceStarted = true
                } else p.lineTo(x, y)
            }
            if (traceStarted) {
                drawPath(p, color = color, style = Stroke(width = 2.2f, cap = StrokeCap.Round))
            }
        }

        // Mean consensus bold white-cyan line
        val meanPath = Path()
        var meanStarted = false
        for (i in sliced.indices) {
            val m = sliced[i].meanTempC ?: continue
            val x = xAt(i)
            val y = yAt(m)
            if (!meanStarted) {
                meanPath.moveTo(x, y)
                meanStarted = true
            } else meanPath.lineTo(x, y)
        }
        if (meanStarted) {
            drawPath(meanPath, color = Color(0xFFF1F5F9), style = Stroke(width = 5f, cap = StrokeCap.Round))
        }

        // X-axis time labels
        val labelInterval = (sliced.size / 4).coerceAtLeast(1)
        for (i in sliced.indices step labelInterval) {
            val hh = sliced[i].timeIso.let { if (it.length >= 16) it.substring(11, 16) else it }
            drawContext.canvas.nativeCanvas.drawText(hh, xAt(i) - 18f, size.height - 4f, textPaint)
        }
    }
}

/**
 * Hourly precipitation volume & probability bars.
 */
@Composable
fun HourlyPrecipBarChart(
    hourly: List<HourlyPoint>,
    modifier: Modifier = Modifier
) {
    val sliced = hourly.take(24)
    if (sliced.isEmpty()) return
    val maxMm = (sliced.mapNotNull { it.precipitationMm }.maxOrNull() ?: 0.0).coerceAtLeast(2.0)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(110.dp)
    ) {
        val barSlot = size.width / sliced.size.coerceAtLeast(1)
        val barW = (barSlot * 0.62f).coerceAtLeast(4f)
        val bottomY = size.height - 22f
        val availH = bottomY - 12f
        val textPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#94A3B8")
            textSize = 21f
            isAntiAlias = true
            typeface = android.graphics.Typeface.MONOSPACE
        }

        drawLine(
            color = Color(0x3394A3B8),
            start = Offset(0f, bottomY),
            end = Offset(size.width, bottomY),
            strokeWidth = 1.5f
        )

        sliced.forEachIndexed { idx, pt ->
            val xCenter = barSlot * idx + barSlot / 2f
            val prob = (pt.precipitationProbability ?: 0.0).coerceIn(0.0, 100.0) / 100.0
            val mm = (pt.precipitationMm ?: 0.0).coerceAtLeast(0.0)

            // Faint probability backdrop bar
            if (prob > 0.0) {
                val pH = (prob * availH).toFloat()
                drawRect(
                    color = ElectricBlue.copy(alpha = 0.22f),
                    topLeft = Offset(xCenter - barW / 2f, bottomY - pH),
                    size = Size(barW, pH)
                )
            }
            // Precipitation mm foreground bar
            if (mm > 0.0) {
                val mH = ((mm / maxMm) * availH).toFloat().coerceAtLeast(4f)
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF7DD3FC), CyanPrimary)),
                    topLeft = Offset(xCenter - barW / 2f, bottomY - mH),
                    size = Size(barW, mH)
                )
            }
            if (idx % 6 == 0) {
                val label = pt.timeIso.let { if (it.length >= 16) it.substring(11, 16) else it }
                drawContext.canvas.nativeCanvas.drawText(label, xCenter - 18f, size.height - 2f, textPaint)
            }
        }
    }
}

/**
 * Polar Wind Hodograph drawn from actual multi-level wind vectors (10m -> 925 -> 850 -> 700 -> 500 -> 300 -> 250 hPa).
 */
@Composable
fun WindHodographCanvas(
    surfaceWindKmh: Double?,
    surfaceWindDirDeg: Double?,
    levels: List<UpperAirLevelData>,
    modifier: Modifier = Modifier
) {
    val points = mutableListOf<Triple<String, Double, Double>>() // label, u(kt), v(kt)
    if (surfaceWindKmh != null && surfaceWindDirDeg != null) {
        val (u, v) = UnitsAndMath.windToUv(UnitsAndMath.kmhToKnots(surfaceWindKmh), surfaceWindDirDeg)
        points.add(Triple("SFC", u, v))
    }
    levels.forEach { lvl ->
        val ws = lvl.windSpeedKmh ?: return@forEach
        val wd = lvl.windDirectionDeg ?: return@forEach
        val (u, v) = UnitsAndMath.windToUv(UnitsAndMath.kmhToKnots(ws), wd)
        points.add(Triple("${lvl.pressureHpa}", u, v))
    }

    val maxSpeedKt = (points.maxOfOrNull { kotlin.math.sqrt(it.second * it.second + it.third * it.third) } ?: 40.0)
        .coerceAtLeast(30.0) * 1.15

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(250.dp)
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = minOf(size.width, size.height) * 0.42f

        val ringPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#64748B")
            textSize = 22f
            isAntiAlias = true
            typeface = android.graphics.Typeface.MONOSPACE
        }
        // Range rings
        val ringSteps = listOf(0.25f, 0.5f, 0.75f, 1.0f)
        ringSteps.forEach { frac ->
            drawCircle(
                color = Color(0x2894A3B8),
                radius = maxR * frac,
                center = Offset(cx, cy),
                style = Stroke(width = 1.5f)
            )
            val ktLabel = "${(maxSpeedKt * frac).roundToInt()}kt"
            drawContext.canvas.nativeCanvas.drawText(ktLabel, cx + 6f, cy - maxR * frac + 18f, ringPaint)
        }
        // Crosshairs
        drawLine(Color(0x2E94A3B8), Offset(cx - maxR, cy), Offset(cx + maxR, cy), 1.5f)
        drawLine(Color(0x2E94A3B8), Offset(cx, cy - maxR), Offset(cx, cy + maxR), 1.5f)

        val levelColors = listOf(
            Color(0xFF34D399), // SFC
            Color(0xFF38BDF8), // 925
            Color(0xFF60A5FA), // 850
            Color(0xFFA78BFA), // 700
            Color(0xFFFBBF24), // 500
            Color(0xFFF97316), // 300
            Color(0xFFFB7185)  // 250
        )

        val mapped = points.mapIndexed { idx, (label, u, v) ->
            val px = cx + ((u / maxSpeedKt) * maxR).toFloat()
            val py = cy - ((v / maxSpeedKt) * maxR).toFloat()
            Triple(label, Offset(px, py), levelColors[idx % levelColors.size])
        }

        for (i in 0 until mapped.size - 1) {
            drawLine(
                color = mapped[i + 1].third,
                start = mapped[i].second,
                end = mapped[i + 1].second,
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
        }
        val labelPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#F1F5F9")
            textSize = 23f
            isAntiAlias = true
            isFakeBoldText = true
            typeface = android.graphics.Typeface.MONOSPACE
        }
        mapped.forEach { (label, pt, color) ->
            drawCircle(color = color, radius = 8f, center = pt)
            drawCircle(color = Color(0xFF060D1A), radius = 3.5f, center = pt)
            drawContext.canvas.nativeCanvas.drawText(label, pt.x + 11f, pt.y + 7f, labelPaint)
        }
    }
}

/**
 * Horizontal temperature spread range chart comparing each of the available NWP models.
 */
@Composable
fun ModelTemperatureSpreadBar(
    modelTempC: Double?,
    minTempC: Double?,
    maxTempC: Double?,
    avgTempC: Double?,
    accentColor: Color,
    isOutlier: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val cy = size.height / 2f
        drawLine(
            color = SlateDim.copy(alpha = 0.35f),
            start = Offset(0f, cy),
            end = Offset(size.width, cy),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
        if (modelTempC == null || minTempC == null || maxTempC == null || avgTempC == null) return@Canvas
        val span = (maxTempC - minTempC).coerceAtLeast(1.0)
        val pad = span * 0.15
        val lo = minTempC - pad
        val hi = maxTempC + pad
        val range = (hi - lo).coerceAtLeast(1.0)
        fun xOf(v: Double) = (((v - lo) / range) * size.width).toFloat().coerceIn(6f, size.width - 6f)

        val xAvg = xOf(avgTempC)
        val xMod = xOf(modelTempC)
        // Average marker tick
        drawLine(
            color = Color(0xCCF1F5F9),
            start = Offset(xAvg, 0f),
            end = Offset(xAvg, size.height),
            strokeWidth = 3f
        )
        // Deviation bar from consensus mean
        drawLine(
            color = if (isOutlier) Color(0xFFFB7185) else accentColor,
            start = Offset(minOf(xAvg, xMod), cy),
            end = Offset(maxOf(xAvg, xMod), cy),
            strokeWidth = 7f,
            cap = StrokeCap.Round
        )
        if (abs(xMod - xAvg) < 2f) {
            drawCircle(color = accentColor, radius = 6f, center = Offset(xMod, cy))
        } else {
            drawCircle(
                color = if (isOutlier) Color(0xFFFB7185) else accentColor,
                radius = 7f,
                center = Offset(xMod, cy)
            )
        }
    }
}

/**
 * Vertical atmospheric temperature profile (925 hPa to 250 hPa).
 */
@Composable
fun UpperAirTempProfileChart(
    levels: List<UpperAirLevelData>,
    modifier: Modifier = Modifier
) {
    val valid = levels.filter { it.tempC != null }.sortedByDescending { it.pressureHpa }
    if (valid.size < 2) return
    val temps = valid.mapNotNull { it.tempC }
    val minT = (temps.minOrNull() ?: -60.0) - 5.0
    val maxT = (temps.maxOrNull() ?: 30.0) + 5.0
    val span = (maxT - minT).coerceAtLeast(1.0)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
    ) {
        val leftPad = 68f
        val rightPad = 24f
        val topPad = 18f
        val bottomPad = 28f
        val chartW = size.width - leftPad - rightPad
        val chartH = size.height - topPad - bottomPad
        val textPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#94A3B8")
            textSize = 22f
            isAntiAlias = true
            typeface = android.graphics.Typeface.MONOSPACE
        }

        val yAt = { idx: Int -> topPad + chartH * (1f - idx.toFloat() / (valid.size - 1).coerceAtLeast(1)) }
        val xAt = { t: Double -> leftPad + chartW * ((t - minT) / span).toFloat() }

        // 0°C freezing line
        if (0.0 in minT..maxT) {
            val x0 = xAt(0.0)
            drawLine(
                color = Color(0x8838BDF8),
                start = Offset(x0, topPad),
                end = Offset(x0, topPad + chartH),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
            )
            drawContext.canvas.nativeCanvas.drawText("0°C", x0 - 16f, size.height - 4f, textPaint)
        }

        val path = Path()
        val tdPath = Path()
        var tdStarted = false
        valid.forEachIndexed { i, lvl ->
            val y = yAt(i)
            drawLine(Color(0x1E94A3B8), Offset(leftPad, y), Offset(size.width - rightPad, y), 1f)
            drawContext.canvas.nativeCanvas.drawText("${lvl.pressureHpa}hPa", 0f, y + 7f, textPaint)
            val x = xAt(lvl.tempC!!)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)

            val td = lvl.dewPointC
            if (td != null) {
                val xTd = xAt(td.coerceIn(minT, maxT))
                if (!tdStarted) {
                    tdPath.moveTo(xTd, y)
                    tdStarted = true
                } else tdPath.lineTo(xTd, y)
            }
        }
        drawPath(path, color = Color(0xFFFB7185), style = Stroke(width = 4.5f, cap = StrokeCap.Round))
        if (tdStarted) {
            drawPath(tdPath, color = Color(0xFF34D399), style = Stroke(width = 3.5f, cap = StrokeCap.Round))
        }
        valid.forEachIndexed { i, lvl ->
            val y = yAt(i)
            drawCircle(color = Color(0xFFFB7185), radius = 6f, center = Offset(xAt(lvl.tempC!!), y))
        }
    }
}
