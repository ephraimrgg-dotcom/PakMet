package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.WeatherVisualType
import kotlin.math.cos
import kotlin.math.sin

/**
 * Consistent custom-drawn meteorological icons with subtle living animation.
 */
@Composable
fun WeatherConditionIcon(
    type: WeatherVisualType,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    animated: Boolean = true,
    description: String = "Weather condition icon"
) {
    val transition = rememberInfiniteTransition(label = "wx_icon")
    val pulse by if (animated) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse),
            label = "wx_pulse"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0.5f) }
    }
    val rotation by if (animated) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Restart),
            label = "wx_rot"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = description }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        when (type) {
            WeatherVisualType.CLEAR_DAY -> drawSun(cx, cy, w * 0.24f, rotation, pulse)
            WeatherVisualType.CLEAR_NIGHT -> drawMoon(cx, cy, w * 0.28f, pulse)
            WeatherVisualType.PARTLY_CLOUDY_DAY -> {
                drawSun(cx + w * 0.14f, cy - h * 0.14f, w * 0.18f, rotation, pulse)
                drawCloud(cx - w * 0.06f, cy + h * 0.08f, w * 0.68f, bright = true)
            }
            WeatherVisualType.PARTLY_CLOUDY_NIGHT -> {
                drawMoon(cx + w * 0.16f, cy - h * 0.14f, w * 0.19f, pulse)
                drawCloud(cx - w * 0.06f, cy + h * 0.08f, w * 0.68f, bright = false)
            }
            WeatherVisualType.CLOUDY -> {
                drawCloud(cx + w * 0.10f, cy - h * 0.08f, w * 0.56f, bright = false, alpha = 0.65f)
                drawCloud(cx - w * 0.05f, cy + h * 0.08f, w * 0.72f, bright = true)
            }
            WeatherVisualType.OVERCAST -> {
                drawCloud(cx + w * 0.08f, cy - h * 0.06f, w * 0.62f, bright = false, alpha = 0.85f)
                drawCloud(cx - w * 0.04f, cy + h * 0.10f, w * 0.74f, bright = false, alpha = 0.96f)
            }
            WeatherVisualType.RAIN -> {
                drawCloud(cx, cy - h * 0.08f, w * 0.72f, bright = false)
                drawRainDrops(cx, cy + h * 0.22f, w * 0.48f, heavy = false, phase = pulse)
            }
            WeatherVisualType.HEAVY_RAIN -> {
                drawCloud(cx, cy - h * 0.10f, w * 0.74f, bright = false, storm = true)
                drawRainDrops(cx, cy + h * 0.22f, w * 0.52f, heavy = true, phase = pulse)
            }
            WeatherVisualType.THUNDERSTORM -> {
                drawCloud(cx, cy - h * 0.12f, w * 0.76f, bright = false, storm = true)
                drawLightning(cx, cy + h * 0.14f, w * 0.24f, glow = if (pulse > 0.75f) 1f else 0.7f)
                drawRainDrops(cx, cy + h * 0.24f, w * 0.50f, heavy = false, phase = pulse)
            }
            WeatherVisualType.SNOW -> {
                drawCloud(cx, cy - h * 0.08f, w * 0.72f, bright = true)
                drawSnowflakes(cx, cy + h * 0.24f, w * 0.48f, phase = pulse)
            }
            WeatherVisualType.FOG -> drawFogLines(cx, cy, w * 0.76f, pulse)
            WeatherVisualType.HAZE -> {
                drawSun(cx, cy - h * 0.08f, w * 0.20f, rotation, pulse, alpha = 0.75f)
                drawFogLines(cx, cy + h * 0.12f, w * 0.76f, pulse, tint = Color(0xFFFDE68A))
            }
            WeatherVisualType.WINDY -> drawWindStreamlines(cx, cy, w * 0.76f, pulse)
        }
    }
}

private fun DrawScope.drawSun(cx: Float, cy: Float, r: Float, rotation: Float, pulse: Float, alpha: Float = 1f) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x66FBBF24), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * (2.05f + pulse * 0.15f)
        ),
        radius = r * 2.15f,
        center = Offset(cx, cy)
    )
    rotate(degrees = rotation, pivot = Offset(cx, cy)) {
        for (i in 0 until 8) {
            val angle = Math.toRadians((i * 45).toDouble())
            val start = Offset(
                cx + (r * 1.28f * cos(angle)).toFloat(),
                cy + (r * 1.28f * sin(angle)).toFloat()
            )
            val end = Offset(
                cx + (r * 1.66f * cos(angle)).toFloat(),
                cy + (r * 1.66f * sin(angle)).toFloat()
            )
            drawLine(
                color = Color(0xFFFBBF24).copy(alpha = 0.9f * alpha),
                start = start,
                end = end,
                strokeWidth = r * 0.19f,
                cap = StrokeCap.Round
            )
        }
    }
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFDE68A).copy(alpha = alpha), Color(0xFFF59E0B).copy(alpha = alpha)),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        ),
        radius = r,
        center = Offset(cx, cy)
    )
}

private fun DrawScope.drawMoon(cx: Float, cy: Float, r: Float, pulse: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x447DD3FC), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * (1.9f + pulse * 0.1f)
        ),
        radius = r * 2.0f,
        center = Offset(cx, cy)
    )
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFE0F2FE), Color(0xFF7DD3FC)),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        ),
        radius = r,
        center = Offset(cx, cy)
    )
    // Bite for crescent
    drawCircle(
        color = Color(0xFF0A1628),
        radius = r * 0.80f,
        center = Offset(cx + r * 0.36f, cy - r * 0.24f)
    )
}

