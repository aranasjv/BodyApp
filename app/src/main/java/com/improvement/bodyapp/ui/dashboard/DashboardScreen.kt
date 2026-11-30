package com.improvement.bodyapp.ui.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.data.local.MealLogEntity
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.DailyHitState
import com.improvement.bodyapp.domain.DailyTargetStatus
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitConverter
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.ui.BodyAppUiState
import com.improvement.bodyapp.ui.components.BodyCard
import com.improvement.bodyapp.ui.components.CalorieRingProgress
import com.improvement.bodyapp.ui.components.HitStatusBadge
import com.improvement.bodyapp.ui.components.LocalMealPhoto
import com.improvement.bodyapp.ui.components.MacroProgressBar
import com.improvement.bodyapp.ui.components.SectionHeader
import com.improvement.bodyapp.ui.theme.PinkCuteMascotBadge
import com.improvement.bodyapp.ui.theme.PinkEncouragementBanner
import com.improvement.bodyapp.ui.theme.PinkFloatingSparklesOverlay
import com.improvement.bodyapp.ui.theme.darkHeroGradientBrush
import com.improvement.bodyapp.ui.theme.fitnessColors
import com.improvement.bodyapp.ui.theme.lightHeroGradientBrush
import com.improvement.bodyapp.ui.theme.pinkHeroGradientBrush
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
    hasStepSensor: Boolean,
    isStepAutoTracking: Boolean,
    canRequestStepPermission: Boolean,
    onRequestStepPermission: () -> Unit,
    onAddSteps: (Int) -> Unit,
    onSetSteps: (Int) -> Unit,
    onCycleTheme: () -> Unit,
    onRefreshCoach: () -> Unit,
    onOpenActivityHistory: () -> Unit,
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
    val dateLabel = todayDate.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
    var showEditStepsDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DashboardHeader(
                greeting = timeOfDayGreeting(),
                dateLabel = dateLabel,
                streakDays = maxOf(uiState.currentNutritionStreak, uiState.currentWorkoutStreak),
                themeMode = uiState.themeMode,
                onCycleTheme = onCycleTheme,
                onOpenBodySettings = onOpenBodySettings
            )
        }

        if (uiState.todayRecovery != null || uiState.activeNudgeMessage != null) {
            item {
                RecoveryAndNudgeStrip(
                    readinessScore = uiState.todayRecovery?.readinessScore,
                    readinessLabel = uiState.todayRecovery?.readinessLabel,
                    nudgeMessage = uiState.activeNudgeMessage,
                    onOpenBody = onOpenBodySettings
                )
            }
        }

        if (uiState.themeMode == ThemeMode.PINK) {
            item {
                PinkEncouragementBanner(
                    steps = uiState.todaySteps,
                    workoutsToday = uiState.todayWorkouts.size,
                    isNutritionHit = uiState.todayStatus.isFullHit
                )
            }
        }

        item {
            HeroWorkoutCard(
                uiState = uiState,
                onStartWorkout = onStartWorkout,
                onQuickWorkout = onQuickWorkout
            )
        }

        uiState.coachInsight?.let { insight ->
            item {
                WorkoutAiCoachCard(
                    insight = insight,
                    isLoading = uiState.isLoadingCoach,
                    hasApiKey = uiState.hasDeepseekApiKey,
                    onRefresh = onRefreshCoach
                )
            }
        }

        item {
            DailyFuelBentoCard(
                uiState = uiState,
                onSnapFood = onSnapFood,
                onManualMeal = onManualMeal
            )
        }

        item {
            TodayAlignedBentoGrid(
                uiState = uiState,
                hasStepSensor = hasStepSensor,
                isStepAutoTracking = isStepAutoTracking,
                canRequestStepPermission = canRequestStepPermission,
                onRequestPermission = onRequestStepPermission,
                onAddSteps = onAddSteps,
                onEditSteps = { showEditStepsDialog = true },
                onOpenActivityHistory = onOpenActivityHistory,
                onAddWater = onAddWater,
                onOpenBody = onOpenBodySettings
            )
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
            SectionHeader(
                title = "Today's Meals",
                actionLabel = "View all in Food",
                onAction = onOpenFoodTab
            )
        }

        if (uiState.todayMeals.isEmpty()) {
            item {
                BodyCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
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

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showEditStepsDialog) {
        EditStepsDialog(
            currentSteps = uiState.todaySteps,
            onDismiss = { showEditStepsDialog = false },
            onSave = { exact ->
                onSetSteps(exact)
                showEditStepsDialog = false
            }
        )
    }
}

