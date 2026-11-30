package com.improvement.bodyapp.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.data.local.MealLogEntity
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.DayCalendarBadge
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.domain.UnitConverter
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutSessionWithSets
import com.improvement.bodyapp.ui.BodyAppUiState
import com.improvement.bodyapp.ui.BodyAppViewModel
import com.improvement.bodyapp.ui.activity.ActivityHistoryContent
import com.improvement.bodyapp.ui.components.BodyCard
import com.improvement.bodyapp.ui.components.HitStatusBadge
import com.improvement.bodyapp.ui.components.LocalMealPhoto
import com.improvement.bodyapp.ui.components.SectionHeader
import com.improvement.bodyapp.ui.theme.FitnessColors
import com.improvement.bodyapp.ui.theme.fitnessColors
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CalendarScreen(
    uiState: BodyAppUiState,
    viewModel: BodyAppViewModel,
    hasStepSensor: Boolean,
    isStepAutoTracking: Boolean,
    canRequestStepPermission: Boolean,
    onRequestStepPermission: () -> Unit,
    initialShowActivityHistory: Boolean = false,
    onConsumedInitialSection: () -> Unit = {},
    onOpenFoodScanForDate: (Long) -> Unit,
    onStartWorkoutForDate: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showActivityHistory by rememberSaveable { mutableStateOf(initialShowActivityHistory) }
    LaunchedEffect(initialShowActivityHistory) {
        if (initialShowActivityHistory) {
            showActivityHistory = true
            onConsumedInitialSection()
        }
    }

    if (showActivityHistory) {
        ActivityHistoryContent(
            uiState = uiState,
            hasStepSensor = hasStepSensor,
            isStepAutoTracking = isStepAutoTracking,
            canRequestStepPermission = canRequestStepPermission,
            onRequestStepPermission = onRequestStepPermission,
            onAddSteps = { delta -> viewModel.addManualSteps(delta) },
            onSetSteps = { steps -> viewModel.setTodaySteps(steps) },
            onSaveStepGoal = { goal -> viewModel.saveStepGoal(goal) },
            modifier = modifier,
            topHeaderSlot = {
                CalendarActivitySectionSwitcher(
                    showActivityHistory = true,
                    onSelectHistory = { showActivityHistory = it }
                )
            }
        )
        return
    }

    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    val selectedDateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault()) }

    val gridCells = remember(uiState.selectedCalendarMonth) {
        CalendarUtils.buildMonthGridCells(uiState.selectedCalendarMonth, mondayFirst = true)
    }
    val weeks = remember(gridCells) { gridCells.chunked(7) }

    var sessionToDelete by remember { mutableStateOf<WorkoutSessionWithSets?>(null) }
    val selectedDate = LocalDate.ofEpochDay(uiState.selectedCalendarDateEpochDay)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CalendarActivitySectionSwitcher(
                showActivityHistory = false,
                onSelectHistory = { showActivityHistory = it }
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = {
                            viewModel.changeCalendarMonth(uiState.selectedCalendarMonth.minusMonths(1))
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous month"
                        )
                    }
                    Text(
                        text = uiState.selectedCalendarMonth.format(monthFormatter),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    IconButton(
                        onClick = {
                            viewModel.changeCalendarMonth(uiState.selectedCalendarMonth.plusMonths(1))
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next month"
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                FilledTonalButton(
                    onClick = {
                        val today = uiState.todayEpochDay
                        viewModel.changeCalendarMonth(YearMonth.from(LocalDate.ofEpochDay(today)))
                        viewModel.selectCalendarDate(today)
                    }
                ) {
                    Text("Today")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MonthlySummaryCard(
                    label = "Workouts",
                    value = uiState.monthlyWorkoutsCompleted.toString(),
                    accentColor = FitnessColors.WorkoutBlue,
                    modifier = Modifier.weight(1f)
                )
                MonthlySummaryCard(
                    label = "Nutrition Hit",
                    value = "${uiState.monthlyTargetHits} / ${uiState.monthlyLoggedDays}",
                    accentColor = FitnessColors.HitGreen,
                    modifier = Modifier.weight(1f)
                )
                MonthlySummaryCard(
                    label = "Hit Streak",
                    value = "${uiState.currentNutritionStreak}d",
                    accentColor = FitnessColors.PartialAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            BodyCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val dayHeaders = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                    Row(modifier = Modifier.fillMaxWidth()) {
                        dayHeaders.forEach { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    weeks.forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            week.forEach { date ->
                                if (date == null) {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                    )
                                } else {
                                    val epochDay = date.toEpochDay()
                                    CalendarDayCell(
                                        dayNumber = date.dayOfMonth,
                                        isSelected = epochDay == uiState.selectedCalendarDateEpochDay,
                                        isToday = epochDay == uiState.todayEpochDay,
                                        badge = uiState.calendarBadges[epochDay],
                                        onClick = { viewModel.selectCalendarDate(epochDay) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendItem(color = FitnessColors.HitGreen, label = "Target Hit")
                        LegendItem(color = FitnessColors.PartialAmber, label = "Partial / Missed")
                        LegendItem(color = FitnessColors.WorkoutBlue, label = "Workout")
                    }
                }
            }
        }

        item {
            val status = uiState.selectedDateStatus
            BodyCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedDate.format(selectedDateFormatter),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${status.totals.calories} / ${status.calorieTarget} kcal • " +
                                    "${status.totals.proteinG.roundToInt()} / ${status.proteinTargetG}g protein",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HitStatusBadge(state = status.state)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onStartWorkoutForDate(uiState.selectedCalendarDateEpochDay) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FitnessCenter,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Log Workout", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { onOpenFoodScanForDate(uiState.selectedCalendarDateEpochDay) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restaurant,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Log Meal", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Workouts (${uiState.selectedDateWorkouts.size})")
        }

        if (uiState.selectedDateWorkouts.isEmpty()) {
            item {
                Text(
                    text = "No workouts logged on this day.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(uiState.selectedDateWorkouts, key = { "w_${it.session.id}" }) { sessionWithSets ->
                CalendarWorkoutCard(
                    sessionWithSets = sessionWithSets,
                    unitSystem = uiState.unitSystem,
                    onDelete = { sessionToDelete = sessionWithSets }
                )
            }
        }

        item {
            SectionHeader(title = "Meals (${uiState.selectedDateMeals.size})")
        }

        if (uiState.selectedDateMeals.isEmpty()) {
            item {
                Text(
                    text = "No meals logged on this day.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(uiState.selectedDateMeals, key = { "m_${it.id}" }) { meal ->
                CalendarMealCard(
                    meal = meal,
                    onDelete = { viewModel.deleteMeal(meal.id) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    sessionToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { sessionToDelete = null },
            title = { Text("Delete Workout Session?") },
            text = { Text("Remove \"${target.session.title}\" and its logged sets from history?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteWorkoutSession(target.session.id)
                        sessionToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { sessionToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MonthlySummaryCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    isSelected: Boolean,
    isToday: Boolean,
    badge: DayCalendarBadge?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        else -> Color.Transparent
    }
    val borderStroke = when {
        isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        isToday -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
        else -> null
    }
    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        isToday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(containerColor)
            .then(
                if (borderStroke != null) Modifier.border(borderStroke, shape) else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                color = textColor
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(6.dp)
            ) {
                if (badge?.nutritionHit == true) {
                    CalendarDot(FitnessColors.HitGreen)
                } else if (badge?.hasMissedOrPartialMeals == true) {
                    CalendarDot(FitnessColors.PartialAmber)
                }
                if ((badge?.workoutCount ?: 0) > 0) {
                    CalendarDot(FitnessColors.WorkoutBlue)
                }
            }
        }
    }
}

@Composable
private fun CalendarDot(color: Color) {
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        CalendarDot(color)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CalendarWorkoutCard(
    sessionWithSets: WorkoutSessionWithSets,
    unitSystem: UnitSystem,
    onDelete: () -> Unit
) {
    val session = sessionWithSets.session
    val completedSets = sessionWithSets.sets.filter { it.isCompleted }
    val exerciseSummary = completedSets
        .groupBy { it.exerciseName }
        .entries
        .joinToString(" • ") { (name, sets) -> "$name (${sets.size})" }

    BodyCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (session.prCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = FitnessColors.PrGold.copy(alpha = 0.2f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = FitnessColors.PrGold,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "${session.prCount} PR",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = FitnessColors.HitGreen
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "${completedSets.size} sets • Volume: ${UnitConverter.formatWeight(session.totalVolumeKg, unitSystem)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = FitnessColors.WorkoutBlue,
                    fontWeight = FontWeight.SemiBold
                )
                if (exerciseSummary.isNotBlank()) {
                    Text(
                        text = exerciseSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete workout session",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CalendarMealCard(
    meal: MealLogEntity,
    onDelete: () -> Unit
) {
    val mealTypeLabel = runCatching { MealType.valueOf(meal.mealType).label }
        .getOrDefault(meal.mealType)

    BodyCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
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
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = mealTypeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = meal.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${meal.calories} kcal • P ${meal.proteinG.roundToInt()}g • " +
                        "C ${meal.carbsG.roundToInt()}g • F ${meal.fatG.roundToInt()}g",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete meal",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CalendarActivitySectionSwitcher(
    showActivityHistory: Boolean,
    onSelectHistory: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SectionSwitchChip(
                label = "Calendar",
                selected = !showActivityHistory,
                onClick = { onSelectHistory(false) },
                modifier = Modifier.weight(1f)
            )
            SectionSwitchChip(
                label = "Activity & Burn",
                selected = showActivityHistory,
                onClick = { onSelectHistory(true) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SectionSwitchChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )
    }
}
