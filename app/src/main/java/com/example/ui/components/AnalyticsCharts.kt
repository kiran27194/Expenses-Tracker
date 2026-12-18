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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountBalanceTrends
import com.example.data.model.CategoryReportRow
import com.example.data.model.DailyFlowBar
import com.example.data.model.MonthlyTrendPoint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.Formatters

@Composable
fun ChartLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SixMonthIncomeExpenseChart(
    points: List<MonthlyTrendPoint>,
    currencySymbol: String,
    inwardColor: Color,
    outwardColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    val maxVal = remember(points) {
        points.maxOfOrNull { maxOf(it.inward, it.outward) }?.coerceAtLeast(1.0) ?: 1.0
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Peak: ${Formatters.formatCompactAmount(maxVal, currencySymbol)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Mid: ${Formatters.formatCompactAmount(maxVal / 2.0, currencySymbol)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(165.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val w = size.width
            val h = size.height

            drawLine(color = gridColor, start = Offset(0f, h), end = Offset(w, h), strokeWidth = 2f)
            drawLine(
                color = gridColor.copy(alpha = 0.55f),
                start = Offset(0f, h * 0.5f),
                end = Offset(w, h * 0.5f),
                strokeWidth = 1f
            )
            drawLine(
                color = gridColor.copy(alpha = 0.35f),
                start = Offset(0f, h * 0.1f),
                end = Offset(w, h * 0.1f),
                strokeWidth = 1f
            )

            val groupWidth = w / points.size.toFloat()
            val barWidth = (groupWidth * 0.28f).coerceIn(8f, 28f)
            val gap = (barWidth * 0.22f).coerceAtLeast(3f)
            val radius = CornerRadius(6f, 6f)

            points.forEachIndexed { idx, pt ->
                val centerX = idx * groupWidth + groupWidth / 2f
                val inX = centerX - barWidth - gap / 2f
                val outX = centerX + gap / 2f

                if (pt.inward > 0.0) {
                    val barH = ((pt.inward / maxVal) * (h * 0.9f)).toFloat().coerceAtLeast(6f)
                    drawRoundRect(
                        color = inwardColor,
                        topLeft = Offset(inX, h - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = radius
                    )
                }
                if (pt.outward > 0.0) {
                    val barH = ((pt.outward / maxVal) * (h * 0.9f)).toFloat().coerceAtLeast(6f)
                    drawRoundRect(
                        color = outwardColor,
                        topLeft = Offset(outX, h - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = radius
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun DailyCashflowBarChart(
    bars: List<DailyFlowBar>,
    currencySymbol: String,
    inwardColor: Color,
    outwardColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    val maxVal = remember(bars) {
        bars.maxOfOrNull { maxOf(it.inward, it.outward) }?.coerceAtLeast(1.0) ?: 1.0
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Peak day: ${Formatters.formatCompactAmount(maxVal, currencySymbol)}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(165.dp)
        ) {
            if (bars.isEmpty()) return@Canvas
            val w = size.width
            val h = size.height

            drawLine(color = gridColor, start = Offset(0f, h), end = Offset(w, h), strokeWidth = 2f)
            drawLine(
                color = gridColor.copy(alpha = 0.5f),
                start = Offset(0f, h * 0.5f),
                end = Offset(w, h * 0.5f),
                strokeWidth = 1f
            )

            val groupWidth = w / bars.size.toFloat()
            val barWidth = (groupWidth * 0.36f).coerceAtLeast(2f)
            val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

            bars.forEachIndexed { idx, bar ->
                val xStart = idx * groupWidth + (groupWidth - barWidth * 2f) / 2f
                if (bar.inward > 0.0) {
                    val barHeight = ((bar.inward / maxVal) * (h * 0.92f)).toFloat().coerceAtLeast(4f)
                    drawRoundRect(
                        color = inwardColor,
                        topLeft = Offset(xStart, h - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = radius
                    )
                }
                if (bar.outward > 0.0) {
                    val barHeight = ((bar.outward / maxVal) * (h * 0.92f)).toFloat().coerceAtLeast(4f)
                    drawRoundRect(
                        color = outwardColor,
                        topLeft = Offset(xStart + barWidth + 1.5f, h - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = radius
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Day 1", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Day ${bars.size / 2}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Day ${bars.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun CategoryDonutChart(
    rows: List<CategoryReportRow>,
    totalAmount: Double,
    currencySymbol: String,
    centerLabel: String,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(168.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(160.dp)) {
            val strokePx = 24.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx)
            )

            if (totalAmount > 0.0 && rows.isNotEmpty()) {
                var startAngle = -90f
                val gapDegrees = if (rows.size > 1) 2.5f else 0f
                rows.forEach { row ->
                    val rawSweep = (row.shareFraction.coerceIn(0f, 1f) * 360f)
                    val sweep = (rawSweep - gapDegrees).coerceAtLeast(1.5f)
                    drawArc(
                        color = parseHexColor(row.colorHex),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )
                    startAngle += rawSweep
                }
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = Formatters.formatCompactAmount(totalAmount, currencySymbol),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AccountBalanceTrendLineChart(
    trends: AccountBalanceTrends,
    currencySymbol: String,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    val allPoints = remember(trends) { trends.series.flatMap { it.points } }
    val rawMin = allPoints.minOrNull() ?: 0.0
    val rawMax = allPoints.maxOrNull() ?: 0.0
    val span = (rawMax - rawMin).let { if (it < 1.0) maxOf(kotlin.math.abs(rawMax) * 0.2, 100.0) else it }
    val minVal = rawMin - span * 0.1
    val maxVal = rawMax + span * 0.1
    val valueRange = (maxVal - minVal).coerceAtLeast(1.0)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "High: ${Formatters.formatCompactAmount(rawMax, currencySymbol)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Low: ${Formatters.formatCompactAmount(rawMin, currencySymbol)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            if (trends.series.isEmpty()) return@Canvas
            val w = size.width
            val h = size.height
            val padTop = 10f
            val padBottom = 10f
            val usableH = (h - padTop - padBottom).coerceAtLeast(1f)

            fun yFor(value: Double): Float {
                val frac = ((value - minVal) / valueRange).toFloat().coerceIn(0f, 1f)
                return padTop + usableH * (1f - frac)
            }

            // Grid lines (top, mid, bottom)
            drawLine(color = gridColor.copy(alpha = 0.4f), start = Offset(0f, padTop), end = Offset(w, padTop), strokeWidth = 1f)
            drawLine(color = gridColor.copy(alpha = 0.5f), start = Offset(0f, padTop + usableH * 0.5f), end = Offset(w, padTop + usableH * 0.5f), strokeWidth = 1f)
            drawLine(color = gridColor, start = Offset(0f, padTop + usableH), end = Offset(w, padTop + usableH), strokeWidth = 1.5f)

            // Zero baseline if within range
            if (minVal < 0.0 && maxVal > 0.0) {
                val zeroY = yFor(0.0)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, zeroY),
                    end = Offset(w, zeroY),
                    strokeWidth = 2f
                )
            }

            trends.series.forEach { series ->
                val pts = series.points
                if (pts.isEmpty()) return@forEach
                val lineColor = parseHexColor(series.colorHex)
                val stepX = if (pts.size > 1) w / (pts.size - 1).toFloat() else 0f
                val path = Path()

                pts.forEachIndexed { idx, value ->
                    val x = if (pts.size > 1) idx * stepX else w / 2f
                    val y = yFor(value)
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }

                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val drawAllDots = pts.size <= 10
                pts.forEachIndexed { idx, value ->
                    if (drawAllDots || idx == 0 || idx == pts.lastIndex) {
                        val x = if (pts.size > 1) idx * stepX else w / 2f
                        val y = yFor(value)
                        drawCircle(color = lineColor, radius = 7f, center = Offset(x, y))
                        drawCircle(color = Color.White, radius = 3.2f, center = Offset(x, y))
                    }
                }
            }
        }

        if (trends.xLabels.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                trends.xLabels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        // Account Series Legend with Start -> End Balance
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            trends.series.forEach { series ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(series.colorHex))
                        )
                        Text(
                            text = series.accountName,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${Formatters.formatCompactAmount(series.startBalance, series.currencySymbol)} → ${Formatters.formatCompactAmount(series.endBalance, series.currencySymbol)}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
