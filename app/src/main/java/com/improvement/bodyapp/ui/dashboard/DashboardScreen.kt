package com.improvement.bodyapp.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.data.local.MealLogEntity
import com.improvement.bodyapp.domain.DailyHitState
import com.improvement.bodyapp.domain.DailyTargetStatus
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.domain.UnitConverter
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.ui.BodyAppUiState
import com.improvement.bodyapp.ui.components.CalorieRingProgress
import com.improvement.bodyapp.ui.components.HitStatusBadge
import com.improvement.bodyapp.ui.components.LocalMealPhoto
import com.improvement.bodyapp.ui.components.MacroProgressBar
import com.improvement.bodyapp.ui.components.SectionHeader
import com.improvement.bodyapp.ui.theme.FitnessColors
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    uiState: BodyAppUiState,
    onStartWorkout: (WorkoutDayWithExercises) -> Unit,
    onQuickWorkout: () -> Unit,
    onSnapFood: () -> Unit,
    onManualMeal: () -> Unit,
    onAddWater: (Int) -> Unit,
    onOpenBodySettings: () -> Unit,
    onOpenFoodTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayDate = LocalDate.ofEpochDay(uiState.todayEpochDay)
    val dateLabel = todayDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()))

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DashboardHeader(
                greeting = timeOfDayGreeting(),
                dateLabel = dateLabel,
                todayStatusState = uiState.todayStatus.state,
                onOpenBodySettings = onOpenBodySettings
            )
        }

        item {
            DailyNutritionCard(uiState = uiState)
        }

        item {
            SevenDayHitStripCard(
                statuses = uiState.sevenDayStatuses,
                todayEpochDay = uiState.todayEpochDay,
                currentStreak = uiState.currentNutritionStreak,
                bestStreak = uiState.bestNutritionStreak
            )
        }

        item {
            QuickFoodActionsRow(
                onSnapFood = onSnapFood,
                onManualMeal = onManualMeal
            )
        }

        item {
            TodaysWorkoutCard(
                uiState = uiState,
                onStartWorkout = onStartWorkout,
                onQuickWorkout = onQuickWorkout
            )
        }

        item {
            HydrationCard(
                currentMl = uiState.todayHydrationMl,
                targetMl = uiState.effectiveWaterMl,
                unitSystem = uiState.unitSystem,
                onAddWater = onAddWater
            )
        }

        item {
            SectionHeader(
                title = "Today's Meals",
                actionLabel = "View all in Food",
                onAction = onOpenFoodTab
            )
        }

        if (uiState.todayMeals.isEmpty()) {
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No meals logged yet today",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Snap a meal photo for instant AI macro estimates or log manually.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(uiState.todayMeals.take(4), key = { it.id }) { meal ->
                TodayMealPreviewRow(meal = meal, onClick = onOpenFoodTab)
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun DashboardHeader(
    greeting: String,
    dateLabel: String,
    todayStatusState: DailyHitState,
    onOpenBodySettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HitStatusBadge(state = todayStatusState)
            IconButton(onClick = onOpenBodySettings) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Body stats & API settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DailyNutritionCard(uiState: BodyAppUiState) {
    val status = uiState.todayStatus
    val totals = status.totals
    val remKcal = (uiState.effectiveCalories - totals.calories).coerceAtLeast(0)
    val remProtein = (uiState.effectiveProteinG - totals.proteinG.roundToInt()).coerceAtLeast(0)

    val goalMessage = when {
        status.isFullHit -> "Daily calorie & protein targets hit! Great consistency."
        status.state == DailyHitState.OVER_TARGET -> {
            val overKcal = totals.calories - uiState.effectiveCalories
            if (remProtein > 0) {
                "$overKcal kcal over target • ${remProtein}g protein still needed."
            } else {
                "$overKcal kcal over daily target."
            }
        }
        status.totals.mealCount == 0 -> {
            "${uiState.effectiveCalories} kcal & ${uiState.effectiveProteinG}g protein target for today."
        }
        remKcal == 0 && remProtein > 0 -> {
            "Calories on target — ${remProtein}g protein left to hit today's goal!"
        }
        remProtein == 0 && remKcal > 0 -> {
            "Protein hit! $remKcal kcal left to reach today's target."
        }
        else -> {
            "$remKcal kcal & ${remProtein}g protein left to hit today's goal!"
        }
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Nutrition",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${totals.mealCount} meal${if (totals.mealCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CalorieRingProgress(
                    consumed = totals.calories,
                    target = uiState.effectiveCalories,
                    modifier = Modifier.size(144.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MacroProgressBar(
                        label = "Protein",
                        current = totals.proteinG,
                        target = uiState.effectiveProteinG,
                        color = FitnessColors.ProteinColor
                    )
                    MacroProgressBar(
                        label = "Carbs",
                        current = totals.carbsG,
                        target = uiState.effectiveCarbsG,
                        color = FitnessColors.CarbsColor
                    )
                    MacroProgressBar(
                        label = "Fat",
                        current = totals.fatG,
                        target = uiState.effectiveFatG,
                        color = FitnessColors.FatColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val bannerColor = when (status.state) {
                DailyHitState.GOAL_HIT -> FitnessColors.HitGreen.copy(alpha = 0.14f)
                DailyHitState.OVER_TARGET -> FitnessColors.OverRed.copy(alpha = 0.12f)
                else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            }
            val bannerTextColor = when (status.state) {
                DailyHitState.GOAL_HIT -> FitnessColors.HitGreen
                DailyHitState.OVER_TARGET -> FitnessColors.OverRed
                else -> MaterialTheme.colorScheme.onSurface
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = bannerColor
            ) {
                Text(
                    text = goalMessage,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = bannerTextColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun SevenDayHitStripCard(
    statuses: List<DailyTargetStatus>,
    todayEpochDay: Long,
    currentStreak: Int,
    bestStreak: Int
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "7-Day Target Strip",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StreakPill(
                        icon = Icons.Rounded.LocalFireDepartment,
                        label = "$currentStreak day${if (currentStreak == 1) "" else "s"}",
                        tint = FitnessColors.PartialAmber
                    )
                    StreakPill(
                        icon = Icons.Rounded.EmojiEvents,
                        label = "Best $bestStreak",
                        tint = FitnessColors.PrGold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                statuses.forEach { dayStatus ->
                    val date = LocalDate.ofEpochDay(dayStatus.dateEpochDay)
                    val dayShort = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                    val isToday = dayStatus.dateEpochDay == todayEpochDay

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = dayShort,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                            color = if (isToday) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        DayHitPill(
                            state = dayStatus.state,
                            dayOfMonth = date.dayOfMonth,
                            isToday = isToday
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayHitPill(
    state: DailyHitState,
    dayOfMonth: Int,
    isToday: Boolean
) {
    val bgColor = when (state) {
        DailyHitState.GOAL_HIT -> FitnessColors.HitGreen.copy(alpha = 0.18f)
        DailyHitState.IN_PROGRESS, DailyHitState.OVER_TARGET -> FitnessColors.PartialAmber.copy(alpha = 0.18f)
        DailyHitState.NO_DATA -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val borderModifier = if (isToday) {
        Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .size(width = 40.dp, height = 50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .then(borderModifier),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = dayOfMonth.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            when (state) {
                DailyHitState.GOAL_HIT -> {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Goal hit",
                        tint = FitnessColors.HitGreen,
                        modifier = Modifier.size(15.dp)
                    )
                }
                DailyHitState.IN_PROGRESS, DailyHitState.OVER_TARGET -> {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(FitnessColors.PartialAmber)
                    )
                }
                DailyHitState.NO_DATA -> {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    )
                }
            }
        }
    }
}

@Composable
private fun StreakPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun QuickFoodActionsRow(
    onSnapFood: () -> Unit,
    onManualMeal: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onSnapFood,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Snap Food Photo", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        FilledTonalButton(
            onClick = onManualMeal,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.EditNote,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Manual Meal", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TodaysWorkoutCard(
    uiState: BodyAppUiState,
    onStartWorkout: (WorkoutDayWithExercises) -> Unit,
    onQuickWorkout: () -> Unit
) {
    val scheduled = uiState.todaysScheduledDay
    val completedToday = uiState.todayWorkouts
    val activePlanName = uiState.activePlan?.plan?.name ?: "Workout Plan"

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FitnessCenter,
                        contentDescription = null,
                        tint = FitnessColors.WorkoutBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Today's Workout",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = activePlanName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (completedToday.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = FitnessColors.HitGreen.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Completed",
                                tint = FitnessColors.HitGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${completedToday.size} Done",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = FitnessColors.HitGreen
                            )
                        }
                    }
                }
            }

            if (completedToday.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                completedToday.forEach { logged ->
                    val vol = UnitConverter.formatWeight(logged.session.totalVolumeKg, uiState.unitSystem)
                    Row(
                        modifier = Modifier.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = FitnessColors.HitGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${logged.session.title} • ${logged.sets.size} sets • $vol vol",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (scheduled != null) {
                Text(
                    text = scheduled.day.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                val preview = scheduled.exercises.take(4)
                preview.forEach { ex ->
                    Text(
                        text = "• ${ex.name} (${ex.targetSets} × ${ex.targetReps})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (scheduled.exercises.size > 4) {
                    Text(
                        text = "+${scheduled.exercises.size - 4} more exercises",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                Text(
                    text = "No scheduled day in your active plan yet. Start a quick workout anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (scheduled != null) {
                    Button(
                        onClick = { onStartWorkout(scheduled) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = FitnessColors.WorkoutBlue)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (completedToday.isEmpty()) "Start Workout" else "Start Again")
                    }
                }
                OutlinedButton(
                    onClick = onQuickWorkout,
                    modifier = if (scheduled != null) Modifier else Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Quick Workout")
                }
            }
        }
    }
}

@Composable
private fun HydrationCard(
    currentMl: Int,
    targetMl: Int,
    unitSystem: UnitSystem,
    onAddWater: (Int) -> Unit
) {
    val safeTarget = targetMl.coerceAtLeast(1)
    val progress = (currentMl.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val smallStepMl = if (unitSystem == UnitSystem.METRIC) 250 else UnitConverter.ozToMl(8.0)
    val largeStepMl = if (unitSystem == UnitSystem.METRIC) 500 else UnitConverter.ozToMl(16.0)
    val smallLabel = if (unitSystem == UnitSystem.METRIC) "250 ml" else "8 oz"
    val largeLabel = if (unitSystem == UnitSystem.METRIC) "500 ml" else "16 oz"

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = FitnessColors.WaterCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Daily Water",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "${UnitConverter.formatWater(currentMl, unitSystem)} / ${UnitConverter.formatWater(targetMl, unitSystem)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = FitnessColors.WaterCyan
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = FitnessColors.WaterCyan,
                trackColor = FitnessColors.WaterCyan.copy(alpha = 0.18f),
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onAddWater(-smallStepMl) },
                    enabled = currentMl > 0,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Subtract water",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(smallLabel)
                }
                FilledTonalButton(
                    onClick = { onAddWater(smallStepMl) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("+$smallLabel")
                }
                FilledTonalButton(
                    onClick = { onAddWater(largeStepMl) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("+$largeLabel")
                }
            }
        }
    }
}

@Composable
private fun TodayMealPreviewRow(
    meal: MealLogEntity,
    onClick: () -> Unit
) {
    val mealTypeLabel = runCatching { MealType.valueOf(meal.mealType).label }.getOrDefault(meal.mealType)
    val timeLabel = Instant.ofEpochMilli(meal.timestampMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalTime()
        .format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))

    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LocalMealPhoto(
                photoPath = meal.photoPath,
                contentDescription = meal.title,
                modifier = Modifier.size(52.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = meal.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$mealTypeLabel • $timeLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${meal.calories} kcal",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${meal.proteinG.roundToInt()}g P",
                    style = MaterialTheme.typography.labelSmall,
                    color = FitnessColors.ProteinColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun timeOfDayGreeting(): String {
    return when (LocalTime.now().hour) {
        in 4..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
}
