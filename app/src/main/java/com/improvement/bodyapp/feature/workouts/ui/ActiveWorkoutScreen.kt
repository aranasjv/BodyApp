package com.improvement.bodyapp.feature.workouts.ui

import android.content.Intent
import android.net.Uri
import androidx.annotation.VisibleForTesting
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.improvement.bodyapp.core.designsystem.EmptyStatePanel
import com.improvement.bodyapp.data.guides.ExerciseGuideCatalog
import com.improvement.bodyapp.domain.ExerciseEffort
import com.improvement.bodyapp.domain.UnitConverter
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutSuggestionItem
import com.improvement.bodyapp.ui.components.BodyCard
import com.improvement.bodyapp.ui.components.BodyFilterPill
import com.improvement.bodyapp.ui.components.BodyHeaderIconButton
import com.improvement.bodyapp.ui.components.BodyPrimaryButton
import com.improvement.bodyapp.ui.components.BodySecondaryTonalButton
import com.improvement.bodyapp.ui.theme.BodyTokens
import com.improvement.bodyapp.ui.theme.fitnessColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import kotlin.math.abs

@Composable
fun ActiveWorkoutRoute(
    onFinishedOrDiscarded: (String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ActiveWorkoutViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ActiveWorkoutEffect.ShowSnackbar -> snackbarHostState.showSnackbar(effect.message)
                is ActiveWorkoutEffect.WorkoutSaved -> onFinishedOrDiscarded(effect.summaryMessage)
                ActiveWorkoutEffect.WorkoutDiscarded -> onFinishedOrDiscarded("Workout discarded")
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        ActiveWorkoutScreen(
            uiState = uiState,
            restTimerStateFlow = viewModel.restTimerState,
            onEvent = viewModel::onEvent,
            onOpenExternalUrl = { url ->
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 72.dp, start = 16.dp, end = 16.dp)
        )
    }
}

