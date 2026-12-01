package com.improvement.bodyapp.feature.dashboard.ui

import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.improvement.bodyapp.core.designsystem.BodyCalorieRing
import com.improvement.bodyapp.core.designsystem.EmptyStatePanel
import com.improvement.bodyapp.core.designsystem.LocalSampledPhoto
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.domain.DailyHitState
import com.improvement.bodyapp.domain.DailyTargetStatus
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitConverter
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.ui.components.BodyCard
import com.improvement.bodyapp.ui.components.BodyHeaderIconButton
import com.improvement.bodyapp.ui.components.BodyPrimaryButton
import com.improvement.bodyapp.ui.components.BodySecondaryTonalButton
import com.improvement.bodyapp.ui.components.HitStatusBadge
import com.improvement.bodyapp.ui.components.MacroProgressBar
import com.improvement.bodyapp.ui.components.SectionHeader
import com.improvement.bodyapp.ui.theme.BodyTokens
import com.improvement.bodyapp.ui.theme.fitnessColors
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun DashboardRoute(
    onStartScheduledWorkout: (Long) -> Unit,
    onStartQuickWorkout: () -> Unit,
    onOpenWorkoutsTab: () -> Unit,
    onOpenAiMealScan: () -> Unit,
    onOpenManualMeal: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFoodTab: () -> Unit,
    onOpenProgressTab: (sectionIndex: Int, epochDay: Long?) -> Unit,
    onOpenRecoveryCheckIn: () -> Unit,
    onShowSnackbar: (String) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    val snackbarMessage = (uiState as? DashboardUiState.Success)?.data?.snackbarMessage
    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            onShowSnackbar(snackbarMessage)
            viewModel.onEvent(DashboardUiEvent.ClearSnackbar)
        }
    }

    DashboardScreen(
        uiState = uiState,
        onEvent = { event ->
            when (event) {
                is DashboardUiEvent.StartScheduledWorkout -> onStartScheduledWorkout(event.dayId)
                DashboardUiEvent.StartQuickWorkout -> onStartQuickWorkout()
                DashboardUiEvent.OpenWorkoutsTab -> onOpenWorkoutsTab()
                DashboardUiEvent.OpenAiMealScan -> onOpenAiMealScan()
                DashboardUiEvent.OpenManualMeal -> onOpenManualMeal()
                DashboardUiEvent.OpenSettings -> onOpenSettings()
                DashboardUiEvent.OpenFoodTab -> onOpenFoodTab()
                is DashboardUiEvent.OpenProgressTab -> onOpenProgressTab(event.initialSectionIndex, event.selectedEpochDay)
                DashboardUiEvent.OpenRecoveryCheckIn -> onOpenRecoveryCheckIn()
                else -> viewModel.onEvent(event)
            }
        },
        contentPadding = contentPadding,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@VisibleForTesting
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onEvent: (DashboardUiEvent) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    when (uiState) {
        DashboardUiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(contentPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        is DashboardUiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(contentPadding)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStatePanel(
                    icon = Icons.Rounded.ErrorOutline,
                    title = "Couldn't load your dashboard",
                    subtitle = uiState.message,
                    actionLabel = "Retry",
                    onAction = { onEvent(DashboardUiEvent.Retry) }
                )
            }
        }

        is DashboardUiState.Success -> {
            val data = uiState.data
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp + contentPadding.calculateTopPadding(),
                    bottom = 24.dp + contentPadding.calculateBottomPadding()
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "header") {
                    DashboardHeader(data = data, onEvent = onEvent)
                }

                // Max 1 Priority Strip (Morning Readiness or single active nudge)
                val showPriorityStrip = data.todayRecovery == null || !data.activeNudgeMessage.isNullOrBlank()
                if (showPriorityStrip) {
                    item(key = "priority_strip") {
                        PriorityStrip(data = data, onEvent = onEvent)
                    }
                }

                item(key = "hero_workout") {
                    HeroWorkoutCard(data = data, onEvent = onEvent)
                }

                item(key = "coach_teaser") {
                    CoachTeaserRow(
                        insight = data.coachInsight,
                        onClick = { onEvent(DashboardUiEvent.OpenCoachDetail) }
                    )
                }

                item(key = "daily_fuel") {
                    DailyFuelCard(data = data, onEvent = onEvent)
                }

                item(key = "today_trackers") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Today's Trackers",
                            actionLabel = "Activity",
                            onAction = { onEvent(DashboardUiEvent.OpenProgressTab(initialSectionIndex = 1)) }
                        )
                        TodayTrackersRow(data = data, onEvent = onEvent)
                    }
                }

                item(key = "consistency_strip") {
                    SevenDayConsistencyCard(
                        statuses = data.sevenDayStatuses,
                        todayEpochDay = data.todayEpochDay,
                        onSelectDay = { day ->
                            onEvent(DashboardUiEvent.OpenProgressTab(initialSectionIndex = 0, selectedEpochDay = day))
                        }
                    )
                }

                item(key = "meals_header") {
                    SectionHeader(
                        title = "Today's Meals",
                        actionLabel = "Food Diary",
                        onAction = { onEvent(DashboardUiEvent.OpenFoodTab) }
                    )
                }

                if (data.todayMeals.isEmpty()) {
                    item(key = "meals_empty") {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Restaurant,
                            title = "No meals logged yet today",
                            subtitle = "Scan a meal photo with AI or enter nutrition manually to start tracking macros.",
                            actionLabel = "AI Scan Meal",
                            onAction = { onEvent(DashboardUiEvent.OpenAiMealScan) },
                            secondaryActionLabel = "Manual",
                            onSecondaryAction = { onEvent(DashboardUiEvent.OpenManualMeal) }
                        )
                    }
                } else {
                    items(items = data.todayMeals, key = { "meal_${it.id}" }) { meal ->
                        DashboardMealRow(
                            meal = meal,
                            onClick = { onEvent(DashboardUiEvent.OpenFoodTab) }
                        )
                    }
                }
            }

            if (data.isCoachSheetOpen) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { onEvent(DashboardUiEvent.DismissCoachDetail) },
                    sheetState = sheetState,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    CoachDetailSheetContent(
                        insight = data.coachInsight,
                        isRefreshing = data.isRefreshingCoach,
                        onRefresh = { onEvent(DashboardUiEvent.RefreshCoach) },
                        onDismiss = { onEvent(DashboardUiEvent.DismissCoachDetail) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    data: DashboardData,
    onEvent: (DashboardUiEvent) -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val themeIcon = when (data.themeMode) {
        ThemeMode.LIGHT -> Icons.Rounded.LightMode
        ThemeMode.DARK -> Icons.Rounded.DarkMode
        ThemeMode.PINK -> Icons.Rounded.Favorite
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = data.greetingTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = data.dateSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (data.currentNutritionStreak > 0 || data.currentWorkoutStreak > 0) {
                val streakCount = maxOf(data.currentNutritionStreak, data.currentWorkoutStreak)
                Surface(
                    shape = CircleShape,
                    color = fitness.partialAmber.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = "Streak",
                            tint = fitness.partialAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$streakCount",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = fitness.partialAmber
                        )
                    }
                }
            }

            BodyHeaderIconButton(
                icon = themeIcon,
                contentDescription = "Cycle theme",
                onClick = { onEvent(DashboardUiEvent.CycleTheme) }
            )

            BodyHeaderIconButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "Open Settings",
                onClick = { onEvent(DashboardUiEvent.OpenSettings) }
            )
        }
    }
}

