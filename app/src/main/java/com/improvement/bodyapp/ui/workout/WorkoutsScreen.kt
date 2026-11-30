package com.improvement.bodyapp.ui.workout

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.data.guides.ExerciseGuideCatalog
import com.improvement.bodyapp.data.local.ExerciseTemplateEntity
import com.improvement.bodyapp.data.local.WorkoutDayEntity
import com.improvement.bodyapp.data.local.WorkoutPlanEntity
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.MuscleVolumeSummary
import com.improvement.bodyapp.domain.Sex
import com.improvement.bodyapp.domain.SplitType
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.domain.WorkoutSuggestionItem
import com.improvement.bodyapp.ui.BodyAppUiState
import com.improvement.bodyapp.ui.BodyAppViewModel
import com.improvement.bodyapp.ui.components.BodyCard
import com.improvement.bodyapp.ui.theme.PinkFloatingSparklesOverlay
import com.improvement.bodyapp.ui.theme.darkHeroGradientBrush
import com.improvement.bodyapp.ui.theme.fitnessColors
import com.improvement.bodyapp.ui.theme.lightHeroGradientBrush
import com.improvement.bodyapp.ui.theme.pinkHeroGradientBrush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun WorkoutsScreen(
    uiState: BodyAppUiState,
    viewModel: BodyAppViewModel,
    modifier: Modifier = Modifier
) {
    val fitness = MaterialTheme.fitnessColors
    var selectedPlanId by remember { mutableStateOf<Long?>(null) }
    var selectedDayId by remember { mutableStateOf<Long?>(null) }
    var showCreatePlanDialog by remember { mutableStateOf(false) }
    var planToDelete by remember { mutableStateOf<WorkoutPlanEntity?>(null) }
    var dayToDelete by remember { mutableStateOf<WorkoutDayEntity?>(null) }
    var showAddDayForPlanId by remember { mutableStateOf<Long?>(null) }
    var addExerciseForDayId by remember { mutableStateOf<Long?>(null) }
    var editingExercise by remember { mutableStateOf<ExerciseTemplateEntity?>(null) }
    var guideExercise by remember { mutableStateOf<ExerciseTemplateEntity?>(null) }

    LaunchedEffect(uiState.plans, uiState.activePlan?.plan?.id) {
        val activeId = uiState.activePlan?.plan?.id
        if (activeId != null) {
            selectedPlanId = activeId
        } else if (uiState.plans.none { it.plan.id == selectedPlanId }) {
            selectedPlanId = uiState.plans.firstOrNull()?.plan?.id
        }
    }

    val displayedPlan = uiState.plans.firstOrNull { it.plan.id == selectedPlanId }
        ?: uiState.activePlan
        ?: uiState.plans.firstOrNull()

    val todayDow = remember(uiState.todayEpochDay) { CalendarUtils.dayOfWeekNumber(uiState.todayEpochDay) }

    LaunchedEffect(displayedPlan?.plan?.id, displayedPlan?.days?.size) {
        val days = displayedPlan?.days.orEmpty()
        if (days.none { it.day.id == selectedDayId }) {
            selectedDayId = days.firstOrNull { it.day.dayOfWeek == todayDow }?.day?.id
                ?: days.firstOrNull()?.day?.id
        }
    }

    val selectedDay = displayedPlan?.days?.firstOrNull { it.day.id == selectedDayId }
        ?: displayedPlan?.days?.firstOrNull()

    val preferFemalePhotos = uiState.profile.sex == Sex.FEMALE.name ||
        (displayedPlan?.plan?.name?.contains("Women", ignoreCase = true) == true)

    val suggestionsByExerciseName = remember(uiState.coachInsight) {
        uiState.coachInsight?.suggestions
            ?.associateBy { it.exerciseName.trim().lowercase() }
            .orEmpty()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Workouts",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Pick a split, preview form videos & start training",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = { showCreatePlanDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Plan", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (uiState.plans.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.plans, key = { it.plan.id }) { planWithDays ->
                        val isSelected = planWithDays.plan.id == displayedPlan?.plan?.id
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedPlanId = planWithDays.plan.id
                                if (!planWithDays.plan.isActive) {
                                    viewModel.setActivePlan(planWithDays.plan.id)
                                }
                            },
                            leadingIcon = if (planWithDays.plan.isActive) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Active Split",
                                        modifier = Modifier.size(16.dp),
                                        tint = fitness.hitGreen
                                    )
                                }
                            } else {
                                null
                            },
                            label = {
                                Text(
                                    text = planWithDays.plan.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }

        if (displayedPlan != null) {
            item {
                val plan = displayedPlan.plan
                val splitLabel = runCatching { SplitType.valueOf(plan.splitType).label }
                    .getOrDefault(plan.splitType)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$splitLabel • ${displayedPlan.days.size} day${if (displayedPlan.days.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (!plan.isPreset) {
                        TextButton(
                            onClick = { planToDelete = plan },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete Split", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(displayedPlan.days, key = { it.day.id }) { dayWithExercises ->
                        val isDaySelected = dayWithExercises.day.id == selectedDay?.day?.id
                        val isTodayDay = dayWithExercises.day.dayOfWeek == todayDow
                        FilterChip(
                            selected = isDaySelected,
                            onClick = { selectedDayId = dayWithExercises.day.id },
                            label = {
                                Text(
                                    text = if (isTodayDay) {
                                        "${dayOfWeekShortLabel(dayWithExercises.day.dayOfWeek)} • Today"
                                    } else {
                                        dayOfWeekShortLabel(dayWithExercises.day.dayOfWeek)
                                    },
                                    fontWeight = if (isDaySelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        )
                    }
                    item {
                        OutlinedButton(
                            onClick = { showAddDayForPlanId = displayedPlan.plan.id },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Day", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (selectedDay == null) {
                item {
                    BodyCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FitnessCenter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "No workout days in this split yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Button(onClick = { showAddDayForPlanId = displayedPlan.plan.id }) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add First Workout Day")
                            }
                        }
                    }
                }
            } else {
                item {
                    SelectedDayHeroBanner(
                        dayWithExercises = selectedDay,
                        themeMode = uiState.themeMode,
                        onStartWorkout = { viewModel.startWorkoutFromDay(selectedDay) },
                        onQuickWorkout = { viewModel.startQuickEmptyWorkout() },
                        onDeleteDay = { dayToDelete = selectedDay.day }
                    )
                }

                uiState.coachInsight?.let { insight ->
                    if (insight.suggestions.isNotEmpty()) {
                        item {
                            WorkoutProgressionCoachBanner(
                                headline = insight.headline,
                                summary = insight.summary,
                                isLoading = uiState.isLoadingCoach,
                                onRefresh = { viewModel.refreshWorkoutCoach(forceRemote = true) }
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "EXERCISES (${selectedDay.exercises.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = { addExerciseForDayId = selectedDay.day.id },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Exercise", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (selectedDay.exercises.isEmpty()) {
                    item {
                        BodyCard {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No exercises added to ${selectedDay.day.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FilledTonalButton(onClick = { addExerciseForDayId = selectedDay.day.id }) {
                                    Text("Add Exercise")
                                }
                            }
                        }
                    }
                } else {
                    items(selectedDay.exercises, key = { it.id }) { exercise ->
                        val aiTip = suggestionsByExerciseName[exercise.name.trim().lowercase()]
                        ModernExerciseCard(
                            exercise = exercise,
                            preferFemalePhotos = preferFemalePhotos,
                            aiSuggestion = aiTip,
                            onOpenGuide = { guideExercise = exercise },
                            onEdit = { editingExercise = exercise },
                            onDelete = { viewModel.deleteExercise(exercise.id) }
                        )
                    }
                }
            }
        }

        if (uiState.weeklyMuscleVolume.isNotEmpty()) {
            item {
                WeeklyMuscleVolumeCard(volumes = uiState.weeklyMuscleVolume)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showCreatePlanDialog) {
        CreateCustomPlanDialog(
            onDismiss = { showCreatePlanDialog = false },
            onCreate = { name, splitType, description ->
                viewModel.createCustomPlan(name, splitType, description)
                showCreatePlanDialog = false
            }
        )
    }

    showAddDayForPlanId?.let { planId ->
        AddWorkoutDayDialog(
            onDismiss = { showAddDayForPlanId = null },
            onAdd = { title, dayOfWeek ->
                viewModel.addWorkoutDay(planId, title, dayOfWeek)
                showAddDayForPlanId = null
            }
        )
    }

    addExerciseForDayId?.let { dayId ->
        ExerciseEditorDialog(
            existing = null,
            onDismiss = { addExerciseForDayId = null },
            onSave = { name, muscleGroup, targetSets, targetReps, restSeconds ->
                viewModel.addExercise(dayId, name, muscleGroup, targetSets, targetReps, restSeconds)
                addExerciseForDayId = null
            }
        )
    }

    editingExercise?.let { existing ->
        ExerciseEditorDialog(
            existing = existing,
            onDismiss = { editingExercise = null },
            onSave = { name, muscleGroup, targetSets, targetReps, restSeconds ->
                viewModel.updateExercise(
                    existing.copy(
                        name = name,
                        muscleGroup = muscleGroup,
                        targetSets = targetSets,
                        targetReps = targetReps,
                        restSeconds = restSeconds
                    )
                )
                editingExercise = null
            }
        )
    }

    planToDelete?.let { plan ->
        DeletePlanConfirmDialog(
            plan = plan,
            onDismiss = { planToDelete = null },
            onConfirm = {
                viewModel.deletePlan(plan.id)
                planToDelete = null
            }
        )
    }

    dayToDelete?.let { day ->
        AlertDialog(
            onDismissRequest = { dayToDelete = null },
            title = { Text("Delete Workout Day?") },
            text = {
                Text("Remove \"${day.title}\" and its exercise templates from this plan?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteWorkoutDay(day.id)
                        dayToDelete = null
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
                TextButton(onClick = { dayToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    guideExercise?.let { exercise ->
        ExerciseGuideSheet(
            exerciseName = exercise.name,
            targetSummary = "${exercise.targetSets} × ${exercise.targetReps}",
            restSeconds = exercise.restSeconds,
            preferFemalePhotos = preferFemalePhotos,
            onDismiss = { guideExercise = null }
        )
    }
}

@Composable
private fun WeeklyMuscleVolumeCard(
    volumes: List<MuscleVolumeSummary>
) {
    val fitness = MaterialTheme.fitnessColors
    val totalSets = volumes.sumOf { it.completedSets }
    val mostLagging = volumes.filter { it.isLagging }
        .maxByOrNull { it.targetSets - it.completedSets }

    BodyCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Weekly Muscle Volume",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Last 7 days hard sets vs hypertrophy target",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "$totalSets sets",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            volumes.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { item ->
                        val ratio = (item.completedSets.toFloat() / item.targetSets.coerceAtLeast(1).toFloat())
                            .coerceIn(0f, 1f)
                        val barColor = when {
                            item.isLagging && totalSets > 0 -> fitness.partialAmber
                            item.muscleGroup == "Glutes" || item.muscleGroup == "Shoulders" -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = item.muscleGroup,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.isLagging && totalSets > 0) fitness.partialAmber else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${item.completedSets} / ${item.targetSets}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = barColor,
                                trackColor = barColor.copy(alpha = 0.16f),
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (totalSets > 0 && mostLagging != null) {
            val needed = (mostLagging.targetSets - mostLagging.completedSets).coerceAtLeast(1)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Tip: Add $needed ${mostLagging.muscleGroup.lowercase()} sets this week to stay balanced.",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fitness.partialAmber
            )
        }
    }
}

@Composable
private fun SelectedDayHeroBanner(
    dayWithExercises: WorkoutDayWithExercises,
    themeMode: ThemeMode,
    onStartWorkout: () -> Unit,
    onQuickWorkout: () -> Unit,
    onDeleteDay: () -> Unit
) {
    val isPink = themeMode == ThemeMode.PINK
    val brush = when (themeMode) {
        ThemeMode.PINK -> pinkHeroGradientBrush()
        ThemeMode.DARK -> darkHeroGradientBrush()
        ThemeMode.LIGHT -> lightHeroGradientBrush()
    }
    val ctaContainer = when (themeMode) {
        ThemeMode.PINK -> Color.White
        ThemeMode.DARK -> Color(0xFF38BDF8)
        ThemeMode.LIGHT -> Color(0xFF22C55E)
    }
    val ctaText = when (themeMode) {
        ThemeMode.PINK -> Color(0xFFBE185D)
        ThemeMode.DARK -> Color(0xFF031926)
        ThemeMode.LIGHT -> Color(0xFF052E16)
    }
    val day = dayWithExercises.day

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            1.dp,
            when (themeMode) {
                ThemeMode.PINK -> Color(0xFFF472B6).copy(alpha = 0.6f)
                ThemeMode.DARK -> Color(0xFF38BDF8).copy(alpha = 0.42f)
                ThemeMode.LIGHT -> Color(0xFF22C55E).copy(alpha = 0.35f)
            }
        )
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dayOfWeekFullLabel(day.dayOfWeek).uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Surface(
                        onClick = onDeleteDay,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete day",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Text(
                    text = day.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onStartWorkout,
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 46.dp),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ctaContainer,
                            contentColor = ctaText
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start Routine", fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedButton(
                        onClick = onQuickWorkout,
                        modifier = Modifier
                            .weight(0.75f)
                            .heightIn(min = 46.dp),
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Quick", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkoutProgressionCoachBanner(
    headline: String,
    summary: String,
    isLoading: Boolean,
    onRefresh: () -> Unit
) {
    BodyCard(contentPadding = PaddingValues(13.dp)) {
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
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = headline,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onRefresh,
                enabled = !isLoading,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text("AI Tips", style = MaterialTheme.typography.labelMedium)
            }
        }
        Text(
            text = summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ModernExerciseCard(
    exercise: ExerciseTemplateEntity,
    preferFemalePhotos: Boolean,
    aiSuggestion: WorkoutSuggestionItem?,
    onOpenGuide: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors

    BodyCard(
        onClick = onOpenGuide,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExerciseAssetThumbnail(
                    exerciseName = exercise.name,
                    preferFemalePhotos = preferFemalePhotos
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "${exercise.targetSets} × ${exercise.targetReps}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${exercise.restSeconds}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "• ${exercise.muscleGroup}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit exercise",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete exercise",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        onClick = onOpenGuide,
                        shape = CircleShape,
                        color = fitness.hitGreen.copy(alpha = 0.16f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Watch form video",
                                tint = fitness.hitGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (aiSuggestion != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = aiSuggestion.detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = fitness.hitGreen.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = aiSuggestion.actionBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = fitness.hitGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseAssetThumbnail(
    exerciseName: String,
    preferFemalePhotos: Boolean
) {
    val context = LocalContext.current
    val guide = remember(exerciseName) { ExerciseGuideCatalog.findGuide(exerciseName) }
    val useFemale = remember(exerciseName, preferFemalePhotos) {
        ExerciseGuideCatalog.shouldUseFemalePhoto(exerciseName, preferFemalePhotos)
    }
    val assetPath = remember(guide.id, useFemale) {
        if (useFemale) {
            guide.femaleAssetPath
        } else {
            guide.assetFolder?.let { "exercises/$it/0.jpg" }
        }
    }

    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = assetPath) {
        value = if (assetPath == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open(assetPath).use { BitmapFactory.decodeStream(it) }
                }.getOrNull()
            }
        }
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (bitmap != null) Color.White else MaterialTheme.colorScheme.surfaceContainerHigh
            ),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = exerciseName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.FitnessCenter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
