package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.utils.Formatters

data class ChartPoint(
    val timestampMs: Long,
    val value: Double
)

@Composable
fun RealtimeLineChart(
    title: String,
    unit: String,
    points: List<ChartPoint>,
    lineColor: Color,
    valueFormatter: (Double) -> String,
    modifier: Modifier = Modifier,
    emptyMessage: String = "Menunggu sampel sensor perangkat..."
) {
    var zoomed by remember { mutableStateOf(false) }
    var selectedIndex by remember { mutableStateOf<Int?>(null) }

    val visiblePoints = remember(points, zoomed) {
        if (zoomed && points.size > 30) points.takeLast(30) else points
    }

    AxCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )
                val activePoint = selectedIndex?.let { visiblePoints.getOrNull(it) }
                    ?: visiblePoints.lastOrNull()
                if (activePoint != null) {
                    Text(
                        text = "${valueFormatter(activePoint.value)} $unit • ${Formatters.formatTime(activePoint.timestampMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = lineColor
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (visiblePoints.size >= 2) {
                    Surface(
                        color = lineColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (zoomed) "Zoom 30s" else "${visiblePoints.size} titik",
                            style = MaterialTheme.typography.labelSmall,
                            color = lineColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        zoomed = !zoomed
                        selectedIndex = null
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (zoomed) Icons.Rounded.ZoomOut else Icons.Rounded.ZoomIn,
                        contentDescription = if (zoomed) "Perkecil grafik" else "Perbesar grafik",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (visiblePoints.size < 2) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        RoundedCornerShape(12.dp)
                    )
            ) {
                Text(
                    text = emptyMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val minVal = remember(visiblePoints) { visiblePoints.minOf { it.value } }
            val maxVal = remember(visiblePoints) { visiblePoints.maxOf { it.value } }
            val range = (maxVal - minVal).let { if (it < 1e-4) 1.0 else it }
            val padMin = minVal - range * 0.12
            val padMax = maxVal + range * 0.12
            val span = (padMax - padMin).coerceAtLeast(1e-4)

            val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .pointerInput(visiblePoints) {
                        detectTapGestures { offset ->
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * (visiblePoints.size - 1))
                                .toInt()
                                .coerceIn(0, visiblePoints.lastIndex)
                            selectedIndex = idx
                        }
                    }
                    .pointerInput(visiblePoints) {
                        detectHorizontalDragGestures(
                            onDragEnd = { selectedIndex = null },
                            onDragCancel = { selectedIndex = null }
                        ) { change, _ ->
                            val idx = ((change.position.x / size.width.coerceAtLeast(1)) * (visiblePoints.size - 1))
                                .toInt()
                                .coerceIn(0, visiblePoints.lastIndex)
                            selectedIndex = idx
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val topPad = 10.dp.toPx()
                    val bottomPad = 10.dp.toPx()
                    val usableH = (h - topPad - bottomPad).coerceAtLeast(1f)

                    // 3 horizontal dashed grid lines
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    for (i in 0..2) {
                        val y = topPad + (usableH * i / 2f)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }

                    val linePath = Path()
                    val fillPath = Path()
                    val count = visiblePoints.size

                    visiblePoints.forEachIndexed { index, pt ->
                        val x = (index.toFloat() / (count - 1).coerceAtLeast(1)) * w
                        val normalized = ((pt.value - padMin) / span).toFloat().coerceIn(0f, 1f)
                        val y = topPad + usableH * (1f - normalized)

                        if (index == 0) {
                            linePath.moveTo(x, y)
                            fillPath.moveTo(x, h)
                            fillPath.lineTo(x, y)
                        } else {
                            linePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                        if (index == count - 1) {
                            fillPath.lineTo(x, h)
                            fillPath.close()
                        }
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = 0.24f),
                                lineColor.copy(alpha = 0.01f)
                            )
                        )
                    )

                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Highlight selected or latest point
                    val activeIdx = (selectedIndex ?: visiblePoints.lastIndex).coerceIn(0, visiblePoints.lastIndex)
                    val activePt = visiblePoints[activeIdx]
                    val ax = (activeIdx.toFloat() / (count - 1).coerceAtLeast(1)) * w
                    val ay = topPad + usableH * (1f - ((activePt.value - padMin) / span).toFloat().coerceIn(0f, 1f))

                    if (selectedIndex != null) {
                        drawLine(
                            color = lineColor.copy(alpha = 0.55f),
                            start = Offset(ax, 0f),
                            end = Offset(ax, h),
                            strokeWidth = 1.2.dp.toPx()
                        )
                    }

                    drawCircle(
                        color = lineColor,
                        radius = 4.5.dp.toPx(),
                        center = Offset(ax, ay)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.dp.toPx(),
                        center = Offset(ax, ay)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Min ${valueFormatter(minVal)} $unit",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = Formatters.formatShortTime(visiblePoints.first().timestampMs) +
                        " – " + Formatters.formatShortTime(visiblePoints.last().timestampMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Maks ${valueFormatter(maxVal)} $unit",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