@Composable
private fun PriorityStrip(
    data: DashboardData,
    onEvent: (DashboardUiEvent) -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val isReadinessPrompt = data.todayRecovery == null
    val icon: ImageVector = if (isReadinessPrompt) Icons.Rounded.Bedtime else Icons.Rounded.Bolt
    val tint = if (isReadinessPrompt) fitness.workoutBlue else fitness.partialAmber
    val title = if (isReadinessPrompt) {
        "Log Morning Readiness"
    } else {
        data.activeNudgeMessage.orEmpty()
    }
    val subtitle = if (isReadinessPrompt) {
        "Quick 5-second sleep, energy & soreness check-in"
    } else {
        "Tap to check your progress"
    }

    Surface(
        onClick = {
            if (isReadinessPrompt) {
                onEvent(DashboardUiEvent.OpenRecoveryCheckIn)
            } else {
                onEvent(DashboardUiEvent.OpenProgressTab(initialSectionIndex = 2))
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
        color = tint.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HeroWorkoutCard(
    data: DashboardData,
    onEvent: (DashboardUiEvent) -> Unit
) {
    val scheduled = data.scheduledDay
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.surfaceContainerLow
        )
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BodyTokens.CardCornerRadius),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (scheduled != null) Icons.Rounded.FitnessCenter else Icons.Rounded.SelfImprovement,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (scheduled != null) {
                        data.activePlanName ?: "Today's Workout"
                    } else {
                        "Scheduled Rest Day"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (scheduled != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = scheduled.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val previewNames = scheduled.exercises.take(3).joinToString(" • ") { it.name }
                    Text(
                        text = "${scheduled.exercises.size} exercises" +
                            if (previewNames.isNotBlank()) " — $previewNames" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BodyPrimaryButton(
                        onClick = { onEvent(DashboardUiEvent.StartScheduledWorkout(scheduled.id)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(BodyTokens.ButtonIconSize)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (data.todayWorkoutsCompleted > 0) "Train Again" else "Start Workout",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    BodySecondaryTonalButton(
                        onClick = { onEvent(DashboardUiEvent.StartQuickWorkout) }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(BodyTokens.ButtonIconSize)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Quick", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Recover & Stay Lightly Active",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "No strength session scheduled today. Hit your step goal, stretch, or start an optional quick workout.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BodyPrimaryButton(
                        onClick = { onEvent(DashboardUiEvent.StartQuickWorkout) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(BodyTokens.ButtonIconSize)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Quick Workout", fontWeight = FontWeight.Bold)
                    }
                    BodySecondaryTonalButton(
                        onClick = { onEvent(DashboardUiEvent.OpenWorkoutsTab) }
                    ) {
                        Text("Plans", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachTeaserRow(
    insight: WorkoutCoachInsight,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "AI Coach",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = insight.headline,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = insight.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open AI Coach details",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DailyFuelCard(
    data: DashboardData,
    onEvent: (DashboardUiEvent) -> Unit
) {
    val fitness = MaterialTheme.fitnessColors

    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daily Fuel",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            HitStatusBadge(state = data.todayStatus.state)
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BodyCalorieRing(
                consumed = data.todayStatus.totals.calories,
                target = data.effectiveCalories,
                modifier = Modifier.size(128.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MacroProgressBar(
                    label = "Protein",
                    current = data.todayStatus.totals.proteinG,
                    target = data.effectiveProteinG,
                    color = fitness.proteinColor
                )
                MacroProgressBar(
                    label = "Carbs",
                    current = data.todayStatus.totals.carbsG,
                    target = data.effectiveCarbsG,
                    color = fitness.carbsColor
                )
                MacroProgressBar(
                    label = "Fat",
                    current = data.todayStatus.totals.fatG,
                    target = data.effectiveFatG,
                    color = fitness.fatColor
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BodySecondaryTonalButton(
                onClick = { onEvent(DashboardUiEvent.OpenAiMealScan) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(BodyTokens.ButtonIconSize)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("AI Scan Meal", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
            BodySecondaryTonalButton(
                onClick = { onEvent(DashboardUiEvent.OpenManualMeal) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = null,
                    modifier = Modifier.size(BodyTokens.ButtonIconSize)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Manual Log", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun TodayTrackersRow(
    data: DashboardData,
    onEvent: (DashboardUiEvent) -> Unit
) {
    val fitness = MaterialTheme.fitnessColors

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TrackerTile(
                icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                tint = fitness.workoutBlue,
                title = "Steps",
                valueText = String.format(Locale.getDefault(), "%,d", data.todaySteps),
                subtitleText = "/ ${String.format(Locale.getDefault(), "%,d", data.stepGoal)} • ${
                    String.format(Locale.US, "%.1f", data.todayStepDistanceKm)
                } km",
                actionLabel = "+500 Steps",
                onAction = { onEvent(DashboardUiEvent.AddSteps(500)) },
                modifier = Modifier.weight(1f)
            )

            TrackerTile(
                icon = Icons.Rounded.WaterDrop,
                tint = fitness.waterCyan,
                title = "Hydration",
                valueText = UnitConverter.formatWater(data.todayHydrationMl, data.unitSystem),
                subtitleText = "Goal ${UnitConverter.formatWater(data.effectiveWaterMl, data.unitSystem)}",
                actionLabel = "+250 ml",
                onAction = { onEvent(DashboardUiEvent.AddWater(250)) },
                modifier = Modifier.weight(1f)
            )
        }

        Surface(
            onClick = { onEvent(DashboardUiEvent.OpenProgressTab(initialSectionIndex = 1)) },
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize(),
            shape = RoundedCornerShape(BodyTokens.CardCornerRadius),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(BodyTokens.SecondaryButtonCornerRadius))
                        .background(fitness.partialAmber.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = "Active Burn",
                        tint = fitness.partialAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Active Burn",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Walk ${data.todayStepCalories} kcal • Lift ${data.todayWorkoutCalories} kcal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${data.todayTotalActiveBurn} kcal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = fitness.partialAmber
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "View Activity History",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun TrackerTile(
    icon: ImageVector,
    tint: Color,
    title: String,
    valueText: String,
    subtitleText: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(BodyTokens.CardCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            BodySecondaryTonalButton(
                onClick = onAction,
                containerColor = tint.copy(alpha = 0.14f),
                contentColor = tint,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SevenDayConsistencyCard(
    statuses: List<DailyTargetStatus>,
    todayEpochDay: Long,
    onSelectDay: (Long) -> Unit
) {
    val fitness = MaterialTheme.fitnessColors

    BodyCard {
        Text(
            text = "7-Day Nutrition Consistency",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            statuses.forEach { dayStatus ->
                val date = LocalDate.ofEpochDay(dayStatus.dateEpochDay)
                val shortDay = date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                val isToday = dayStatus.dateEpochDay == todayEpochDay
                val dotColor = when (dayStatus.state) {
                    DailyHitState.GOAL_HIT -> fitness.hitGreen
                    DailyHitState.IN_PROGRESS -> fitness.partialAmber
                    DailyHitState.OVER_TARGET -> fitness.overRed
                    DailyHitState.NO_DATA -> MaterialTheme.colorScheme.surfaceContainerHighest
                }
                Column(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectDay(dayStatus.dateEpochDay) }
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = shortDay,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isToday) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardMealRow(
    meal: MealLogModel,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LocalSampledPhoto(
                photoPath = meal.photoPath,
                contentDescription = meal.title,
                modifier = Modifier.size(48.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = meal.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${meal.mealType.label} • P ${meal.proteinG.toInt()}g • C ${meal.carbsG.toInt()}g • F ${meal.fatG.toInt()}g",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${meal.calories} kcal",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun CoachDetailSheetContent(
    insight: WorkoutCoachInsight,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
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
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "AI Workout Coach",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            BodyHeaderIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Close",
                onClick = onDismiss
            )
        }

        Text(
            text = insight.headline,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = insight.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!insight.errorNote.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = insight.errorNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (insight.suggestions.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            insight.suggestions.forEach { item ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.exerciseName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = item.actionBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = item.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        BodyPrimaryButton(
            onClick = onRefresh,
            enabled = !isRefreshing,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isRefreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(BodyTokens.ButtonIconSize)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isRefreshing) "Analyzing Progress..." else "Refresh AI Coach",
                fontWeight = FontWeight.Bold
            )
        }
    }
}
