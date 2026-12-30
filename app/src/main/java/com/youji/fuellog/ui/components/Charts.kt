package com.youji.fuellog.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youji.fuellog.domain.MonthlyStat
import com.youji.fuellog.ui.Format
import com.youji.fuellog.ui.theme.YoujiTheme
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ConsumptionGauge(
    value: Double?,
    maxValue: Double,
    modifier: Modifier = Modifier
) {
    val colors = YoujiTheme.colors
    val density = LocalDensity.current
    val target = if (value == null) 0f else (value.coerceIn(0.0, maxValue) / maxValue).toFloat()
    val animated by animateFloatAsState(targetValue = target, animationSpec = tween(800), label = "gauge")

    Canvas(modifier.fillMaxWidth().height(118.dp)) {
        val w = size.width
        val h = size.height
        val centerX = w / 2f
        val centerY = h * 0.98f
        val radius = w * 0.30f
        val stroke = 6.dp.toPx()
        val startAngle = 195f
        val sweep = 150f
        val rect = Size(radius * 2f, radius * 2f)
        val topLeft = Offset(centerX - radius, centerY - radius)

        drawArc(
            color = colors.line,
            startAngle = startAngle,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = rect,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        if (value != null && animated > 0f) {
            drawArc(
                color = colors.accent,
                startAngle = startAngle,
                sweepAngle = sweep * animated,
                useCenter = false,
                topLeft = topLeft,
                size = rect,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }

        for (i in 0..15) {
            val angle = Math.toRadians((startAngle + sweep * i / 15f).toDouble())
            val major = i % 5 == 0
            val r1 = radius - stroke * 1.2f
            val r2 = radius - (if (major) stroke * 2.7f else stroke * 2f)
            drawLine(
                color = colors.lineStrong.copy(alpha = if (major) 1f else 0.55f),
                start = Offset(centerX + r1 * cos(angle).toFloat(), centerY + r1 * sin(angle).toFloat()),
                end = Offset(centerX + r2 * cos(angle).toFloat(), centerY + r2 * sin(angle).toFloat()),
                strokeWidth = if (major) 1.4.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        if (value != null) {
            val angle = Math.toRadians((startAngle + sweep * animated).toDouble())
            val knob = Offset(
                centerX + radius * cos(angle).toFloat(),
                centerY + radius * sin(angle).toFloat()
            )
            drawCircle(colors.accentSoft, radius = 9.dp.toPx(), center = knob)
            drawCircle(colors.surface, radius = 4.6.dp.toPx(), center = knob)
            drawCircle(colors.accent, radius = 4.6.dp.toPx(), center = knob, style = Stroke(2.2.dp.toPx()))
        }

        val textSize = with(density) { 10.sp.toPx() }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.muted.toArgb()
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
        }
        drawContext.canvas.nativeCanvas.drawText(
            "0", centerX - radius * 0.86f, centerY - radius * 0.08f, labelPaint
        )
        drawContext.canvas.nativeCanvas.drawText(
            Format.number(maxValue, 0, 0), centerX + radius * 0.86f, centerY - radius * 0.08f, labelPaint
        )
    }
}

private fun metricValue(stat: MonthlyStat, metric: String): Double? = when (metric) {
    "fuel" -> stat.fuelConsumption
    "ev" -> stat.evConsumption
    else -> stat.cost
}

private fun niceMax(value: Double): Double {
    if (value <= 0.0) return 1.0
    val exponent = floor(log10(value))
    val fraction = value / 10.0.pow(exponent)
    val nice = when {
        fraction <= 1.0 -> 1.0
        fraction <= 2.0 -> 2.0
        fraction <= 2.5 -> 2.5
        fraction <= 5.0 -> 5.0
        else -> 10.0
    }
    return nice * 10.0.pow(exponent)
}

private fun compactNumber(value: Double): String = when {
    value >= 10000 -> String.format("%.1f万", value / 10000).replace(".0万", "万")
    value >= 1000 -> String.format("%.1fk", value / 1000).replace(".0k", "k")
    else -> Format.number(value, 0, if (value < 10) 1 else 0)
}

@Composable
fun TrendChart(
    monthly: List<MonthlyStat>,
    metric: String,
    modifier: Modifier = Modifier
) {
    val colors = YoujiTheme.colors
    val density = LocalDensity.current

    Canvas(modifier.fillMaxWidth().height(196.dp)) {
        val left = 34.dp.toPx()
        val right = 12.dp.toPx()
        val top = 24.dp.toPx()
        val bottom = 28.dp.toPx()
        val plotWidth = size.width - left - right
        val plotHeight = size.height - top - bottom
        val baseline = size.height - bottom

        val values = monthly.map { metricValue(it, metric) }
        val numeric = values.filterNotNull().filter { it > 0.0 }
        val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.muted.toArgb()
            textSize = with(density) { 9.5.sp.toPx() }
        }
        val strongPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.ink.toArgb()
            textSize = with(density) { 10.sp.toPx() }
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        if (numeric.isEmpty() || monthly.isEmpty()) {
            axisPaint.textAlign = Paint.Align.CENTER
            drawContext.canvas.nativeCanvas.drawText(
                if (metric == "cost") "暂无费用数据" else "再记一次补能即可生成趋势",
                size.width / 2f,
                size.height / 2f,
                axisPaint
            )
            return@Canvas
        }

        if (metric == "cost") {
            val maxValue = niceMax(numeric.max() * 1.18)
            for (i in 0..2) {
                val value = maxValue * (1.0 - i / 2.0)
                val y = top + (maxValue - value) / maxValue * plotHeight
                drawLine(
                    color = colors.line,
                    start = Offset(left, y.toFloat()),
                    end = Offset(size.width - right, y.toFloat()),
                    strokeWidth = 1.dp.toPx()
                )
                axisPaint.textAlign = Paint.Align.RIGHT
                drawContext.canvas.nativeCanvas.drawText(
                    compactNumber(value), left - 6.dp.toPx(), y.toFloat() + 3.dp.toPx(), axisPaint
                )
            }
            val band = plotWidth / monthly.size
            val barWidth = min(34.dp.toPx(), band * 0.48f)
            monthly.forEachIndexed { index, item ->
                val isLast = index == monthly.lastIndex
                val x = left + index * band + (band - barWidth) / 2f
                val height = if (item.cost > 0.0) max(3.dp.toPx(), (item.cost / maxValue * plotHeight).toFloat()) else 0f
                val y = baseline - height
                if (height > 0f) {
                    drawRoundRect(
                        color = if (isLast) colors.accent else colors.accent.copy(alpha = 0.18f),
                        topLeft = Offset(x, y),
                        size = Size(barWidth, height),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    )
                }
                drawContext.canvas.nativeCanvas.drawText(
                    item.label,
                    x + barWidth / 2f,
                    size.height - 8.dp.toPx(),
                    if (isLast) strongPaint else axisPaint.apply { textAlign = Paint.Align.CENTER }
                )
                if (isLast && item.cost > 0.0) {
                    strongPaint.textAlign = Paint.Align.CENTER
                    drawContext.canvas.nativeCanvas.drawText(
                        if (item.cost >= 1000) String.format("%.1fk", item.cost / 1000) else Format.number(item.cost, 0, 0),
                        x + barWidth / 2f,
                        max(top * 0.55f, y - 7.dp.toPx()),
                        strongPaint
                    )
                }
            }
        } else {
            val rawMin = numeric.min()
            val rawMax = numeric.max()
            var domainMin = floor((rawMin - 0.3) * 2.0) / 2.0
            var domainMax = ceil((rawMax + 0.3) * 2.0) / 2.0
            if (domainMax - domainMin < 1.0) domainMax = domainMin + 1.0
            if (domainMin < 0.0) domainMin = 0.0

            fun yFor(value: Double): Float =
                top + ((domainMax - value) / (domainMax - domainMin) * plotHeight).toFloat()

            for (i in 0..2) {
                val value = domainMin + (domainMax - domainMin) * (1.0 - i / 2.0)
                val y = yFor(value)
                drawLine(
                    color = colors.line,
                    start = Offset(left, y),
                    end = Offset(size.width - right, y),
                    strokeWidth = 1.dp.toPx()
                )
                axisPaint.textAlign = Paint.Align.RIGHT
                drawContext.canvas.nativeCanvas.drawText(
                    String.format("%.1f", value), left - 6.dp.toPx(), y + 3.dp.toPx(), axisPaint
                )
            }

            val points = monthly.mapIndexedNotNull { index, item ->
                val value = metricValue(item, metric)
                if (value == null || value <= 0.0) null
                else {
                    val x = if (monthly.size == 1) left + plotWidth / 2f
                    else left + index.toFloat() / (monthly.size - 1) * plotWidth
                    Triple(index, x, yFor(value))
                }
            }

            if (points.isNotEmpty()) {
                val fillPath = Path().apply {
                    moveTo(points.first().second, baseline)
                    points.forEach { (_, x, y) -> lineTo(x, y) }
                    lineTo(points.last().second, baseline)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(colors.accent.copy(alpha = 0.18f), Color.Transparent),
                        startY = top,
                        endY = baseline
                    )
                )
                if (points.size > 1) {
                    val linePath = Path().apply {
                        moveTo(points.first().second, points.first().third)
                        for (i in 1 until points.size) {
                            val prev = points[i - 1]
                            val curr = points[i]
                            val midX = (prev.second + curr.second) / 2f
                            cubicTo(midX, prev.third, midX, curr.third, curr.second, curr.third)
                        }
                    }
                    drawPath(
                        path = linePath,
                        color = colors.accent,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                points.forEachIndexed { idx, point ->
                    val isLast = idx == points.lastIndex
                    drawCircle(
                        color = if (isLast) colors.accent else colors.surface,
                        radius = if (isLast) 5.4.dp.toPx() else 4.dp.toPx(),
                        center = Offset(point.second, point.third)
                    )
                    drawCircle(
                        color = colors.accent,
                        radius = if (isLast) 5.4.dp.toPx() else 4.dp.toPx(),
                        center = Offset(point.second, point.third),
                        style = Stroke(2.2.dp.toPx())
                    )
                }
                val last = points.last()
                val lastValue = metricValue(monthly[last.component1()], metric) ?: 0.0
                val text = String.format("%.2f", lastValue)
                strongPaint.textAlign = Paint.Align.RIGHT
                drawContext.canvas.nativeCanvas.drawText(
                    text, size.width - right, max(top * 0.55f, last.third - 11.dp.toPx()), strongPaint
                )
            }

            monthly.forEachIndexed { index, item ->
                val x = if (monthly.size == 1) left + plotWidth / 2f
                else left + index.toFloat() / (monthly.size - 1) * plotWidth
                val paint = if (index == monthly.lastIndex) strongPaint else axisPaint
                paint.textAlign = Paint.Align.CENTER
                drawContext.canvas.nativeCanvas.drawText(
                    item.label, x, size.height - 8.dp.toPx(), paint
                )
            }
        }
    }
}
