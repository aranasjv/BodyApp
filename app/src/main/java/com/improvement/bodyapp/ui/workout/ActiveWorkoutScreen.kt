package com.improvement.bodyapp.ui.workout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.domain.ActiveExerciseUi
import com.improvement.bodyapp.domain.ActiveSetUi
import com.improvement.bodyapp.domain.ActiveWorkoutState
import com.improvement.bodyapp.domain.ExerciseEffort
import com.improvement.bodyapp.domain.ExerciseHistoryHint
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitConverter
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutSuggestionItem
import com.improvement.bodyapp.ui.BodyAppViewModel
import com.improvement.bodyapp.ui.theme.FitnessColors
import com.improvement.bodyapp.ui.theme.fitnessColors
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs

@Composable
fun ActiveWorkoutScreen(
    activeWorkout: ActiveWorkoutState,
    unitSystem: UnitSystem,
    viewModel: BodyAppViewModel,
    onMinimize: () -> Unit,
    coachInsight: WorkoutCoachInsight? = null,
    themeMode: ThemeMode = ThemeMode.LIGHT,
    preferFemalePhotos: Boolean = false,
    modifier: Modifier = Modifier
) {
    val fitness = MaterialTheme.fitnessColors
    var elapsedSeconds by remember(activeWorkout.startedAtMillis) {
        mutableLongStateOf(((System.currentTimeMillis() - activeWorkout.startedAtMillis) / 1000L).coerceAtLeast(0L))
    }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var guideExercise by remember { mutableStateOf<ActiveExerciseUi?>(null) }

    LaunchedEffect(activeWorkout.startedAtMillis) {
        while (true) {
            elapsedSeconds = ((System.currentTimeMillis() - activeWorkout.startedAtMillis) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    val unitLabel = if (unitSystem == UnitSystem.METRIC) "kg" else "lbs"
    val completedVolumeKg = remember(activeWorkout.exercises) {
        activeWorkout.exercises.sumOf { ex ->
            ex.sets.filter { it.isCompleted }.sumOf { it.weightKg * it.reps }
        }
    }
    val volumeLabel = UnitConverter.formatWeight(completedVolumeKg, unitSystem)
    val suggestionsByExercise = remember(coachInsight) {
        coachInsight?.suggestions
            ?.associateBy { it.exerciseName.trim().lowercase() }
            .orEmpty()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            Surface(
                tonalElevation = 2.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(onClick = onMinimize) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Minimize workout"
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeWorkout.title,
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
                                        text = "${formatElapsedDuration(elapsedSeconds)} • $volumeLabel vol",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = fitness.workoutBlue
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TextButton(
                                onClick = { showDiscardDialog = true },
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Text("Discard")
                            }
                            Button(
                                onClick = { viewModel.finishActiveWorkout() },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text("Finish", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = activeWorkout.restTotalSeconds > 0 || activeWorkout.isRestRunning
                    ) {
                        RestTimerBanner(
                            remainingSeconds = activeWorkout.restRemainingSeconds,
                            totalSeconds = activeWorkout.restTotalSeconds,
                            onSubtract15 = { viewModel.addRestSeconds(-15) },
                            onAdd15 = { viewModel.addRestSeconds(15) },
                            onSkip = { viewModel.skipRestTimer() }
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (activeWorkout.exercises.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FitnessCenter,
                                contentDescription = null,
                                tint = fitness.workoutBlue,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Quick Empty Workout",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tap \"Add Exercise\" below to build your session on the fly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = activeWorkout.exercises,
                    key = { idx, ex -> "${idx}_${ex.exerciseName}" }
                ) { exerciseIndex, exercise ->
                    ActiveExerciseCard(
                        exercise = exercise,
                        exerciseIndex = exerciseIndex,
                        unitSystem = unitSystem,
                        unitLabel = unitLabel,
                        themeMode = themeMode,
                        aiSuggestion = suggestionsByExercise[exercise.exerciseName.trim().lowercase()],
                        onUpdateSet = { setIndex, weightKg, reps ->
                            viewModel.updateActiveSet(exerciseIndex, setIndex, weightKg, reps)
                        },
                        onToggleSetCompleted = { setIndex ->
                            viewModel.toggleActiveSetCompleted(exerciseIndex, setIndex)
                        },
                        onSetEffort = { effort ->
                            viewModel.setActiveExerciseEffort(exerciseIndex, effort)
                        },
                        onAddSet = { viewModel.addSetToActiveExercise(exerciseIndex) },
                        onOpenGuide = { guideExercise = exercise }
                    )
                }
            }

            item {
                OutlinedButton(
                    onClick = { showAddExerciseDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Exercise")
                }
            }

            item {
                OutlinedTextField(
                    value = activeWorkout.notes,
                    onValueChange = { viewModel.updateActiveWorkoutNotes(it) },
                    label = { Text("Workout Notes") },
                    placeholder = { Text("How did the session feel? Energy, cues, PR thoughts...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard Workout?") },
            text = { Text("All logged sets in this active session will be lost.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardDialog = false
                        viewModel.discardActiveWorkout()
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
                    Text("Keep Going")
                }
            }
        )
    }

    if (showAddExerciseDialog) {
        AddActiveExerciseDialog(
            onDismiss = { showAddExerciseDialog = false },
            onAdd = { name, muscleGroup ->
                viewModel.addExerciseToActiveWorkout(name, muscleGroup)
                showAddExerciseDialog = false
            }
        )
    }

    guideExercise?.let { exercise ->
        ExerciseGuideSheet(
            exerciseName = exercise.exerciseName,
            targetSummary = "${exercise.sets.size} × ${exercise.targetReps}",
            restSeconds = exercise.restSeconds,
            preferFemalePhotos = preferFemalePhotos,
            onDismiss = { guideExercise = null }
        )
    }
}

@Composable
private fun RestTimerBanner(
    remainingSeconds: Int,
    totalSeconds: Int,
    onSubtract15: () -> Unit,
    onAdd15: () -> Unit,
    onSkip: () -> Unit
) {
    val accent = MaterialTheme.fitnessColors.workoutBlue
    val safeTotal = totalSeconds.coerceAtLeast(1)
    val progress = (remainingSeconds.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(accent.copy(alpha = 0.12f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Auto Rest Timer",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatCountdown(remainingSeconds),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalButton(
                    onClick = onSubtract15,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("-15s", style = MaterialTheme.typography.labelMedium)
                }
                FilledTonalButton(
                    onClick = onAdd15,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("+15s", style = MaterialTheme.typography.labelMedium)
                }
                TextButton(
                    onClick = onSkip,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("Skip", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accent,
            trackColor = accent.copy(alpha = 0.2f),
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun ActiveExerciseCard(
    exercise: ActiveExerciseUi,
    exerciseIndex: Int,
    unitSystem: UnitSystem,
    unitLabel: String,
    themeMode: ThemeMode,
    aiSuggestion: WorkoutSuggestionItem?,
    onUpdateSet: (setIndex: Int, weightKg: Double, reps: Int) -> Unit,
    onToggleSetCompleted: (setIndex: Int) -> Unit,
    onSetEffort: (ExerciseEffort) -> Unit,
    onAddSet: () -> Unit,
    onOpenGuide: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.exerciseName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = exercise.muscleGroup,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "${exercise.sets.size} × ${exercise.targetReps}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (exercise.restSeconds > 0) {
                            Text(
                                text = "• ${exercise.restSeconds}s rest",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                FilledTonalButton(
                    onClick = onOpenGuide,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircleOutline,
                        contentDescription = "Form video guide",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Guide", style = MaterialTheme.typography.labelMedium)
                }
            }

            exercise.historyHint?.let { hint ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val lastW = UnitConverter.formatWeight(hint.lastWeightKg, unitSystem)
                    val bestW = UnitConverter.formatWeight(hint.bestWeightKg, unitSystem)
                    Text(
                        text = "Last: $lastW × ${hint.lastReps} • Best: $bestW",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            aiSuggestion?.let { tip ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = fitness.hitGreen.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = fitness.hitGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${tip.actionBadge}: ${tip.detail}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (themeMode == ThemeMode.PINK) Color(0xFF9D174D) else MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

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
                    modifier = Modifier.width(34.dp),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Weight ($unitLabel)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Reps",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.8f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Done",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(44.dp),
                    textAlign = TextAlign.Center
                )
            }

            exercise.sets.forEachIndexed { setIndex, set ->
                ActiveSetRow(
                    set = set,
                    historyHint = exercise.historyHint,
                    exerciseKey = "${exerciseIndex}_${set.setNumber}",
                    unitSystem = unitSystem,
                    onUpdate = { weightKg, reps -> onUpdateSet(setIndex, weightKg, reps) },
                    onToggleCompleted = { onToggleSetCompleted(setIndex) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onAddSet) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Set")
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "Effort:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ExerciseEffort.entries.forEach { effortOption ->
                        val selected = exercise.effort == effortOption
                        Surface(
                            onClick = { onSetEffort(effortOption) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.24f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ) {
                            Text(
                                text = effortOption.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveSetRow(
    set: ActiveSetUi,
    historyHint: ExerciseHistoryHint?,
    exerciseKey: String,
    unitSystem: UnitSystem,
    onUpdate: (weightKg: Double, reps: Int) -> Unit,
    onToggleCompleted: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors
    var weightFocused by remember { mutableStateOf(false) }
    var repsFocused by remember { mutableStateOf(false) }

    var weightText by remember(exerciseKey, unitSystem) {
        mutableStateOf(formatWeightInput(UnitConverter.kgToDisplay(set.weightKg, unitSystem)))
    }
    var repsText by remember(exerciseKey) {
        mutableStateOf(if (set.reps > 0) set.reps.toString() else "")
    }

    LaunchedEffect(set.weightKg, unitSystem) {
        if (!weightFocused) {
            val expected = UnitConverter.kgToDisplay(set.weightKg, unitSystem)
            val currentParsed = weightText.toDoubleOrNull() ?: 0.0
            if (abs(currentParsed - expected) > 0.05) {
                weightText = formatWeightInput(expected)
            }
        }
    }
    LaunchedEffect(set.reps) {
        if (!repsFocused) {
            val currentParsed = repsText.toIntOrNull() ?: 0
            if (currentParsed != set.reps) {
                repsText = if (set.reps > 0) set.reps.toString() else ""
            }
        }
    }

    val rowBackground = when {
        set.isNewPr -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        set.isCompleted -> fitness.hitGreen.copy(alpha = 0.10f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(rowBackground)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(34.dp)
            ) {
                Text(
                    text = set.setNumber.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            OutlinedTextField(
                value = weightText,
                onValueChange = { raw ->
                    val filtered = sanitizeDecimalInput(raw)
                    weightText = filtered
                    val parsed = filtered.toDoubleOrNull()
                    if (parsed != null) {
                        val kg = UnitConverter.displayToKg(parsed, unitSystem)
                        onUpdate(kg, set.reps)
                    } else if (filtered.isEmpty()) {
                        onUpdate(0.0, set.reps)
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                placeholder = { Text("0") },
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { weightFocused = it.isFocused }
            )

            Spacer(modifier = Modifier.width(8.dp))

            OutlinedTextField(
                value = repsText,
                onValueChange = { raw ->
                    val filtered = raw.filter(Char::isDigit).take(4)
                    repsText = filtered
                    val parsed = filtered.toIntOrNull() ?: 0
                    onUpdate(set.weightKg, parsed)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                placeholder = { Text("0") },
                modifier = Modifier
                    .weight(0.8f)
                    .onFocusChanged { repsFocused = it.isFocused }
            )

            Spacer(modifier = Modifier.width(8.dp))

            FilledIconToggleButton(
                checked = set.isCompleted,
                onCheckedChange = { onToggleCompleted() },
                colors = IconButtonDefaults.filledIconToggleButtonColors(
                    checkedContainerColor = if (set.isNewPr) MaterialTheme.colorScheme.primary else fitness.hitGreen,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                ),
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = if (set.isCompleted) "Set completed" else "Mark set complete"
                )
            }
        }

        if (set.isNewPr || historyHint != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 40.dp, end = 4.dp)
            ) {
                Text(
                    text = if (historyHint != null) {
                        "Prev: ${UnitConverter.formatWeight(historyHint.lastWeightKg, unitSystem)} × ${historyHint.lastReps}"
                    } else {
                        ""
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (set.isNewPr) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = "New Personal Record",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "NEW PR",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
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
        if (sb.length >= 7) break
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
    val m = safe / 60
    val s = safe % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

private fun formatElapsedDuration(totalSeconds: Long): String {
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