@VisibleForTesting
@Composable
fun ActiveWorkoutScreen(
    uiState: ActiveWorkoutUiState,
    restTimerStateFlow: StateFlow<RestTimerState>,
    onEvent: (ActiveWorkoutUiEvent) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val active = uiState as? ActiveWorkoutUiState.Active ?: return
    val session = active.session
    val unitLabel = if (active.unitSystem == UnitSystem.METRIC) "kg" else "lbs"
    val volumeLabel = UnitConverter.formatWeight(session.completedVolumeKg, active.unitSystem)

    var showDiscardDialog by remember { mutableStateOf(false) }
    var showAddExerciseSheet by remember { mutableStateOf(false) }
    var showNotesSheet by remember { mutableStateOf(false) }
    var showFinishSheet by remember { mutableStateOf(false) }
    var guideExercise by remember { mutableStateOf<ActiveExerciseItem?>(null) }

    val suggestionsByName = remember(active.coachInsight) {
        active.coachInsight?.suggestions
            ?.associateBy { it.exerciseName.trim().lowercase() }
            .orEmpty()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ActiveWorkoutTopBar(
                title = session.title,
                startedAtMillis = session.startedAtMillis,
                volumeLabel = volumeLabel,
                completedSets = session.completedSetCount,
                totalSets = session.totalSetCount,
                onMinimize = { onEvent(ActiveWorkoutUiEvent.Minimize) },
                onOpenNotes = { showNotesSheet = true },
                onStartRest = { onEvent(ActiveWorkoutUiEvent.StartManualRestTimer(90)) },
                onRequestDiscard = { showDiscardDialog = true }
            )
        },
        bottomBar = {
            ActiveWorkoutBottomDock(
                restTimerStateFlow = restTimerStateFlow,
                onAdjustRest = { onEvent(ActiveWorkoutUiEvent.AdjustRestTimer(it)) },
                onSkipRest = { onEvent(ActiveWorkoutUiEvent.SkipRestTimer) },
                onAddExercise = { showAddExerciseSheet = true },
                onRequestFinish = { showFinishSheet = true }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (session.exercises.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.FitnessCenter,
                        title = "Quick Empty Workout",
                        subtitle = "Tap + Exercise below to add your first movement and start logging sets.",
                        actionLabel = "Add First Exercise",
                        onAction = { showAddExerciseSheet = true }
                    )
                }
            } else {
                items(
                    items = session.exercises,
                    key = { it.id }
                ) { exercise ->
                    ActiveExerciseCardItem(
                        exercise = exercise,
                        unitSystem = active.unitSystem,
                        unitLabel = unitLabel,
                        aiSuggestion = suggestionsByName[exercise.exerciseName.trim().lowercase()],
                        onUpdateSet = { setId, kg, reps ->
                            onEvent(ActiveWorkoutUiEvent.UpdateSet(exercise.id, setId, kg, reps))
                        },
                        onStepWeight = { setId, delta ->
                            onEvent(ActiveWorkoutUiEvent.StepSetWeight(exercise.id, setId, delta))
                        },
                        onToggleSetCompleted = { setId ->
                            onEvent(ActiveWorkoutUiEvent.ToggleSetCompleted(exercise.id, setId))
                        },
                        onAddSet = { onEvent(ActiveWorkoutUiEvent.AddSet(exercise.id)) },
                        onRemoveSet = { setId -> onEvent(ActiveWorkoutUiEvent.RemoveSet(exercise.id, setId)) },
                        onSetEffort = { effort -> onEvent(ActiveWorkoutUiEvent.SetEffort(exercise.id, effort)) },
                        onApplyAiTip = { badge -> onEvent(ActiveWorkoutUiEvent.ApplyAiSuggestion(exercise.id, badge)) },
                        onOpenGuide = { guideExercise = exercise },
                        onRemoveExercise = { onEvent(ActiveWorkoutUiEvent.RemoveExercise(exercise.id)) }
                    )
                }
            }

            if (session.notes.isNotBlank()) {
                item {
                    Surface(
                        onClick = { showNotesSheet = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Workout Notes",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = session.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddExerciseSheet) {
        AddActiveExerciseSheet(
            onDismiss = { showAddExerciseSheet = false },
            onAdd = { name, muscleGroup ->
                onEvent(ActiveWorkoutUiEvent.AddExercise(name, muscleGroup))
                showAddExerciseSheet = false
            }
        )
    }

    if (showNotesSheet) {
        WorkoutNotesSheet(
            initialNotes = session.notes,
            onSave = { updated ->
                onEvent(ActiveWorkoutUiEvent.UpdateNotes(updated))
                showNotesSheet = false
            },
            onDismiss = { showNotesSheet = false }
        )
    }

    if (showFinishSheet) {
        FinishWorkoutSummarySheet(
            session = session,
            unitSystem = active.unitSystem,
            onKeepTraining = { showFinishSheet = false },
            onConfirmSave = {
                showFinishSheet = false
                onEvent(ActiveWorkoutUiEvent.ConfirmFinishWorkout)
            }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard Active Workout?") },
            text = { Text("All ${session.completedSetCount} completed sets in this session will be lost.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardDialog = false
                        onEvent(ActiveWorkoutUiEvent.ConfirmDiscardWorkout)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Keep Training")
                }
            }
        )
    }

    guideExercise?.let { ex ->
        val guide = remember(ex.exerciseName) { ExerciseGuideCatalog.findGuide(ex.exerciseName) }
        val useFemale = remember(ex.exerciseName, active.preferFemalePhotos) {
            ExerciseGuideCatalog.shouldUseFemalePhoto(ex.exerciseName, active.preferFemalePhotos)
        }
        ExerciseGuideSheet(
            exerciseName = ex.exerciseName,
            muscleGroup = ex.muscleGroup,
            targetReps = "${ex.sets.size} × ${ex.targetReps}",
            restSeconds = ex.restSeconds,
            guide = guide,
            useFemaleMode = useFemale,
            onOpenExternalUrl = onOpenExternalUrl,
            onDismiss = { guideExercise = null }
        )
    }
}

/**
 * Isolated top bar holding its own 1Hz elapsed clock so ticks never recompose the exercise list.
 */
@Composable
private fun ActiveWorkoutTopBar(
    title: String,
    startedAtMillis: Long,
    volumeLabel: String,
    completedSets: Int,
    totalSets: Int,
    onMinimize: () -> Unit,
    onOpenNotes: () -> Unit,
    onStartRest: () -> Unit,
    onRequestDiscard: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    var menuExpanded by remember { mutableStateOf(false) }
    var elapsedSeconds by remember(startedAtMillis) {
        mutableLongStateOf(((System.currentTimeMillis() - startedAtMillis) / 1000L).coerceAtLeast(0L))
    }

    LaunchedEffect(startedAtMillis) {
        while (true) {
            elapsedSeconds = ((System.currentTimeMillis() - startedAtMillis) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BodyHeaderIconButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Minimize workout",
                    onClick = onMinimize
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = fitness.workoutBlue
                        )
                        Text(
                            text = "${formatElapsed(elapsedSeconds)} • $completedSets/$totalSets sets • $volumeLabel",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = fitness.workoutBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box {
                    BodyHeaderIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "Workout options",
                        onClick = { menuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Workout Notes") },
                            leadingIcon = { Icon(Icons.Rounded.EditNote, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onOpenNotes()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Start 90s Rest Timer") },
                            leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onStartRest()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Discard Workout",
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
                                onRequestDiscard()
                            }
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        }
    }
}

/**
 * Sticky thumb-zone bottom dock with isolated 1Hz RestTimerState collection + primary Finish CTA.
 */
@Composable
private fun ActiveWorkoutBottomDock(
    restTimerStateFlow: StateFlow<RestTimerState>,
    onAdjustRest: (Int) -> Unit,
    onSkipRest: () -> Unit,
    onAddExercise: () -> Unit,
    onRequestFinish: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Only this composable subscribes to the 1Hz restTimerStateFlow
            RestTimerDock(
                restTimerStateFlow = restTimerStateFlow,
                onAdjustRest = onAdjustRest,
                onSkipRest = onSkipRest
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BodySecondaryTonalButton(
                    onClick = onAddExercise,
                    modifier = Modifier
                        .weight(0.95f)
                        .height(BodyTokens.PrimaryCtaHeight)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(BodyTokens.ButtonIconSize)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Exercise",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                BodyPrimaryButton(
                    onClick = onRequestFinish,
                    modifier = Modifier.weight(1.35f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(BodyTokens.ButtonIconSize)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Finish Workout",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RestTimerDock(
    restTimerStateFlow: StateFlow<RestTimerState>,
    onAdjustRest: (Int) -> Unit,
    onSkipRest: () -> Unit
) {
    val timer by restTimerStateFlow.collectAsState()
    val accent = MaterialTheme.fitnessColors.workoutBlue

    AnimatedVisibility(
        visible = timer.isVisible,
        enter = expandVertically(),
        exit = shrinkVertically()
    ) {
        val safeTotal = timer.totalSeconds.coerceAtLeast(1)
        val progress = (timer.remainingSeconds.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent.copy(alpha = 0.10f))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = formatCountdown(timer.remainingSeconds),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BodyFilterPill(
                        label = "-15s",
                        selected = false,
                        onClick = { onAdjustRest(-15) }
                    )
                    BodyFilterPill(
                        label = "+15s",
                        selected = false,
                        onClick = { onAdjustRest(15) }
                    )
                    BodyFilterPill(
                        label = "Skip",
                        selected = true,
                        onClick = onSkipRest
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape),
                color = accent,
                trackColor = accent.copy(alpha = 0.2f),
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveExerciseCardItem(
    exercise: ActiveExerciseItem,
    unitSystem: UnitSystem,
    unitLabel: String,
    aiSuggestion: WorkoutSuggestionItem?,
    onUpdateSet: (setId: String, weightKg: Double, reps: Int) -> Unit,
    onStepWeight: (setId: String, deltaDisplayUnits: Double) -> Unit,
    onToggleSetCompleted: (setId: String) -> Unit,
    onAddSet: () -> Unit,
    onRemoveSet: (setId: String) -> Unit,
    onSetEffort: (ExerciseEffort) -> Unit,
    onApplyAiTip: (String) -> Unit,
    onOpenGuide: () -> Unit,
    onRemoveExercise: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    var menuExpanded by remember { mutableStateOf(false) }
    val weightStep = if (unitSystem == UnitSystem.METRIC) 2.5 else 5.0

    BodyCard(contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Exercise header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = exercise.exerciseName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val historyText = exercise.historyHint?.let { hint ->
                        " • Last ${UnitConverter.formatWeight(hint.lastWeightKg, unitSystem)} × ${hint.lastReps}"
                    }.orEmpty()
                    Text(
                        text = "${exercise.muscleGroup} • ${exercise.sets.size}×${exercise.targetReps}$historyText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BodyHeaderIconButton(
                        icon = Icons.Rounded.PlayCircleOutline,
                        contentDescription = "Open form guide",
                        onClick = onOpenGuide,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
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
                                text = {
                                    Text(
                                        text = "Remove Exercise",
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
                                    onRemoveExercise()
                                }
                            )
                        }
                    }
                }
            }

            // Inline AI progression tip with 1-tap 32dp Apply chip
            aiSuggestion?.let { tip ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(fitness.hitGreen.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = fitness.hitGreen,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${tip.actionBadge}: ${tip.detail}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    BodyFilterPill(
                        label = "Apply",
                        selected = true,
                        onClick = { onApplyAiTip(tip.actionBadge) }
                    )
                }
            }

            // Column headers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Set",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(26.dp),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Weight ($unitLabel)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1.35f),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Reps",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.65f),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Done",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(44.dp),
                    textAlign = TextAlign.Center
                )
            }

            // Flat set rows (no nested bordered containers)
            exercise.sets.forEach { set ->
                FlatActiveSetRow(
                    set = set,
                    unitSystem = unitSystem,
                    weightStep = weightStep,
                    canRemove = exercise.sets.size > 1,
                    onUpdate = { kg, reps -> onUpdateSet(set.id, kg, reps) },
                    onStepWeight = { delta -> onStepWeight(set.id, delta) },
                    onToggleCompleted = { onToggleSetCompleted(set.id) },
                    onRemove = { onRemoveSet(set.id) }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            // Footer controls: 38dp + Add Set + clean Effort pills row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BodySecondaryTonalButton(
                    onClick = onAddSet,
                    pillShape = true
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Set", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }

                if (exercise.sets.any { it.isNewPr }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "New PR",
                            tint = fitness.prGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "NEW PR",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = fitness.prGold
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Effort",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 2.dp)
                )
                ExerciseEffort.entries.forEach { option ->
                    BodyFilterPill(
                        label = option.label,
                        selected = exercise.effort == option,
                        onClick = { onSetEffort(option) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FlatActiveSetRow(
    set: ActiveSetItem,
    unitSystem: UnitSystem,
    weightStep: Double,
    canRemove: Boolean,
    onUpdate: (weightKg: Double, reps: Int) -> Unit,
    onStepWeight: (deltaDisplayUnits: Double) -> Unit,
    onToggleCompleted: () -> Unit,
    onRemove: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    var weightFocused by remember { mutableStateOf(false) }
    var repsFocused by remember { mutableStateOf(false) }

    var weightText by remember(set.id, unitSystem) {
        mutableStateOf(formatWeightInput(UnitConverter.kgToDisplay(set.weightKg, unitSystem)))
    }
    var repsText by remember(set.id) {
        mutableStateOf(if (set.reps > 0) set.reps.toString() else "")
    }

    LaunchedEffect(set.weightKg, unitSystem) {
        if (!weightFocused) {
            val expected = UnitConverter.kgToDisplay(set.weightKg, unitSystem)
            val parsed = weightText.toDoubleOrNull() ?: 0.0
            if (abs(parsed - expected) > 0.05) {
                weightText = formatWeightInput(expected)
            }
        }
    }
    LaunchedEffect(set.reps) {
        if (!repsFocused) {
            val parsed = repsText.toIntOrNull() ?: 0
            if (parsed != set.reps) {
                repsText = if (set.reps > 0) set.reps.toString() else ""
            }
        }
    }

    val rowBg = when {
        set.isNewPr -> fitness.prGold.copy(alpha = 0.14f)
        set.isCompleted -> fitness.hitGreen.copy(alpha = 0.12f)
        else -> MaterialTheme.colorScheme.surfaceContainer
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(rowBg)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Set index (tap to remove if >1 set and not completed? No, keep dedicated tiny overflow or safe remove)
        Text(
            text = set.setNumber.toString(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (set.isCompleted) fitness.hitGreen else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(24.dp)
        )

        // Weight stepper cluster: [36dp -] [compact field] [36dp +] inside 48dp hit-boxes
        Row(
            modifier = Modifier.weight(1.35f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            BodyHeaderIconButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Decrease weight",
                onClick = { onStepWeight(-weightStep) }
            )
            CompactNumericField(
                value = weightText,
                placeholder = "0",
                keyboardType = KeyboardType.Decimal,
                onFocusChange = { weightFocused = it },
                onValueChange = { raw ->
                    val filtered = sanitizeDecimalInput(raw)
                    weightText = filtered
                    val parsed = filtered.toDoubleOrNull()
                    if (parsed != null) {
                        onUpdate(UnitConverter.displayToKg(parsed, unitSystem), set.reps)
                    } else if (filtered.isEmpty()) {
                        onUpdate(0.0, set.reps)
                    }
                },
                modifier = Modifier.weight(1f)
            )
            BodyHeaderIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Increase weight",
                onClick = { onStepWeight(weightStep) }
            )
        }

        // Reps compact input
        CompactNumericField(
            value = repsText,
            placeholder = "0",
            keyboardType = KeyboardType.Number,
            onFocusChange = { repsFocused = it },
            onValueChange = { raw ->
                val filtered = raw.filter(Char::isDigit).take(3)
                repsText = filtered
                onUpdate(set.weightKg, filtered.toIntOrNull() ?: 0)
            },
            modifier = Modifier.weight(0.65f)
        )

        // 36dp Check toggle inside 48dp hit-box
        BodyHeaderIconButton(
            icon = Icons.Rounded.Check,
            contentDescription = if (set.isCompleted) "Mark set incomplete" else "Complete set",
            onClick = onToggleCompleted,
            containerColor = when {
                set.isNewPr -> fitness.prGold
                set.isCompleted -> fitness.hitGreen
                else -> MaterialTheme.colorScheme.surfaceContainerHighest
            },
            contentColor = if (set.isCompleted) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )

        if (canRemove && !set.isCompleted) {
            BodyHeaderIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Remove set ${set.setNumber}",
                onClick = onRemove,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CompactNumericField(
    value: String,
    placeholder: String,
    keyboardType: KeyboardType,
    onFocusChange: (Boolean) -> Unit,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { onFocusChange(it.isFocused) },
            decorationBox = { inner ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            textAlign = TextAlign.Center
                        )
                    }
                    inner()
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkoutNotesSheet(
    initialNotes: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(initialNotes) { mutableStateOf(initialNotes) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Workout Notes",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                BodyHeaderIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close notes",
                    onClick = onDismiss
                )
            }

            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("Session Notes") },
                placeholder = { Text("Energy, form cues, equipment adjustments, PR thoughts...") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BodySecondaryTonalButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
                BodyPrimaryButton(
                    onClick = { onSave(draft) },
                    modifier = Modifier.weight(1.3f)
                ) {
                    Text("Save Notes", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FinishWorkoutSummarySheet(
    session: ActiveWorkoutSessionUi,
    unitSystem: UnitSystem,
    onKeepTraining: () -> Unit,
    onConfirmSave: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val durationSec = ((System.currentTimeMillis() - session.startedAtMillis) / 1000L).coerceAtLeast(0L)
    val uncompleted = (session.totalSetCount - session.completedSetCount).coerceAtLeast(0)
    val volumeLabel = UnitConverter.formatWeight(session.completedVolumeKg, unitSystem)

    ModalBottomSheet(
        onDismissRequest = onKeepTraining,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Finish Workout?",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BodyHeaderIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Keep training",
                    onClick = onKeepTraining
                )
            }

            // Flat 3-metric summary strip
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SummaryStat("Duration", formatElapsed(durationSec), Modifier.weight(1f))
                    SummaryStat("Sets", "${session.completedSetCount} / ${session.totalSetCount}", Modifier.weight(1f))
                    SummaryStat("Volume", volumeLabel, Modifier.weight(1f))
                }
            }

            if (session.prCount > 0) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                    color = fitness.prGold.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = fitness.prGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${session.prCount} new Personal Record${if (session.prCount == 1) "" else "s"} logged in this session!",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (session.completedSetCount == 0) {
                Text(
                    text = "No sets are marked complete yet. Mark sets with the check button before saving, or save anyway as an empty log.",
                    style = MaterialTheme.typography.bodySmall,
                    color = fitness.partialAmber
                )
            } else if (uncompleted > 0) {
                Text(
                    text = "$uncompleted uncompleted set${if (uncompleted == 1) "" else "s"} will be skipped when saving.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BodySecondaryTonalButton(
                    onClick = onKeepTraining,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Keep Training", fontWeight = FontWeight.SemiBold)
                }
                BodyPrimaryButton(
                    onClick = onConfirmSave,
                    modifier = Modifier.weight(1.3f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(BodyTokens.ButtonIconSize)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Workout", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun sanitizeDecimalInput(raw: String): String {
    val sb = StringBuilder()
    var seenDot = false
    for (ch in raw) {
        if (ch.isDigit()) {
            sb.append(ch)
        } else if (ch == '.' && !seenDot) {
            seenDot = true
            sb.append(ch)
        }
        if (sb.length >= 6) break
    }
    return sb.toString()
}

private fun formatWeightInput(value: Double): String {
    if (value <= 0.0) return ""
    val rounded = kotlin.math.round(value * 10.0) / 10.0
    return if (rounded % 1.0 == 0.0) {
        rounded.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", rounded)
    }
}

private fun formatCountdown(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
}

private fun formatElapsed(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val h = safe / 3600L
    val m = (safe % 3600L) / 60L
    val s = safe % 60L
    return if (h > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}
