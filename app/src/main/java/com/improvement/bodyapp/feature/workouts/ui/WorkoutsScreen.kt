package com.improvement.bodyapp.feature.workouts.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.VisibleForTesting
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.improvement.bodyapp.core.designsystem.EmptyStatePanel
import com.improvement.bodyapp.data.guides.ExerciseGuideCatalog
import com.improvement.bodyapp.data.local.ExerciseTemplateEntity
import com.improvement.bodyapp.data.local.WorkoutDayEntity
import com.improvement.bodyapp.domain.MuscleVolumeSummary
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.domain.WorkoutSuggestionItem
import com.improvement.bodyapp.ui.components.BodyCard
import com.improvement.bodyapp.ui.components.BodyFilterPill
import com.improvement.bodyapp.ui.components.BodyHeaderIconButton
import com.improvement.bodyapp.ui.components.BodyPrimaryButton
import com.improvement.bodyapp.ui.components.BodySecondaryTonalButton
import com.improvement.bodyapp.ui.theme.BodyTokens
import com.improvement.bodyapp.ui.theme.PinkFloatingSparklesOverlay
import com.improvement.bodyapp.ui.theme.darkHeroGradientBrush
import com.improvement.bodyapp.ui.theme.fitnessColors
import com.improvement.bodyapp.ui.theme.lightHeroGradientBrush
import com.improvement.bodyapp.ui.theme.pinkHeroGradientBrush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun WorkoutsRoute(
    onStartWorkoutFromDay: (WorkoutDayWithExercises) -> Unit,
    onStartQuickWorkout: () -> Unit,
    onResumeActiveWorkout: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
    viewModel: WorkoutsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is WorkoutsEffect.ShowSnackbar -> {
                    val result = snackbarHostState.showSnackbar(
                        message = effect.message,
                        actionLabel = if (effect.undoExercise != null) "Undo" else null,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed && effect.undoExercise != null) {
                        viewModel.onEvent(WorkoutsUiEvent.UndoDeleteExercise(effect.undoExercise))
                    }
                }
                is WorkoutsEffect.LaunchRoutineWorkout -> onStartWorkoutFromDay(effect.day)
                WorkoutsEffect.LaunchQuickWorkout -> onStartQuickWorkout()
                WorkoutsEffect.ResumeActiveWorkout -> onResumeActiveWorkout()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        WorkoutsScreen(
            uiState = uiState,
            onEvent = viewModel::onEvent,
            onOpenExternalUrl = { url ->
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
            },
            contentPadding = contentPadding,
            modifier = Modifier.fillMaxSize()
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding() + BodyTokens.FloatingActionHeight + 16.dp)
                .padding(horizontal = 16.dp)
        )
    }
}