@Composable
private fun RecoveryAndNudgeStrip(
    readinessScore: Int?,
    readinessLabel: String?,
    nudgeMessage: String?,
    onOpenBody: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (readinessScore != null && readinessLabel != null) {
            val badgeColor = when {
                readinessScore >= 75 -> fitness.hitGreen
                readinessScore >= 50 -> fitness.workoutBlue
                else -> fitness.partialAmber
            }
            Surface(
                onClick = onOpenBody,
                shape = RoundedCornerShape(12.dp),
                color = badgeColor.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "$readinessScore • $readinessLabel",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        maxLines = 1
                    )
                }
            }
        }

        if (nudgeMessage != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = nudgeMessage,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    greeting: String,
    dateLabel: String,
    streakDays: Int,
    themeMode: ThemeMode,
    onCycleTheme: () -> Unit,
    onOpenBodySettings: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val themeIcon = when (themeMode) {
        ThemeMode.DARK -> Icons.Rounded.DarkMode
        ThemeMode.PINK -> Icons.Rounded.Favorite
        ThemeMode.LIGHT -> Icons.Rounded.LightMode
    }
    val themeLabel = when (themeMode) {
        ThemeMode.DARK -> "Dark"
        ThemeMode.PINK -> "Pink"
        ThemeMode.LIGHT -> "Light"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (themeMode == ThemeMode.PINK) {
                PinkCuteMascotBadge()
            }
            Column {
                Text(
                    text = dateLabel.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = fitness.partialAmber.copy(alpha = 0.16f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = fitness.partialAmber,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${streakDays}d",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = fitness.partialAmber
                    )
                }
            }
            Surface(
                onClick = onCycleTheme,
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = themeIcon,
                        contentDescription = "Switch theme",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = themeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Surface(
                onClick = onOpenBodySettings,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Body stats & API settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroWorkoutCard(
    uiState: BodyAppUiState,
    onStartWorkout: (WorkoutDayWithExercises) -> Unit,
    onQuickWorkout: () -> Unit
) {
    val isPink = uiState.themeMode == ThemeMode.PINK
    val brush = when (uiState.themeMode) {
        ThemeMode.PINK -> pinkHeroGradientBrush()
        ThemeMode.DARK -> darkHeroGradientBrush()
        ThemeMode.LIGHT -> lightHeroGradientBrush()
    }
    val heroTextColor = Color.White
    val heroMuted = Color.White.copy(alpha = 0.78f)
    val ctaContainer = when (uiState.themeMode) {
        ThemeMode.DARK -> Color(0xFF38BDF8)
        ThemeMode.PINK -> Color.White
        ThemeMode.LIGHT -> Color(0xFF22C55E)
    }
    val ctaTextColor = when (uiState.themeMode) {
        ThemeMode.PINK -> Color(0xFFBE185D)
        ThemeMode.DARK -> Color(0xFF031926)
        ThemeMode.LIGHT -> Color(0xFF052E16)
    }

    val scheduled = uiState.todaysScheduledDay
    val completedToday = uiState.todayWorkouts
    val estMinutes = if (scheduled != null) {
        (scheduled.exercises.size * 7).coerceIn(20, 75)
    } else {
        35
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.dp,
            color = when (uiState.themeMode) {
                ThemeMode.PINK -> Color(0xFFF472B6).copy(alpha = 0.6f)
                ThemeMode.DARK -> Color(0xFF38BDF8).copy(alpha = 0.42f)
                ThemeMode.LIGHT -> Color(0xFF22C55E).copy(alpha = 0.35f)
            }
        ),
        shadowElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush)
        ) {
            if (isPink) {
                PinkFloatingSparklesOverlay(modifier = Modifier.matchParentSize())
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            append("UP NEXT")
                            uiState.activePlan?.plan?.name?.let { name ->
                                append(" • ")
                                append(name.uppercase(Locale.getDefault()))
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = heroMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (completedToday.isNotEmpty()) {
                                "${completedToday.size} Done Today"
                            } else {
                                "~$estMinutes min"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = heroTextColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = scheduled?.day?.title ?: "Open Gym Session",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = heroTextColor
                )

                if (scheduled != null && scheduled.exercises.isNotEmpty()) {
                    val summaryNames = scheduled.exercises.take(3).joinToString(" • ") { it.name }
                    val more = if (scheduled.exercises.size > 3) " +${scheduled.exercises.size - 3} more" else ""
                    Text(
                        text = "${scheduled.exercises.size} exercises: $summaryNames$more",
                        style = MaterialTheme.typography.bodySmall,
                        color = heroMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (scheduled != null) {
                        Button(
                            onClick = { onStartWorkout(scheduled) },
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ctaContainer,
                                contentColor = ctaTextColor
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (completedToday.isEmpty()) "Start Workout" else "Train Again",
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onQuickWorkout,
                        modifier = (if (scheduled != null) Modifier.weight(0.75f) else Modifier.fillMaxWidth())
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = heroTextColor)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Quick", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkoutAiCoachCard(
    insight: WorkoutCoachInsight,
    isLoading: Boolean,
    hasApiKey: Boolean,
    onRefresh: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val badgeText = when (insight.source) {
        AnalysisSource.DEEPSEEK -> "AI Coach"
        else -> if (hasApiKey) "Smart Coach" else "Local Coach"
    }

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
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Workout & Progress Coach",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            FilledTonalButton(
                onClick = onRefresh,
                enabled = !isLoading,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 36.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (hasApiKey) "Ask AI" else "Update",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = insight.headline,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = insight.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (insight.progressHighlights.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                insight.progressHighlights.forEach { hl ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = fitness.hitGreen,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = hl,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        if (insight.suggestions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Next-Session Progression",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                insight.suggestions.take(3).forEach { suggestion ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = suggestion.exerciseName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = fitness.hitGreen.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = suggestion.actionBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = fitness.hitGreen,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = suggestion.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        insight.errorNote?.let { note ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = note,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DailyFuelBentoCard(
    uiState: BodyAppUiState,
    onSnapFood: () -> Unit,
    onManualMeal: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val status = uiState.todayStatus
    val totals = status.totals

    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daily Fuel",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = fitness.partialAmber.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = fitness.partialAmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${uiState.todayTotalActiveBurn} burned",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = fitness.partialAmber
                        )
                    }
                }
                HitStatusBadge(state = status.state)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CalorieRingProgress(
                consumed = totals.calories,
                target = uiState.effectiveCalories,
                modifier = Modifier.size(124.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MacroProgressBar(
                    label = "Protein",
                    current = totals.proteinG,
                    target = uiState.effectiveProteinG,
                    color = fitness.proteinColor
                )
                MacroProgressBar(
                    label = "Carbs",
                    current = totals.carbsG,
                    target = uiState.effectiveCarbsG,
                    color = fitness.carbsColor
                )
                MacroProgressBar(
                    label = "Fat",
                    current = totals.fatG,
                    target = uiState.effectiveFatG,
                    color = fitness.fatColor
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSnapFood,
                modifier = Modifier
                    .weight(1.35f)
                    .heightIn(min = 44.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("AI Scan Meal", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onManualMeal,
                modifier = Modifier
                    .weight(0.85f)
                    .heightIn(min = 44.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Manual", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun TodayAlignedBentoGrid(
    uiState: BodyAppUiState,
    hasStepSensor: Boolean,
    isStepAutoTracking: Boolean,
    canRequestStepPermission: Boolean,
    onRequestPermission: () -> Unit,
    onAddSteps: (Int) -> Unit,
    onEditSteps: () -> Unit,
    onOpenActivityHistory: () -> Unit,
    onAddWater: (Int) -> Unit,
    onOpenBody: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val safeStepGoal = uiState.stepGoal.coerceAtLeast(1)
    val stepFraction = (uiState.todaySteps.toFloat() / safeStepGoal.toFloat()).coerceIn(0f, 1f)
    val animatedStepProgress by animateFloatAsState(
        targetValue = stepFraction,
        animationSpec = tween(durationMillis = 350),
        label = "bentoStepsProgress"
    )
    val stepPct = ((uiState.todaySteps.toFloat() / safeStepGoal.toFloat()) * 100f).roundToInt()
    val distLabel = if (uiState.unitSystem == UnitSystem.METRIC) {
        String.format(Locale.US, "%.2f km", uiState.todayStepDistanceKm)
    } else {
        String.format(Locale.US, "%.2f mi", uiState.todayStepDistanceKm * 0.621371)
    }
    val goalStepsLabel = if (safeStepGoal >= 1000 && safeStepGoal % 1000 == 0) {
        "${safeStepGoal / 1000}k"
    } else {
        String.format(Locale.getDefault(), "%,d", safeStepGoal)
    }

    val safeWaterTarget = uiState.effectiveWaterMl.coerceAtLeast(1)
    val waterFraction = (uiState.todayHydrationMl.toFloat() / safeWaterTarget.toFloat()).coerceIn(0f, 1f)
    val animatedWaterProgress by animateFloatAsState(
        targetValue = waterFraction,
        animationSpec = tween(durationMillis = 350),
        label = "bentoHydration"
    )
    val waterPct = ((uiState.todayHydrationMl.toFloat() / safeWaterTarget.toFloat()) * 100f).roundToInt()
    val smallStepMl = if (uiState.unitSystem == UnitSystem.METRIC) 250 else UnitConverter.ozToMl(8.0)
    val smallLabel = if (uiState.unitSystem == UnitSystem.METRIC) "+250ml" else "+8oz"

    val totalBurn = uiState.todayTotalActiveBurn.coerceAtLeast(0)
    val burnBarTarget = maxOf(600, totalBurn)
    val walkShare = (uiState.todayStepCalories.toFloat() / burnBarTarget.toFloat()).coerceIn(0f, 1f)
    val liftShare = (uiState.todayWorkoutCalories.toFloat() / burnBarTarget.toFloat()).coerceIn(0f, (1f - walkShare).coerceAtLeast(0f))

    val weights = uiState.weightLogs.sortedBy { it.dateEpochDay }.takeLast(6)
    val latestKg = uiState.profile.currentWeightKg
    val deltaKg = if (weights.size >= 2) weights.last().weightKg - weights.first().weightKg else 0.0

    val cardHeight = 124.dp

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Row 1: Steps + Total Active Burn (equal height, aligned bands)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BodyCard(
                modifier = Modifier
                    .weight(1f)
                    .height(cardHeight),
                onClick = onOpenActivityHistory,
                contentPadding = PaddingValues(13.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                                contentDescription = null,
                                tint = fitness.workoutBlue,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Steps",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = fitness.workoutBlue,
                                maxLines = 1
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                onClick = onEditSteps,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.EditNote,
                                        contentDescription = "Edit steps",
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                onClick = { onAddSteps(500) },
                                shape = RoundedCornerShape(999.dp),
                                color = fitness.workoutBlue.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "+500",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = fitness.workoutBlue,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = String.format(Locale.getDefault(), "%,d", uiState.todaySteps),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Text(
                                text = "/ $goalStepsLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 2.dp),
                                maxLines = 1
                            )
                        }
                        Text(
                            text = if (isStepAutoTracking) "Auto • $distLabel • $stepPct%" else "$distLabel • $stepPct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LinearProgressIndicator(
                            progress = { animatedStepProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = fitness.workoutBlue,
                            trackColor = fitness.workoutBlue.copy(alpha = 0.16f),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }

            BodyCard(
                modifier = Modifier
                    .weight(1f)
                    .height(cardHeight),
                onClick = onOpenActivityHistory,
                contentPadding = PaddingValues(13.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = fitness.partialAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Total Burn",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = fitness.partialAmber,
                                maxLines = 1
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "History ›",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "$totalBurn",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Text(
                                text = "kcal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 2.dp),
                                maxLines = 1
                            )
                        }
                        Text(
                            text = "Walk ${uiState.todayStepCalories} + Lift ${uiState.todayWorkoutCalories}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(fitness.partialAmber.copy(alpha = 0.16f))
                        ) {
                            if (walkShare > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(walkShare)
                                        .fillMaxSize()
                                        .background(fitness.partialAmber)
                                )
                            }
                            if (liftShare > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(liftShare)
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.secondary)
                                )
                            }
                            val remaining = (1f - walkShare - liftShare).coerceAtLeast(0f)
                            if (remaining > 0f) {
                                Spacer(modifier = Modifier.weight(remaining))
                            }
                        }
                    }
                }
            }
        }

        // Row 2: Water + Weight (identical height, top bar, hero band, and bottom visual slot)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BodyCard(
                modifier = Modifier
                    .weight(1f)
                    .height(cardHeight),
                contentPadding = PaddingValues(13.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WaterDrop,
                                contentDescription = null,
                                tint = fitness.waterCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Water",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = fitness.waterCyan,
                                maxLines = 1
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (uiState.todayHydrationMl > 0) {
                                Surface(
                                    onClick = { onAddWater(-smallStepMl) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Remove,
                                            contentDescription = "Subtract water",
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = { onAddWater(smallStepMl) },
                                shape = RoundedCornerShape(999.dp),
                                color = fitness.waterCyan.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = smallLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = fitness.waterCyan,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Column {
                        Text(
                            text = UnitConverter.formatWater(uiState.todayHydrationMl, uiState.unitSystem),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = "/ ${UnitConverter.formatWater(uiState.effectiveWaterMl, uiState.unitSystem)} ($waterPct%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LinearProgressIndicator(
                            progress = { animatedWaterProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = fitness.waterCyan,
                            trackColor = fitness.waterCyan.copy(alpha = 0.16f),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }

            BodyCard(
                modifier = Modifier
                    .weight(1f)
                    .height(cardHeight),
                onClick = onOpenBody,
                contentPadding = PaddingValues(13.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonitorWeight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Weight",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        if (weights.size >= 2) {
                            val deltaVal = if (uiState.unitSystem == UnitSystem.METRIC) deltaKg else deltaKg * 2.20462
                            val arrow = when {
                                deltaVal < -0.05 -> "↓ "
                                deltaVal > 0.05 -> "↑ +"
                                else -> ""
                            }
                            val deltaColor = if (deltaKg <= 0) fitness.hitGreen else fitness.partialAmber
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = deltaColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "$arrow${String.format(Locale.US, "%.1f", if (deltaVal < -0.05) -deltaVal else deltaVal)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = deltaColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = "Track",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Column {
                        Text(
                            text = UnitConverter.formatWeight(latestKg, uiState.unitSystem),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = "Goal ${UnitConverter.formatWeight(uiState.profile.goalWeightKg, uiState.unitSystem)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    WeightMiniSparkline(
                        values = weights.map { it.weightKg },
                        lineColor = fitness.hitGreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                    )
                }
            }
        }

        if (canRequestStepPermission && hasStepSensor) {
            Surface(
                onClick = onRequestPermission,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Enable Auto Step Pedometer",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        text = "Enable",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun WeightMiniSparkline(
    values: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) {
            drawLine(
                color = lineColor.copy(alpha = 0.45f),
                start = Offset(0f, size.height * 0.5f),
                end = Offset(size.width, size.height * 0.5f),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
            return@Canvas
        }
        val minV = values.minOrNull() ?: 0.0
        val maxV = values.maxOrNull() ?: 1.0
        val span = (maxV - minV).coerceAtLeast(0.4)
        val path = Path()
        values.forEachIndexed { idx, v ->
            val x = (idx.toFloat() / (values.size - 1).toFloat()) * size.width
            val norm = ((v - minV) / span).toFloat()
            val y = size.height - (norm * size.height * 0.8f + size.height * 0.1f)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun SevenDayHitStripCard(
    statuses: List<DailyTargetStatus>,
    todayEpochDay: Long,
    currentStreak: Int,
    bestStreak: Int
) {
    val fitness = MaterialTheme.fitnessColors

    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "7-Day Target Consistency",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Calories & protein hit together",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Best ${bestStreak}d",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            statuses.forEach { dayStatus ->
                val date = LocalDate.ofEpochDay(dayStatus.totals.dateEpochDay)
                val dayShort = date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                val isToday = dayStatus.totals.dateEpochDay == todayEpochDay

                val circleColor = when (dayStatus.state) {
                    DailyHitState.GOAL_HIT -> fitness.hitGreen
                    DailyHitState.IN_PROGRESS -> fitness.partialAmber
                    DailyHitState.OVER_TARGET -> fitness.overRed
                    DailyHitState.NO_DATA -> MaterialTheme.colorScheme.surfaceContainerHighest
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(circleColor)
                            .then(
                                if (isToday) {
                                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when (dayStatus.state) {
                            DailyHitState.GOAL_HIT -> Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Target hit",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            DailyHitState.IN_PROGRESS -> Text(
                                text = "~",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            DailyHitState.OVER_TARGET -> Text(
                                text = "!",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            DailyHitState.NO_DATA -> Text(
                                text = date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = dayShort,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun EditStepsDialog(
    currentSteps: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var input by remember { mutableStateOf(currentSteps.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Today's Steps") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Walking calorie burn adjusts automatically from your weight, height, and steps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Steps") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = input.toIntOrNull()?.coerceIn(0, 200_000) ?: 0
                    onSave(parsed)
                }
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

@Composable
private fun TodayMealPreviewRow(
    meal: MealLogEntity,
    onClick: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val mealTypeLabel = runCatching { MealType.valueOf(meal.mealType).label }.getOrDefault(meal.mealType)
    val timeLabel = Instant.ofEpochMilli(meal.timestampMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalTime()
        .format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))

    BodyCard(
        onClick = onClick,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                    color = fitness.proteinColor,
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
