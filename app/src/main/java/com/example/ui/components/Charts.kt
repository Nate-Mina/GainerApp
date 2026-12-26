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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.example.data.local.WeightLogEntity
import com.example.ui.theme.FloorGainTokens
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

@Composable
fun WeightTrendChart(
    logs: List<WeightLogEntity>,
    startWeightLbs: Double,
    goalWeightLbs: Double,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val ext = FloorGainTokens.colors
    val bgColor = MaterialTheme.colorScheme.background
    val recent = logs.takeLast(14)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            val padL = 42.dp.toPx()
            val padR = 14.dp.toPx()
            val padT = 16.dp.toPx()
            val padB = 24.dp.toPx()
            val innerW = (size.width - padL - padR).coerceAtLeast(1f)
            val innerH = (size.height - padT - padB).coerceAtLeast(1f)

            val allVals = (recent.map { it.weightLbs } + listOf(startWeightLbs, goalWeightLbs))
            val minVal = floor((allVals.minOrNull() ?: 110.0) - 3.0)
            val maxVal = ceil((allVals.maxOrNull() ?: 160.0) + 3.0)
            val span = max(1.0, maxVal - minVal)

            fun xFor(i: Int): Float = if (recent.size <= 1) padL + innerW / 2f
            else padL + (i.toFloat() / (recent.size - 1)) * innerW

            fun yFor(v: Double): Float = padT + innerH - (((v - minVal) / span).toFloat() * innerH)

            val textPaint = android.graphics.Paint().apply {
                isAntiAlias = true
                textSize = 10.dp.toPx()
                color = android.graphics.Color.argb(200, 148, 163, 184)
                textAlign = android.graphics.Paint.Align.RIGHT
            }
            val goalPaint = android.graphics.Paint(textPaint).apply {
                color = android.graphics.Color.argb(255, 56, 189, 248)
            }

            // Grid subtle line at midpoint
            val midVal = (minVal + maxVal) / 2.0
            drawLine(
                color = ext.border,
                start = Offset(padL, yFor(midVal)),
                end = Offset(size.width - padR, yFor(midVal)),
                strokeWidth = 1.dp.toPx()
            )

            // Goal reference dashed line
            val goalY = yFor(goalWeightLbs)
            drawLine(
                color = ext.sky.copy(alpha = 0.7f),
                start = Offset(padL, goalY),
                end = Offset(size.width - padR, goalY),
                strokeWidth = 1.4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            )
            drawContext.canvas.nativeCanvas.drawText(
                "%.0f".format(goalWeightLbs),
                padL - 6.dp.toPx(),
                goalY + 3.5.dp.toPx(),
                goalPaint
            )

            // Start reference dashed line
            val startY = yFor(startWeightLbs)
            drawLine(
                color = ext.textDim.copy(alpha = 0.5f),
                start = Offset(padL, startY),
                end = Offset(size.width - padR, startY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            )
            drawContext.canvas.nativeCanvas.drawText(
                "%.0f".format(startWeightLbs),
                padL - 6.dp.toPx(),
                startY + 3.5.dp.toPx(),
                textPaint
            )

            if (recent.isNotEmpty()) {
                val linePath = Path()
                val fillPath = Path()
                recent.forEachIndexed { idx, entry ->
                    val px = xFor(idx)
                    val py = yFor(entry.weightLbs)
                    if (idx == 0) {
                        linePath.moveTo(px, py)
                        fillPath.moveTo(px, padT + innerH)
                        fillPath.lineTo(px, py)
                    } else {
                        linePath.lineTo(px, py)
                        fillPath.lineTo(px, py)
                    }
                }
                if (recent.size > 1) {
                    fillPath.lineTo(xFor(recent.lastIndex), padT + innerH)
                    fillPath.close()
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(accentColor.copy(alpha = 0.25f), Color.Transparent),
                            startY = padT,
                            endY = padT + innerH
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = accentColor,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Moving trend line when >= 3 points
                if (recent.size >= 3) {
                    val trendPath = Path()
                    recent.forEachIndexed { idx, _ ->
                        val windowStart = max(0, idx - 2)
                        val avg = recent.subList(windowStart, idx + 1).map { it.weightLbs }.average()
                        val px = xFor(idx)
                        val py = yFor(avg)
                        if (idx == 0) trendPath.moveTo(px, py) else trendPath.lineTo(px, py)
                    }
                    drawPath(
                        path = trendPath,
                        color = ext.amber.copy(alpha = 0.65f),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                        )
                    )
                }

                // Points
                recent.forEachIndexed { idx, entry ->
                    val center = Offset(xFor(idx), yFor(entry.weightLbs))
                    val r = if (idx == recent.lastIndex) 5.5.dp.toPx() else 3.8.dp.toPx()
                    drawCircle(color = bgColor, radius = r + 1.8.dp.toPx(), center = center)
                    drawCircle(color = accentColor, radius = r, center = center)
                }

                // Date axis labels
                val datePaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textSize = 9.5.dp.toPx()
                    color = android.graphics.Color.argb(180, 100, 116, 139)
                    textAlign = android.graphics.Paint.Align.LEFT
                }
                drawContext.canvas.nativeCanvas.drawText(
                    recent.first().dateIso.takeLast(5),
                    padL,
                    size.height - 4.dp.toPx(),
                    datePaint
                )
                if (recent.size > 1) {
                    datePaint.textAlign = android.graphics.Paint.Align.RIGHT
                    drawContext.canvas.nativeCanvas.drawText(
                        recent.last().dateIso.takeLast(5),
                        size.width - padR,
                        size.height - 4.dp.toPx(),
                        datePaint
                    )
                }
            }
        }
    }
}

@Composable
fun BodyCompSplitBar(
    leanMassLbs: Double,
    fatMassLbs: Double,
    bodyFatPct: Double,
    modifier: Modifier = Modifier
) {
    val ext = FloorGainTokens.colors
    val total = max(1.0, leanMassLbs + fatMassLbs)
    val leanFrac = (leanMassLbs / total).toFloat().coerceIn(0.05f, 0.95f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(CircleShape)
                .background(ext.track),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(leanFrac)
                    .height(14.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Box(
                modifier = Modifier
                    .weight(1f - leanFrac)
                    .height(14.dp)
                    .background(ext.amber)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                Text(
                    "Lean %.1f lbs".format(leanMassLbs),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(ext.amber))
                Text(
                    "Fat %.1f lbs (%.1f%%)".format(fatMassLbs, bodyFatPct),
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted
                )
            }
        }
    }
}