@VisibleForTesting
@Composable
fun WorkoutsScreen(
    uiState: WorkoutsUiState,
    onEvent: (WorkoutsUiEvent) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    when (uiState) {
        WorkoutsUiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        is WorkoutsUiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStatePanel(
                    icon = Icons.Rounded.WarningAmber,
                    title = "Unable to load workouts",
                    subtitle = uiState.message,
                    actionLabel = "Retry",
                    onAction = { onEvent(WorkoutsUiEvent.Retry) }
                )
            }
        }

        is WorkoutsUiState.Success -> {
            WorkoutsSuccessContent(
                state = uiState,
                onEvent = onEvent,
                onOpenExternalUrl = onOpenExternalUrl,
                contentPadding = contentPadding,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun WorkoutsSuccessContent(
    state: WorkoutsUiState.Success,
    onEvent: (WorkoutsUiEvent) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    var showManageSplitsSheet by remember { mutableStateOf(false) }
    var showCreatePlanSheet by remember { mutableStateOf(false) }
    var showWeeklyVolumeSheet by remember { mutableStateOf(false) }
    var showAddDayForPlanId by remember { mutableStateOf<Long?>(null) }
    var addExerciseForDayId by remember { mutableStateOf<Long?>(null) }
    var editingExercise by remember { mutableStateOf<ExerciseTemplateEntity?>(null) }
    var guideExercise by remember { mutableStateOf<ExerciseTemplateEntity?>(null) }
    var pendingDeleteDay by remember { mutableStateOf<WorkoutDayEntity?>(null) }

    val selectedPlan = state.selectedPlan
    val selectedDay = state.selectedDay
    val suggestionsByName = remember(state.coachInsight) {
        state.coachInsight?.suggestions
            ?.associateBy { it.exerciseName.trim().lowercase() }
            .orEmpty()
    }

    val bottomInset = contentPadding.calculateBottomPadding()
    val floatingBottomPad = bottomInset + BodyTokens.FloatingChromeGap
    val listBottomClearance = floatingBottomPad + BodyTokens.FloatingActionHeight + 22.dp

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = listBottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top header: Title + 36dp Split Selector Pill + 36dp Volume Icon Button
            item {
                WorkoutsTopHeader(
                    selectedPlanName = selectedPlan?.plan?.name,
                    onOpenSplits = { showManageSplitsSheet = true },
                    onOpenVolume = { showWeeklyVolumeSheet = true }
                )
            }

            if (state.plans.isEmpty() || selectedPlan == null) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.FitnessCenter,
                        title = "No workout plans yet",
                        subtitle = "Restore built-in training splits or create a custom plan tailored to your equipment.",
                        actionLabel = "Restore Presets",
                        onAction = { onEvent(WorkoutsUiEvent.RestorePresets) },
                        secondaryActionLabel = "Create Plan",
                        onSecondaryAction = { showCreatePlanSheet = true }
                    )
                }
            } else {
                // Horizontal LazyRow of 32dp day BodyFilterPills + "+ Day"
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(selectedPlan.days, key = { it.day.id }) { dayWithExercises ->
                            val isSelected = dayWithExercises.day.id == selectedDay?.day?.id
                            val isToday = dayWithExercises.day.dayOfWeek == state.todayDayOfWeek
                            val shortDay = dayShortLabel(dayWithExercises.day.dayOfWeek)
                            BodyFilterPill(
                                label = if (isToday) "$shortDay • Today" else shortDay,
                                selected = isSelected,
                                onClick = { onEvent(WorkoutsUiEvent.SelectDay(dayWithExercises.day.id)) }
                            )
                        }
                        item {
                            BodyFilterPill(
                                label = "Day",
                                selected = false,
                                leadingIcon = Icons.Rounded.Add,
                                onClick = { showAddDayForPlanId = selectedPlan.plan.id }
                            )
                        }
                    }
                }

                if (selectedDay == null) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.FitnessCenter,
                            title = "No workout days in this split",
                            subtitle = "Add your first training day to build exercises and launch sessions.",
                            actionLabel = "Add First Day",
                            onAction = { showAddDayForPlanId = selectedPlan.plan.id }
                        )
                    }
                } else {
                    // Flat Hero Day card
                    item {
                        SelectedDayHeroCard(
                            dayWithExercises = selectedDay,
                            themeMode = state.themeMode,
                            onAddExercise = { addExerciseForDayId = selectedDay.day.id },
                            onRequestDeleteDay = { pendingDeleteDay = selectedDay.day }
                        )
                    }

                    // Compact AI Coach strip (always visible; shows "Get Tips" when empty)
                    item {
                        CompactAiCoachStrip(
                            insight = state.coachInsight,
                            isLoading = state.isLoadingCoach,
                            onRefresh = { onEvent(WorkoutsUiEvent.RefreshCoach) }
                        )
                    }

                    // Compact Weekly Volume strip -> opens WeeklyVolumeSheet
                    if (state.weeklyMuscleVolume.isNotEmpty()) {
                        item {
                            CompactWeeklyVolumeStrip(
                                volumes = state.weeklyMuscleVolume,
                                onOpenVolume = { showWeeklyVolumeSheet = true }
                            )
                        }
                    }

                    // Exercises section header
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
                            BodyFilterPill(
                                label = "Add Exercise",
                                selected = false,
                                leadingIcon = Icons.Rounded.Add,
                                onClick = { addExerciseForDayId = selectedDay.day.id }
                            )
                        }
                    }

                    if (selectedDay.exercises.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Rounded.FitnessCenter,
                                title = "No exercises in ${selectedDay.day.title}",
                                subtitle = "Add exercises with target sets, reps, and rest timers to train smoothly.",
                                actionLabel = "Add Exercise",
                                onAction = { addExerciseForDayId = selectedDay.day.id }
                            )
                        }
                    } else {
                        items(selectedDay.exercises, key = { it.id }) { exercise ->
                            WorkoutExerciseRowCard(
                                exercise = exercise,
                                preferFemalePhotos = state.preferFemalePhotos,
                                aiSuggestion = suggestionsByName[exercise.name.trim().lowercase()],
                                onOpenGuide = { guideExercise = exercise },
                                onEdit = { editingExercise = exercise },
                                onDelete = { onEvent(WorkoutsUiEvent.DeleteExercise(exercise)) }
                            )
                        }
                    }
                }
            }
        }

        // Slim floating bottom action cluster (42dp height, 6dp gap above nav pill, no outer card border)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = floatingBottomPad),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.hasActiveDraft) {
                BodyPrimaryButton(
                    onClick = { onEvent(WorkoutsUiEvent.ResumeActiveWorkout) },
                    height = BodyTokens.FloatingActionHeight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(BodyTokens.ButtonIconSize)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Resume Active Workout",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                BodySecondaryTonalButton(
                    onClick = { onEvent(WorkoutsUiEvent.StartQuickWorkout) },
                    pillShape = true,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(0.75f)
                        .height(BodyTokens.FloatingActionHeight)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(BodyTokens.ButtonIconSize)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Quick",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val canStartSelected = selectedDay != null && selectedDay.exercises.isNotEmpty()
                BodyPrimaryButton(
                    onClick = {
                        when {
                            selectedDay != null && selectedDay.exercises.isNotEmpty() -> {
                                onEvent(WorkoutsUiEvent.StartRoutine(selectedDay))
                            }
                            selectedDay != null -> {
                                addExerciseForDayId = selectedDay.day.id
                            }
                            else -> {
                                onEvent(WorkoutsUiEvent.StartQuickWorkout)
                            }
                        }
                    },
                    height = BodyTokens.FloatingActionHeight,
                    modifier = Modifier.weight(1.35f)
                ) {
                    Icon(
                        imageVector = if (canStartSelected) Icons.Rounded.PlayArrow else Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(BodyTokens.ButtonIconSize)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            canStartSelected -> "Start Routine"
                            selectedDay != null -> "Add Exercise"
                            else -> "Start Workout"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // Sheets
    if (showManageSplitsSheet) {
        ManageSplitsSheet(
            plans = state.plans,
            activePlanId = selectedPlan?.plan?.id,
            onSelectPlan = { onEvent(WorkoutsUiEvent.SelectPlan(it)) },
            onCreateNewPlan = {
                showManageSplitsSheet = false
                showCreatePlanSheet = true
            },
            onDeletePlan = { plan -> onEvent(WorkoutsUiEvent.DeletePlan(plan.id)) },
            onDismiss = { showManageSplitsSheet = false }
        )
    }

    if (showCreatePlanSheet) {
        CreatePlanSheet(
            onDismiss = { showCreatePlanSheet = false },
            onCreate = { name, splitType, description ->
                onEvent(WorkoutsUiEvent.CreatePlan(name, splitType, description))
                showCreatePlanSheet = false
            }
        )
    }

    if (showWeeklyVolumeSheet) {
        WeeklyVolumeSheet(
            volumes = state.weeklyMuscleVolume,
            onDismiss = { showWeeklyVolumeSheet = false }
        )
    }

    showAddDayForPlanId?.let { planId ->
        AddWorkoutDaySheet(
            initialDayOfWeek = state.todayDayOfWeek,
            onDismiss = { showAddDayForPlanId = null },
            onAdd = { title, dayOfWeek ->
                onEvent(WorkoutsUiEvent.AddWorkoutDay(planId, title, dayOfWeek))
                showAddDayForPlanId = null
            }
        )
    }

    addExerciseForDayId?.let { dayId ->
        ExerciseEditorSheet(
            existing = null,
            onDismiss = { addExerciseForDayId = null },
            onSave = { name, muscleGroup, targetSets, targetReps, restSeconds ->
                onEvent(
                    WorkoutsUiEvent.AddExercise(
                        dayId = dayId,
                        name = name,
                        muscleGroup = muscleGroup,
                        targetSets = targetSets,
                        targetReps = targetReps,
                        restSeconds = restSeconds
                    )
                )
                addExerciseForDayId = null
            }
        )
    }

    editingExercise?.let { existing ->
        ExerciseEditorSheet(
            existing = existing,
            onDismiss = { editingExercise = null },
            onSave = { name, muscleGroup, targetSets, targetReps, restSeconds ->
                onEvent(
                    WorkoutsUiEvent.UpdateExercise(
                        existing.copy(
                            name = name,
                            muscleGroup = muscleGroup,
                            targetSets = targetSets,
                            targetReps = targetReps,
                            restSeconds = restSeconds
                        )
                    )
                )
                editingExercise = null
            }
        )
    }

    guideExercise?.let { exercise ->
        val guide = remember(exercise.name) { ExerciseGuideCatalog.findGuide(exercise.name) }
        val useFemale = remember(exercise.name, state.preferFemalePhotos) {
            ExerciseGuideCatalog.shouldUseFemalePhoto(exercise.name, state.preferFemalePhotos)
        }
        ExerciseGuideSheet(
            exerciseName = exercise.name,
            muscleGroup = exercise.muscleGroup,
            targetReps = "${exercise.targetSets} × ${exercise.targetReps}",
            restSeconds = exercise.restSeconds,
            guide = guide,
            useFemaleMode = useFemale,
            onOpenExternalUrl = onOpenExternalUrl,
            onDismiss = { guideExercise = null }
        )
    }

    pendingDeleteDay?.let { day ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDay = null },
            title = { Text("Delete Workout Day?") },
            text = { Text("Remove \"${day.title}\" and its exercise templates from this split?") },
            confirmButton = {
                Button(
                    onClick = {
                        onEvent(WorkoutsUiEvent.DeleteWorkoutDay(day.id))
                        pendingDeleteDay = null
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
                TextButton(onClick = { pendingDeleteDay = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun WorkoutsTopHeader(
    selectedPlanName: String?,
    onOpenSplits: () -> Unit,
    onOpenVolume: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Workouts",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 36.dp Split selector pill with 48.dp touch target
            Surface(
                onClick = onOpenSplits,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(BodyTokens.HeaderIconButtonSize),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = selectedPlanName ?: "Splits",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(120.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Switch workout split",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // 36.dp Weekly Volume icon button
            BodyHeaderIconButton(
                icon = Icons.Rounded.BarChart,
                contentDescription = "Weekly muscle volume",
                onClick = onOpenVolume
            )
        }
    }
}

@Composable
private fun SelectedDayHeroCard(
    dayWithExercises: WorkoutDayWithExercises,
    themeMode: ThemeMode,
    onAddExercise: () -> Unit,
    onRequestDeleteDay: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val day = dayWithExercises.day
    val totalSets = dayWithExercises.exercises.sumOf { it.targetSets }
    val estimatedMin = (totalSets * 2 + dayWithExercises.exercises.size * 2).coerceAtLeast(15)

    val brush = when (themeMode) {
        ThemeMode.PINK -> pinkHeroGradientBrush()
        ThemeMode.DARK -> darkHeroGradientBrush()
        ThemeMode.LIGHT -> lightHeroGradientBrush()
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BodyTokens.CardCornerRadius),
        border = BorderStroke(
            1.dp,
            when (themeMode) {
                ThemeMode.PINK -> Color(0xFFF472B6).copy(alpha = 0.55f)
                ThemeMode.DARK -> Color(0xFF38BDF8).copy(alpha = 0.35f)
                ThemeMode.LIGHT -> Color(0xFF22C55E).copy(alpha = 0.30f)
            }
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush)
        ) {
            if (themeMode == ThemeMode.PINK) {
                PinkFloatingSparklesOverlay(modifier = Modifier.matchParentSize())
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dayFullLabel(day.dayOfWeek).uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                    Box {
                        BodyHeaderIconButton(
                            icon = Icons.Rounded.MoreVert,
                            contentDescription = "Day options",
                            onClick = { menuExpanded = true },
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White
                        )
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Add Exercise") },
                                leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onAddExercise()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Delete Day",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onRequestDeleteDay()
                                }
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

                Text(
                    text = "${dayWithExercises.exercises.size} exercise${if (dayWithExercises.exercises.size == 1) "" else "s"} • $totalSets sets • ~$estimatedMin min",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.86f)
                )
            }
        }
    }
}

@Composable
private fun CompactAiCoachStrip(
    insight: WorkoutCoachInsight?,
    isLoading: Boolean,
    onRefresh: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = insight?.headline ?: "AI Progression Coach",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    BodyFilterPill(
                        label = if (insight == null) "Get Tips" else "Refresh",
                        selected = insight == null,
                        leadingIcon = Icons.Rounded.Refresh,
                        onClick = onRefresh
                    )
                }
            }
            Text(
                text = insight?.summary
                    ?: "Tap Get Tips for progressive-overload targets tailored to your recent sets.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactWeeklyVolumeStrip(
    volumes: List<MuscleVolumeSummary>,
    onOpenVolume: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val completed = volumes.sumOf { it.completedSets }
    val target = volumes.sumOf { it.targetSets }.coerceAtLeast(1)
    val lagging = volumes.filter { it.isLagging }
        .maxByOrNull { it.targetSets - it.completedSets }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BodyTokens.TonalCornerRadius))
            .clickable(onClick = onOpenVolume)
            .minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Weekly Volume • $completed / $target sets",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (completed > 0 && lagging != null) {
                            "${lagging.muscleGroup} needs ${(lagging.targetSets - lagging.completedSets).coerceAtLeast(1)} more sets"
                        } else {
                            "Tap to view muscle-group breakdown"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (completed > 0 && lagging != null) {
                            fitness.partialAmber
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open weekly volume",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WorkoutExerciseRowCard(
    exercise: ExerciseTemplateEntity,
    preferFemalePhotos: Boolean,
    aiSuggestion: WorkoutSuggestionItem?,
    onOpenGuide: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    var menuExpanded by remember { mutableStateOf(false) }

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
                ExerciseThumbnail(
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
                        Text(
                            text = "${exercise.targetSets} × ${exercise.targetReps}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${exercise.restSeconds}s • ${exercise.muscleGroup}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box {
                    BodyHeaderIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "Exercise options",
                        onClick = { menuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Form Guide") },
                            leadingIcon = { Icon(Icons.Rounded.PlayCircleOutline, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onOpenGuide()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit Exercise") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Delete Exercise",
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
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
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = fitness.hitGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = aiSuggestion.detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = aiSuggestion.actionBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = fitness.hitGreen
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseThumbnail(
    exerciseName: String,
    preferFemalePhotos: Boolean
) {
    val context = LocalContext.current
    val guide = remember(exerciseName) { ExerciseGuideCatalog.findGuide(exerciseName) }
    val useFemale = remember(exerciseName, preferFemalePhotos) {
        ExerciseGuideCatalog.shouldUseFemalePhoto(exerciseName, preferFemalePhotos)
    }

    // Fix female-mode fallback bug: if femaleAssetPath is null, fall back to exercises/$assetFolder/0.jpg
    val assetPath = remember(guide.id, useFemale) {
        val femalePath = if (useFemale) guide.femaleAssetPath else null
        femalePath ?: guide.assetFolder?.let { "exercises/$it/0.jpg" }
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
            .clip(RoundedCornerShape(12.dp))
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

private fun dayShortLabel(dayOfWeek: Int): String =
    DayOfWeek.of(dayOfWeek.coerceIn(1, 7)).getDisplayName(TextStyle.SHORT, Locale.getDefault())

private fun dayFullLabel(dayOfWeek: Int): String =
    DayOfWeek.of(dayOfWeek.coerceIn(1, 7)).getDisplayName(TextStyle.FULL, Locale.getDefault())
