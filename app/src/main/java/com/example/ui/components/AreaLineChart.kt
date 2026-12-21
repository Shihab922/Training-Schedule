package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppTheme
import com.example.ui.theme.IbmPlexMono
import com.example.viewmodel.ChartPoint
import com.example.viewmodel.formatKg
import kotlin.math.max

@Composable
fun AreaLineChart(
    title: String,
    points: List<ChartPoint>,
    unit: String,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    if (points.isEmpty()) {
        Text(
            text = "No entries logged yet. Tick off sets in Workout to track progress.",
            fontSize = 12.sp,
            color = tokens.muted,
            modifier = modifier.padding(top = 6.dp)
        )
        return
    }

    val rawMin = points.minOf { it.value }
    val rawMax = points.maxOf { it.value }
    val dispMin = rawMin
    val dispMax = rawMax
    val plotMin = if (rawMax == rawMin) max(0.0, rawMin - 2.0) else rawMin
    val plotMax = if (rawMax == rawMin) rawMax + 2.0 else rawMax
    val rangeText = if (dispMin == dispMax) {
        "${formatKg(dispMax)} $unit"
    } else {
        "${formatKg(dispMin)}–${formatKg(dispMax)} $unit"
    }

    val accentColor = tokens.accent
    val surfaceColor = tokens.surface
    val mutedArgb = tokens.muted.toArgb()

    Surface(
        color = tokens.bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, tokens.line),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.muted,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = rangeText,
                    fontFamily = IbmPlexMono,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accent
                )
            }

            Spacer(Modifier.height(6.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                val padX = 18.dp.toPx()
                val padTop = 10.dp.toPx()
                val padBottom = 20.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                val baseY = size.height - padBottom

                val coords = points.mapIndexed { idx, pt ->
                    val x = if (points.size == 1) {
                        size.width / 2f
                    } else {
                        padX + (idx.toFloat() / (points.size - 1)) * usableW
                    }
                    val normY = ((pt.value - plotMin) / (plotMax - plotMin)).toFloat()
                    val y = baseY - normY * usableH
                    Offset(x, y)
                }

                if (coords.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) {
                            lineTo(coords[i].x, coords[i].y)
                        }
                    }
                    val areaPath = Path().apply {
                        moveTo(coords.first().x, baseY)
                        for (pt in coords) {
                            lineTo(pt.x, pt.y)
                        }
                        lineTo(coords.last().x, baseY)
                        close()
                    }
                    drawPath(
                        path = areaPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.35f),
                                accentColor.copy(alpha = 0f)
                            ),
                            startY = padTop,
                            endY = baseY
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = accentColor,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                val labelPaint = Paint().apply {
                    isAntiAlias = true
                    color = mutedArgb
                    textSize = 9.5.sp.toPx()
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }

                val step = when {
                    points.size <= 5 -> 1
                    points.size <= 8 -> 2
                    else -> 3
                }

                coords.forEachIndexed { idx, c ->
                    drawCircle(color = accentColor, radius = 5.5.dp.toPx(), center = c)
                    drawCircle(color = surfaceColor, radius = 3.2.dp.toPx(), center = c)
                    val shouldLabel = idx == 0 || idx == coords.lastIndex || idx % step == 0
                    if (shouldLabel && points[idx].label.isNotBlank()) {
                        drawContext.canvas.nativeCanvas.drawText(
                            points[idx].label,
                            c.x,
                            size.height - 2.dp.toPx(),
                            labelPaint
                        )
                    }
                }
            }
        }
    }
}