private fun DrawScope.drawCloud(
    cx: Float,
    cy: Float,
    width: Float,
    bright: Boolean,
    storm: Boolean = false,
    alpha: Float = 1f
) {
    val top = when {
        storm -> Color(0xFF64748B)
        bright -> Color(0xFFF1F5F9)
        else -> Color(0xFFCBD5E1)
    }.copy(alpha = alpha)
    val bottom = when {
        storm -> Color(0xFF334155)
        bright -> Color(0xFF94A3B8)
        else -> Color(0xFF64748B)
    }.copy(alpha = alpha)

    val h = width * 0.42f
    val brush = Brush.verticalGradient(listOf(top, bottom), startY = cy - h * 0.6f, endY = cy + h * 0.5f)
    drawCircle(brush = brush, radius = width * 0.22f, center = Offset(cx - width * 0.22f, cy + h * 0.02f))
    drawCircle(brush = brush, radius = width * 0.28f, center = Offset(cx - width * 0.02f, cy - h * 0.22f))
    drawCircle(brush = brush, radius = width * 0.20f, center = Offset(cx + width * 0.22f, cy + h * 0.04f))
    drawRoundRect(
        brush = brush,
        topLeft = Offset(cx - width * 0.42f, cy - h * 0.06f),
        size = Size(width * 0.84f, h * 0.56f),
        cornerRadius = CornerRadius(h * 0.28f, h * 0.28f)
    )
}

private fun DrawScope.drawRainDrops(cx: Float, topY: Float, span: Float, heavy: Boolean, phase: Float) {
    val count = if (heavy) 5 else 3
    val dropColor = if (heavy) Color(0xFF38BDF8) else Color(0xFF7DD3FC)
    for (i in 0 until count) {
        val x = cx - span / 2f + span * (i.toFloat() / (count - 1).coerceAtLeast(1))
        val offset = ((phase + i * 0.31f) % 1f) * span * 0.22f
        drawLine(
            color = dropColor.copy(alpha = 0.9f),
            start = Offset(x, topY + offset),
            end = Offset(x - span * 0.08f, topY + offset + span * 0.26f),
            strokeWidth = if (heavy) span * 0.09f else span * 0.08f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawLightning(cx: Float, topY: Float, size: Float, glow: Float) {
    val path = Path().apply {
        moveTo(cx + size * 0.1f, topY)
        lineTo(cx - size * 0.28f, topY + size * 0.65f)
        lineTo(cx + size * 0.04f, topY + size * 0.65f)
        lineTo(cx - size * 0.18f, topY + size * 1.35f)
        lineTo(cx + size * 0.38f, topY + size * 0.48f)
        lineTo(cx + size * 0.06f, topY + size * 0.48f)
        close()
    }
    drawPath(path, color = Color(0xFFFBBF24).copy(alpha = glow))
}

private fun DrawScope.drawSnowflakes(cx: Float, topY: Float, span: Float, phase: Float) {
    for (i in 0 until 4) {
        val x = cx - span / 2f + span * (i / 3f)
        val y = topY + ((phase + i * 0.27f) % 1f) * span * 0.28f
        drawCircle(
            color = Color(0xFFE0F2FE).copy(alpha = 0.95f),
            radius = span * 0.075f,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawFogLines(
    cx: Float,
    cy: Float,
    width: Float,
    pulse: Float,
    tint: Color = Color(0xFF94A3B8)
) {
    val shift = (pulse - 0.5f) * width * 0.08f
    for (i in -1..1) {
        val y = cy + i * width * 0.18f
        val lineW = if (i == 0) width else width * 0.78f
        drawLine(
            color = tint.copy(alpha = 0.65f + (1 - kotlin.math.abs(i)) * 0.25f),
            start = Offset(cx - lineW / 2f + (if (i == 0) -shift else shift), y),
            end = Offset(cx + lineW / 2f + (if (i == 0) -shift else shift), y),
            strokeWidth = width * 0.09f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawWindStreamlines(cx: Float, cy: Float, width: Float, pulse: Float) {
    val c = Color(0xFF7DD3FC)
    val shift = (pulse - 0.5f) * width * 0.06f
    val path1 = Path().apply {
        moveTo(cx - width * 0.45f + shift, cy - width * 0.14f)
        lineTo(cx + width * 0.24f + shift, cy - width * 0.14f)
        cubicTo(
            cx + width * 0.44f + shift, cy - width * 0.14f,
            cx + width * 0.44f + shift, cy - width * 0.36f,
            cx + width * 0.26f + shift, cy - width * 0.36f
        )
    }
    val path2 = Path().apply {
        moveTo(cx - width * 0.38f - shift, cy + width * 0.08f)
        lineTo(cx + width * 0.32f - shift, cy + width * 0.08f)
        cubicTo(
            cx + width * 0.48f - shift, cy + width * 0.08f,
            cx + width * 0.48f - shift, cy + width * 0.28f,
            cx + width * 0.30f - shift, cy + width * 0.28f
        )
    }
    drawPath(path1, color = c, style = androidx.compose.ui.graphics.drawscope.Stroke(width * 0.08f, cap = StrokeCap.Round))
    drawPath(path2, color = c.copy(alpha = 0.78f), style = androidx.compose.ui.graphics.drawscope.Stroke(width * 0.08f, cap = StrokeCap.Round))
}
