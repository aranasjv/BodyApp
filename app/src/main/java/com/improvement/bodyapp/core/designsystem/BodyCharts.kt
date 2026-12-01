package com.improvement.bodyapp.core.designsystem

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.ui.theme.BodyAppTheme
import com.improvement.bodyapp.ui.theme.BodyTokens
import com.improvement.bodyapp.ui.theme.fitnessColors
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Immutable
data class WeightChartPoint(
    val label: String,
    val value: Float
)

@Immutable
data class StepsBarPoint(
    val dayShort: String,
    val steps: Int,
    val activeBurnKcal: Int,
    val goalHit: Boolean
)

/**
 * Unified weight trend canvas combining daily weigh-ins (waterCyan dots), 7-day moving average
 * (primary curve), and optional dashed goal reference line (outline). Legend indicators match
 * canvas strokes/dots identically across Light, Dark, and Pink themes.
 */
@Composable
fun UnifiedWeightTrendChart(
    points: List<WeightChartPoint>,
    movingAvgPoints: List<WeightChartPoint>,
    goalWeight: Float?,
    unitLabel: String,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) {
        EmptyStatePanel(
            icon = Icons.Rounded.MonitorWeight,
            title = "Not enough weigh-ins yet",
            subtitle = "Log at least 2 weigh-ins to plot your 7-day smoothed trend curve.",
            modifier = modifier
        )
        return
    }

    val fitness = MaterialTheme.fitnessColors
    val avgLineColor = MaterialTheme.colorScheme.primary
    val dailyDotColor = fitness.waterCyan
    val dotCenterColor = MaterialTheme.colorScheme.surfaceContainerLow
    val goalLineColor = MaterialTheme.colorScheme.outline
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    val allValues = buildList {
        points.forEach { add(it.value) }
        movingAvgPoints.forEach { add(it.value) }
        if (goalWeight != null) add(goalWeight)
    }
    val rawMin = allValues.minOrNull() ?: 0f
    val rawMax = allValues.maxOrNull() ?: 1f
    val padding = max(0.6f, (rawMax - rawMin) * 0.2f)
    val yMin = rawMin - padding
    val yMax = rawMax + padding
    val ySpan = max(0.5f, yMax - yMin)

    val firstLabel = points.first().label
    val lastLabel = points.last().label

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BodyTokens.TonalCornerRadius))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Max ${String.format(Locale.US, "%.1f", yMax)} $unitLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (goalWeight != null) {
                Text(
                    text = "Goal ${String.format(Locale.US, "%.1f", goalWeight)} $unitLabel",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
        ) {
            val padX = 10.dp.toPx()
            val padY = 10.dp.toPx()
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val usableH = (size.height - padY * 2f).coerceAtLeast(1f)

            fun mapY(v: Float): Float {
                val frac = ((v - yMin) / ySpan).coerceIn(0f, 1f)
                return padY + usableH * (1f - frac)
            }

            fun mapX(idx: Int, count: Int): Float {
                if (count <= 1) return padX + usableW / 2f
                return padX + usableW * (idx.toFloat() / (count - 1).toFloat())
            }

            // Subtle horizontal guide lines
            listOf(0f, 0.5f, 1f).forEach { frac ->
                val y = padY + frac * usableH
                drawLine(
                    color = gridColor,
                    start = Offset(padX, y),
                    end = Offset(padX + usableW, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Optional dashed goal reference line
            if (goalWeight != null) {
                val goalY = mapY(goalWeight)
                drawLine(
                    color = goalLineColor,
                    start = Offset(padX, goalY),
                    end = Offset(padX + usableW, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )
            }

            // 7-day moving average line
            val avgSource = if (movingAvgPoints.size >= 2) movingAvgPoints else points
            val avgPath = Path().apply {
                avgSource.forEachIndexed { idx, pt ->
                    val x = mapX(idx, avgSource.size)
                    val y = mapY(pt.value)
                    if (idx == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            drawPath(
                path = avgPath,
                color = avgLineColor,
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Daily weigh-in dots (waterCyan, matching legend below)
            points.forEachIndexed { idx, pt ->
                val center = Offset(mapX(idx, points.size), mapY(pt.value))
                drawCircle(
                    color = dailyDotColor,
                    radius = 4.5.dp.toPx(),
                    center = center
                )
                drawCircle(
                    color = dotCenterColor,
                    radius = 2.dp.toPx(),
                    center = center
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Min ${String.format(Locale.US, "%.1f", yMin)} $unitLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (firstLabel == lastLabel) firstLabel else "$firstLabel – $lastLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendLine(color = avgLineColor, label = "7-Day Avg")
            ChartLegendDot(color = dailyDotColor, label = "Daily Weigh-Ins")
            if (goalWeight != null) {
                ChartLegendDash(color = goalLineColor, label = "Goal")
            }
        }
    }
}

/**
 * 7-day steps and active calorie burn bar chart with dashed goal threshold line and
 * theme-aware hitGreen / workoutBlue bars.
 */
@Composable
fun WeeklyStepsBarChart(
    days: List<StepsBarPoint>,
    goalSteps: Int,
    modifier: Modifier = Modifier
) {
    if (days.isEmpty()) {
        EmptyStatePanel(
            icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
            title = "No step history yet",
            subtitle = "Walk or log your daily steps to visualize your 7-day trend.",
            modifier = modifier
        )
        return
    }

    val fitness = MaterialTheme.fitnessColors
    val safeGoal = goalSteps.coerceAtLeast(1)
    val maxSteps = maxOf(safeGoal, days.maxOfOrNull { it.steps } ?: safeGoal, 1)
    val goalRatio = (safeGoal.toFloat() / maxSteps.toFloat()).coerceIn(0.1f, 1f)
    val goalLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 22.dp)
            ) {
                val y = size.height * (1f - goalRatio)
                drawLine(
                    color = goalLineColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                days.forEach { day ->
                    val heightFraction = (day.steps.toFloat() / maxSteps.toFloat()).coerceIn(0.06f, 1f)
                    val barColor = if (day.goalHit) {
                        fitness.hitGreen
                    } else {
                        fitness.workoutBlue.copy(alpha = 0.6f)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = if (day.activeBurnKcal > 0) "${day.activeBurnKcal}" else "0",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .height(84.dp)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .fillMaxHeight(heightFraction)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 7.dp,
                                            topEnd = 7.dp,
                                            bottomStart = 3.dp,
                                            bottomEnd = 3.dp
                                        )
                                    )
                                    .background(barColor)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = day.dayShort,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (day.goalHit) FontWeight.Bold else FontWeight.Medium,
                            color = if (day.goalHit) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendDot(color = fitness.hitGreen, label = "Goal Hit")
            ChartLegendDot(color = fitness.workoutBlue.copy(alpha = 0.7f), label = "In Progress")
            ChartLegendDash(color = goalLineColor, label = "Goal")
        }
    }
}

/**
 * Animated daily calorie progress ring with distinct semantic color states:
 * - Over target (>110%): [fitnessColors.overRed]
 * - Target hit (90%..110%): [fitnessColors.hitGreen]
 * - In progress (1%..<90%): [fitnessColors.partialAmber]
 * - Empty (0 kcal): neutral track
 */
@Composable
fun BodyCalorieRing(
    consumed: Int,
    target: Int,
    modifier: Modifier = Modifier
) {
    val fitness = MaterialTheme.fitnessColors
    val safeTarget = target.coerceAtLeast(1)
    val rawRatio = consumed.toFloat() / safeTarget.toFloat()
    val animatedSweepRatio by animateFloatAsState(
        targetValue = rawRatio.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "bodyCalorieRingSweep"
    )

    val overThreshold = (safeTarget * 1.1f).roundToInt()
    val hitThreshold = (safeTarget * 0.9f).roundToInt()

    val ringPrimary: Color
    val ringSecondary: Color
    val statusColor: Color
    when {
        consumed <= 0 -> {
            ringPrimary = MaterialTheme.colorScheme.outline
            ringSecondary = MaterialTheme.colorScheme.outlineVariant
            statusColor = MaterialTheme.colorScheme.onSurfaceVariant
        }
        consumed > overThreshold -> {
            ringPrimary = fitness.overRed
            ringSecondary = fitness.partialAmber
            statusColor = fitness.overRed
        }
        consumed >= hitThreshold -> {
            ringPrimary = fitness.hitGreen
            ringSecondary = MaterialTheme.colorScheme.primary
            statusColor = fitness.hitGreen
        }
        else -> {
            ringPrimary = fitness.partialAmber
            ringSecondary = fitness.hitGreen
            statusColor = MaterialTheme.colorScheme.onSurfaceVariant
        }
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val diff = safeTarget - consumed
    val statusText = if (diff >= 0) "$diff kcal left" else "${-diff} kcal over"

    Box(
        modifier = modifier.size(144.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            val strokeWidth = 12.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            if (animatedSweepRatio > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(ringPrimary, ringSecondary, ringPrimary)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedSweepRatio,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = consumed.toString(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "/ $target kcal",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = statusColor
            )
        }
    }
}

@Composable
private fun ChartLegendLine(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .width(12.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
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
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChartLegendDash(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Canvas(
            modifier = Modifier
                .width(14.dp)
                .height(3.dp)
        ) {
            drawLine(
                color = color,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private val previewWeightPoints = listOf(
    WeightChartPoint("Nov 25", 75.4f),
    WeightChartPoint("Nov 26", 75.1f),
    WeightChartPoint("Nov 27", 75.3f),
    WeightChartPoint("Nov 28", 74.8f),
    WeightChartPoint("Nov 29", 74.9f),
    WeightChartPoint("Nov 30", 74.5f),
    WeightChartPoint("Dec 1", 74.2f)
)

private val previewAvgPoints = listOf(
    WeightChartPoint("Nov 25", 75.4f),
    WeightChartPoint("Nov 26", 75.25f),
    WeightChartPoint("Nov 27", 75.26f),
    WeightChartPoint("Nov 28", 75.15f),
    WeightChartPoint("Nov 29", 75.10f),
    WeightChartPoint("Nov 30", 75.00f),
    WeightChartPoint("Dec 1", 74.88f)
)

private val previewStepsDays = listOf(
    StepsBarPoint("M", 8400, 410, true),
    StepsBarPoint("T", 6200, 290, false),
    StepsBarPoint("W", 9100, 460, true),
    StepsBarPoint("T", 5100, 210, false),
    StepsBarPoint("F", 8800, 430, true),
    StepsBarPoint("S", 10400, 520, true),
    StepsBarPoint("S", 7300, 340, false)
)

@Preview(name = "Charts Light", showBackground = true)
@Composable
private fun BodyChartsLightPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                UnifiedWeightTrendChart(
                    points = previewWeightPoints,
                    movingAvgPoints = previewAvgPoints,
                    goalWeight = 72.0f,
                    unitLabel = "kg"
                )
                WeeklyStepsBarChart(
                    days = previewStepsDays,
                    goalSteps = 8000
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    BodyCalorieRing(consumed = 1420, target = 2100, modifier = Modifier.size(110.dp))
                    BodyCalorieRing(consumed = 2050, target = 2100, modifier = Modifier.size(110.dp))
                    BodyCalorieRing(consumed = 2500, target = 2100, modifier = Modifier.size(110.dp))
                }
            }
        }
    }
}

@Preview(name = "Charts Dark", showBackground = true)
@Composable
private fun BodyChartsDarkPreview() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                UnifiedWeightTrendChart(
                    points = previewWeightPoints,
                    movingAvgPoints = previewAvgPoints,
                    goalWeight = 72.0f,
                    unitLabel = "kg"
                )
                WeeklyStepsBarChart(
                    days = previewStepsDays,
                    goalSteps = 8000
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    BodyCalorieRing(consumed = 1420, target = 2100, modifier = Modifier.size(110.dp))
                    BodyCalorieRing(consumed = 2050, target = 2100, modifier = Modifier.size(110.dp))
                    BodyCalorieRing(consumed = 2500, target = 2100, modifier = Modifier.size(110.dp))
                }
            }
        }
    }
}
