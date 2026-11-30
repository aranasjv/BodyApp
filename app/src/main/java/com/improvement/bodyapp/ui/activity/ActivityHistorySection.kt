package com.improvement.bodyapp.ui.activity

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.domain.DailyActivityRecord
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.ui.BodyAppUiState
import com.improvement.bodyapp.ui.components.BodyCard
import com.improvement.bodyapp.ui.theme.fitnessColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ActivityHistoryContent(
    uiState: BodyAppUiState,
    hasStepSensor: Boolean,
    isStepAutoTracking: Boolean,
    canRequestStepPermission: Boolean,
    onRequestStepPermission: () -> Unit,
    onAddSteps: (Int) -> Unit,
    onSetSteps: (Int) -> Unit,
    onSaveStepGoal: (Int) -> Unit,
    modifier: Modifier = Modifier,
    topHeaderSlot: (@Composable () -> Unit)? = null
) {
    val fitness = MaterialTheme.fitnessColors
    var showWeekly by rememberSaveable { mutableStateOf(true) }
    var showEditStepsDialog by remember { mutableStateOf(false) }
    var showEditGoalDialog by remember { mutableStateOf(false) }

    val history = uiState.activityHistory14Days
    val weekly = uiState.weeklyActivitySummary
    val todayRecord = history.lastOrNull()
    val reverseHistory = remember(history) { history.asReversed() }

    val dateRangeSubtitle = remember(weekly.days) {
        val first = weekly.days.firstOrNull()?.let { LocalDate.ofEpochDay(it.epochDay) }
        val last = weekly.days.lastOrNull()?.let { LocalDate.ofEpochDay(it.epochDay) }
        if (first != null && last != null) {
            val fmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
            "${first.format(fmt)} – ${last.format(fmt)} • 7-Day Summary"
        } else {
            "7-Day Summary"
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (topHeaderSlot != null) {
            item { topHeaderSlot() }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Activity & Burn",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (showWeekly) {
                            dateRangeSubtitle
                        } else {
                            LocalDate.ofEpochDay(uiState.todayEpochDay)
                                .format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()))
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        HistoryModePill(
                            label = "Daily",
                            selected = !showWeekly,
                            onClick = { showWeekly = false }
                        )
                        HistoryModePill(
                            label = "Weekly",
                            selected = showWeekly,
                            onClick = { showWeekly = true }
                        )
                    }
                }
            }
        }

        // Total Active Calories Burned Hero Card
        item {
            val activeBurn = if (showWeekly) weekly.totalActiveBurn else (todayRecord?.totalActiveBurn ?: 0)
            val walkBurn = if (showWeekly) weekly.totalWalkingBurn else (todayRecord?.walkingCalories ?: 0)
            val woBurn = if (showWeekly) weekly.totalWorkoutBurn else (todayRecord?.workoutCalories ?: 0)
            val stepsCount = if (showWeekly) weekly.totalSteps else (todayRecord?.steps ?: 0)
            val totalSum = (walkBurn + woBurn).coerceAtLeast(1)
            val walkShare = walkBurn.toFloat() / totalSum.toFloat()
            val woShare = woBurn.toFloat() / totalSum.toFloat()

            BodyCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = fitness.partialAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (showWeekly) "WEEKLY ACTIVE BURN" else "TODAY ACTIVE BURN",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = fitness.partialAmber
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = String.format(Locale.getDefault(), "%,d", activeBurn),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "kcal",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "${String.format(Locale.getDefault(), "%,d", stepsCount)} steps",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    if (walkBurn + woBurn > 0) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (walkBurn > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(walkShare.coerceAtLeast(0.05f))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(fitness.workoutBlue)
                                )
                            }
                            if (woBurn > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(woShare.coerceAtLeast(0.05f))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(fitness.partialAmber)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "● Walking ${String.format(Locale.getDefault(), "%,d", walkBurn)} kcal",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = fitness.workoutBlue
                    )
                    Text(
                        text = "● Workouts ${String.format(Locale.getDefault(), "%,d", woBurn)} kcal",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = fitness.partialAmber
                    )
                }
            }
        }

        // Chart Card (Weekly 7-day bars OR Daily controls + Energy balance)
        item {
            if (showWeekly) {
                WeeklyStepsBurnChartCard(
                    days = weekly.days,
                    goalSteps = uiState.stepGoal,
                    onEditGoal = { showEditGoalDialog = true }
                )
            } else {
                DailyStepsControlCard(
                    todayRecord = todayRecord,
                    hasStepSensor = hasStepSensor,
                    isStepAutoTracking = isStepAutoTracking,
                    canRequestStepPermission = canRequestStepPermission,
                    onRequestStepPermission = onRequestStepPermission,
                    onAddSteps = onAddSteps,
                    onEditSteps = { showEditStepsDialog = true },
                    onEditGoal = { showEditGoalDialog = true }
                )
            }
        }

        // Aligned 2x2 Insights Grid
        item {
            val isMetric = uiState.unitSystem == UnitSystem.METRIC
            val distSuffix = if (isMetric) "km" else "mi"
            val distFactor = if (isMetric) 1.0 else 0.621371

            if (showWeekly) {
                val wkDist = String.format(Locale.US, "%.1f %s", weekly.totalDistanceKm * distFactor, distSuffix)
                val paceDisplay = if (weekly.projectedWeeklyWeightChangeKg == 0.0) {
                    "—"
                } else {
                    val kg = weekly.projectedWeeklyWeightChangeKg
                    val valConv = if (isMetric) kg else kg * 2.20462
                    val unit = if (isMetric) "kg" else "lbs"
                    val sign = if (valConv > 0.0) "+" else ""
                    "$sign${String.format(Locale.US, "%.2f", valConv)} $unit"
                }
                val hours = weekly.totalActiveMinutes / 60
                val mins = weekly.totalActiveMinutes % 60
                val activeTimeLabel = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"

                AlignedInsightsGrid(
                    topLeft = InsightTileData(
                        tag = "STEPS",
                        value = String.format(Locale.getDefault(), "%,d", weekly.totalSteps),
                        subtitle = "${weekly.stepGoalHitDays}/7 days hit goal",
                        accent = fitness.workoutBlue
                    ),
                    topRight = InsightTileData(
                        tag = "DISTANCE",
                        value = wkDist,
                        subtitle = "Avg ${String.format(Locale.getDefault(), "%,d", weekly.averageSteps)}/day",
                        accent = fitness.waterCyan
                    ),
                    bottomLeft = InsightTileData(
                        tag = "ACTIVE TIME",
                        value = activeTimeLabel,
                        subtitle = "${weekly.totalWorkouts} workout${if (weekly.totalWorkouts == 1) "" else "s"} logged",
                        accent = fitness.hitGreen
                    ),
                    bottomRight = InsightTileData(
                        tag = "EST. WEEKLY PACE",
                        value = paceDisplay,
                        subtitle = if (weekly.projectedWeeklyWeightChangeKg == 0.0) "Log meals to estimate" else "Projected net balance",
                        accent = fitness.partialAmber
                    )
                )
            } else {
                val r = todayRecord
                val steps = r?.steps ?: 0
                val remaining = (uiState.stepGoal - steps).coerceAtLeast(0)
                val dayDist = String.format(Locale.US, "%.2f %s", (r?.distanceKm ?: 0.0) * distFactor, distSuffix)
                val totalTdee = r?.totalEstimatedExpenditure ?: uiState.recommendedTargets.bmr
                val net = r?.netBalance ?: -totalTdee
                val netLabel = if (r != null && r.caloriesEaten > 0) {
                    "${if (net > 0) "+" else ""}$net kcal"
                } else {
                    "—"
                }
                val netSub = if (r != null && r.caloriesEaten > 0) {
                    "${r.caloriesEaten} in vs $totalTdee out"
                } else {
                    "Log meals to see net"
                }

                AlignedInsightsGrid(
                    topLeft = InsightTileData(
                        tag = "TODAY STEPS",
                        value = String.format(Locale.getDefault(), "%,d", steps),
                        subtitle = if (remaining == 0) "Daily goal hit!" else "${String.format(Locale.getDefault(), "%,d", remaining)} left to goal",
                        accent = fitness.workoutBlue
                    ),
                    topRight = InsightTileData(
                        tag = "DISTANCE",
                        value = dayDist,
                        subtitle = "${r?.walkingCalories ?: 0} kcal from walking",
                        accent = fitness.waterCyan
                    ),
                    bottomLeft = InsightTileData(
                        tag = "TOTAL W/ BMR",
                        value = "${String.format(Locale.getDefault(), "%,d", totalTdee)} kcal",
                        subtitle = "BMR ${r?.estimatedBmr ?: 0} + active ${r?.totalActiveBurn ?: 0}",
                        accent = fitness.hitGreen
                    ),
                    bottomRight = InsightTileData(
                        tag = "NET BALANCE",
                        value = netLabel,
                        subtitle = netSub,
                        accent = fitness.partialAmber
                    )
                )
            }
        }

        // Day-by-day 14-day history
        item {
            Text(
                text = "Daily History (Last 14 Days)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            BodyCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                reverseHistory.forEachIndexed { idx, record ->
                    if (idx > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    HistoryDayRow(
                        record = record,
                        todayEpochDay = uiState.todayEpochDay,
                        unitSystem = uiState.unitSystem
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showEditStepsDialog) {
        EditStepsNumberDialog(
            title = "Update Today's Steps",
            initialValue = uiState.todaySteps,
            label = "Steps",
            onDismiss = { showEditStepsDialog = false },
            onSave = { value ->
                onSetSteps(value)
                showEditStepsDialog = false
            }
        )
    }

    if (showEditGoalDialog) {
        EditStepsNumberDialog(
            title = "Daily Step Goal",
            initialValue = uiState.stepGoal,
            label = "Step goal (e.g. 8000)",
            onDismiss = { showEditGoalDialog = false },
            onSave = { value ->
                onSaveStepGoal(value.coerceAtLeast(1_000))
                showEditGoalDialog = false
            }
        )
    }
}

@Composable
private fun HistoryModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun WeeklyStepsBurnChartCard(
    days: List<DailyActivityRecord>,
    goalSteps: Int,
    onEditGoal: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val maxSteps = maxOf(goalSteps, days.maxOfOrNull { it.steps } ?: goalSteps, 1)

    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "7-Day Steps & Burn",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Surface(
                onClick = onEditGoal,
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "Goal: ${String.format(Locale.getDefault(), "%,d", goalSteps)}/d",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            val goalRatio = (goalSteps.toFloat() / maxSteps.toFloat()).coerceIn(0.1f, 1f)
            val goalLineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 22.dp)
            ) {
                val y = size.height * (1f - goalRatio)
                drawLine(
                    color = goalLineColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                days.forEach { day ->
                    val date = LocalDate.ofEpochDay(day.epochDay)
                    val dowShort = date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                    val heightFraction = (day.steps.toFloat() / maxSteps.toFloat()).coerceIn(0.06f, 1f)
                    val barColor = if (day.stepGoalHit) fitness.hitGreen else fitness.workoutBlue.copy(alpha = 0.55f)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = if (day.totalActiveBurn > 0) "${day.totalActiveBurn}" else "0",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .height(82.dp)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .fillMaxHeight(heightFraction)
                                    .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                    .background(barColor)
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = dowShort,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (day.stepGoalHit) FontWeight.Bold else FontWeight.Medium,
                            color = if (day.stepGoalHit) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyStepsControlCard(
    todayRecord: DailyActivityRecord?,
    hasStepSensor: Boolean,
    isStepAutoTracking: Boolean,
    canRequestStepPermission: Boolean,
    onRequestStepPermission: () -> Unit,
    onAddSteps: (Int) -> Unit,
    onEditSteps: () -> Unit,
    onEditGoal: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val steps = todayRecord?.steps ?: 0
    val goal = todayRecord?.goalSteps ?: 8_000

    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                    contentDescription = null,
                    tint = fitness.workoutBlue,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Today's Step Tracker",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            isStepAutoTracking -> "Hardware step sensor active"
                            canRequestStepPermission && hasStepSensor -> "Tap Enable Auto to track steps automatically"
                            else -> "Manual or quick-add step logging"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            TextButton(onClick = onEditGoal) {
                Text("Goal: ${String.format(Locale.getDefault(), "%,d", goal)}", style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (canRequestStepPermission && hasStepSensor) {
                FilledTonalButton(
                    onClick = onRequestStepPermission,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                ) {
                    Text("Enable Auto", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(
                    onClick = onEditSteps,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                ) {
                    Text("Set (${String.format(Locale.getDefault(), "%,d", steps)})", style = MaterialTheme.typography.labelMedium)
                }
            }
            FilledTonalButton(
                onClick = { onAddSteps(500) },
                modifier = Modifier
                    .weight(0.8f)
                    .heightIn(min = 42.dp)
            ) {
                Text("+500", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            FilledTonalButton(
                onClick = { onAddSteps(2000) },
                modifier = Modifier
                    .weight(0.9f)
                    .heightIn(min = 42.dp)
            ) {
                Text("+2,000", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private data class InsightTileData(
    val tag: String,
    val value: String,
    val subtitle: String,
    val accent: Color
)

@Composable
private fun AlignedInsightsGrid(
    topLeft: InsightTileData,
    topRight: InsightTileData,
    bottomLeft: InsightTileData,
    bottomRight: InsightTileData
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AlignedInsightTile(topLeft, modifier = Modifier.weight(1f))
            AlignedInsightTile(topRight, modifier = Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AlignedInsightTile(bottomLeft, modifier = Modifier.weight(1f))
            AlignedInsightTile(bottomRight, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun AlignedInsightTile(
    data: InsightTileData,
    modifier: Modifier = Modifier
) {
    BodyCard(
        modifier = modifier.height(104.dp),
        contentPadding = PaddingValues(13.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = data.tag,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = data.accent,
                maxLines = 1
            )
            Text(
                text = data.value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = data.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HistoryDayRow(
    record: DailyActivityRecord,
    todayEpochDay: Long,
    unitSystem: UnitSystem
) {
    val fitness = MaterialTheme.fitnessColors
    val date = LocalDate.ofEpochDay(record.epochDay)
    val dayLabel = when (record.epochDay) {
        todayEpochDay -> "Today"
        todayEpochDay - 1L -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
    }
    val distStr = if (unitSystem == UnitSystem.METRIC) {
        String.format(Locale.US, "%.1f km", record.distanceKm)
    } else {
        String.format(Locale.US, "%.1f mi", record.distanceKm * 0.621371)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = dayLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${String.format(Locale.getDefault(), "%,d", record.steps)} steps • $distStr",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${record.totalActiveBurn} kcal burn",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (record.stepGoalHit) fitness.hitGreen else fitness.partialAmber
                )
                if (record.stepGoalHit) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Step goal reached",
                        tint = fitness.hitGreen,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Text(
                text = "Walk ${record.walkingCalories} + Lift ${record.workoutCalories}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EditStepsNumberDialog(
    title: String,
    initialValue: Int,
    label: String,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var text by remember { mutableStateOf(initialValue.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter { ch -> ch.isDigit() } },
                label = { Text(label) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(abs(text.toIntOrNull() ?: 0)) }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
