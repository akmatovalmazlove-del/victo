package com.stepflow.pedometer.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.unit.sp
import com.stepflow.pedometer.domain.StepCalculator
import com.stepflow.pedometer.ui.theme.LocalStepFlowColors
import com.stepflow.pedometer.ui.viewmodel.DailyChartBar
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun CircularStepRing(
    steps: Int,
    goal: Int,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalStepFlowColors.current
    val safeGoal = goal.coerceAtLeast(1)
    val rawFraction = (steps.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "ring_progress"
    )
    val percent = ((steps.toFloat() / safeGoal.toFloat()) * 100f).roundToInt()

    Box(
        modifier = modifier.size(214.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 18.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)

            drawArc(
                color = colors.track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (animatedFraction > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to colors.accentSecondary,
                        0.55f to colors.accentPrimary,
                        1.0f to colors.accentSecondary
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedFraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = StepCalculator.formatSteps(steps),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFeatureSettings = "tnum"
                ),
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$percent% цели",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (steps >= safeGoal) colors.success else colors.accentPrimary
            )
        }
    }
}

@Composable
fun ActivityBarChart(
    bars: List<DailyChartBar>,
    dailyGoal: Int,
    selectedIndex: Int?,
    onBarSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStepFlowColors.current
    if (bars.isEmpty()) return

    val maxSteps = max(dailyGoal, bars.maxOfOrNull { it.steps } ?: dailyGoal)
    val chartMax = (maxSteps * 1.15f).coerceAtLeast(1000f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .pointerInput(bars) {
                    detectTapGestures { offset ->
                        val slotWidth = size.width.toFloat() / bars.size.coerceAtLeast(1)
                        val idx = (offset.x / slotWidth).toInt().coerceIn(0, bars.lastIndex)
                        onBarSelected(idx)
                    }
                }
        ) {
            val count = bars.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.56f).coerceIn(5.dp.toPx(), 24.dp.toPx())
            val chartHeight = size.height - 12.dp.toPx()

            val goalY = chartHeight - (dailyGoal / chartMax) * chartHeight
            drawLine(
                color = colors.accentPrimary.copy(alpha = 0.45f),
                start = Offset(0f, goalY),
                end = Offset(size.width, goalY),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )

            bars.forEachIndexed { index, bar ->
                val ratio = (bar.steps / chartMax).coerceIn(0f, 1f)
                val barHeight = max(ratio * chartHeight, if (bar.steps > 0) 6.dp.toPx() else 2.dp.toPx())
                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                val top = chartHeight - barHeight

                val isSelected = selectedIndex == index
                val barColor = when {
                    isSelected -> colors.accentPrimary
                    bar.goalMet -> colors.accentPrimary.copy(alpha = 0.85f)
                    else -> colors.accentSecondary.copy(alpha = 0.42f)
                }

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            bars.forEachIndexed { index, bar ->
                val isSelected = selectedIndex == index
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (bar.shortLabel.isNotEmpty()) {
                        Text(
                            text = bar.shortLabel,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colors.accentPrimary else colors.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IntradayActivityCanvasChart(
    curvePoints: List<Float>,
    modifier: Modifier = Modifier
) {
    val colors = LocalStepFlowColors.current
    if (curvePoints.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .padding(top = 8.dp)
        ) {
            val count = curvePoints.size
            val baseLineY = size.height - 8.dp.toPx()
            val usableHeight = baseLineY - 8.dp.toPx()

            // Subtle horizontal reference grid
            drawLine(
                color = colors.border,
                start = Offset(0f, baseLineY),
                end = Offset(size.width, baseLineY),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = colors.border.copy(alpha = 0.5f),
                start = Offset(0f, baseLineY - usableHeight * 0.5f),
                end = Offset(size.width, baseLineY - usableHeight * 0.5f),
                strokeWidth = 0.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            )

            val strokePath = Path()
            val fillPath = Path()

            curvePoints.forEachIndexed { index, rawVal ->
                val v = rawVal.coerceIn(0f, 1f)
                val x = (index.toFloat() / (count - 1).coerceAtLeast(1)) * size.width
                val y = baseLineY - v * usableHeight

                if (index == 0) {
                    strokePath.moveTo(x, y)
                    fillPath.moveTo(x, baseLineY)
                    fillPath.lineTo(x, y)
                } else {
                    strokePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }

            fillPath.lineTo(size.width, baseLineY)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    0f to colors.accentPrimary.copy(alpha = 0.34f),
                    1f to colors.accentPrimary.copy(alpha = 0.02f)
                )
            )

            drawPath(
                path = strokePath,
                color = colors.accentPrimary,
                style = Stroke(
                    width = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("00:00", "07:00", "13:00", "17:25", "23:00").forEach { tick ->
                Text(
                    text = tick,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
        }
    }
}
