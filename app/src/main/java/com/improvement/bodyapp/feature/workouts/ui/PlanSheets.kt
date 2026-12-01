package com.improvement.bodyapp.feature.workouts.ui

import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.core.designsystem.EmptyStatePanel
import com.improvement.bodyapp.data.local.ExerciseTemplateEntity
import com.improvement.bodyapp.data.local.WorkoutPlanEntity
import com.improvement.bodyapp.domain.MuscleVolumeSummary
import com.improvement.bodyapp.domain.SplitType
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.WorkoutPlanWithDays
import com.improvement.bodyapp.ui.components.BodyFilterPill
import com.improvement.bodyapp.ui.components.BodyHeaderIconButton
import com.improvement.bodyapp.ui.components.BodyPrimaryButton
import com.improvement.bodyapp.ui.components.BodySecondaryTonalButton
import com.improvement.bodyapp.ui.theme.BodyAppTheme
import com.improvement.bodyapp.ui.theme.BodyTokens
import com.improvement.bodyapp.ui.theme.fitnessColors
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/**
 * Single unified muscle-group taxonomy shared across template editing and active-workout additions.
 */
val StandardMuscleGroups: List<String> = listOf(
    "Chest",
    "Back",
    "Shoulders",
    "Quads",
    "Hamstrings",
    "Glutes",
    "Biceps",
    "Triceps",
    "Calves",
    "Core",
    "Cardio"
)

val RestTimerPresetSeconds: List<Int> = listOf(60, 90, 120, 180)

private fun dayOfWeekShortName(dayOfWeek: Int): String =
    DayOfWeek.of(dayOfWeek.coerceIn(1, 7)).getDisplayName(TextStyle.SHORT, Locale.getDefault())

/**
 * Shared keyboard-safe sheet shell: sticky header, scrollable middle body, sticky bottom footer
 * with navigation bar + IME insets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkoutFormBottomSheet(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier
    ) {
        WorkoutFormSheetBody(
            title = title,
            subtitle = subtitle,
            onDismiss = onDismiss,
            footer = footer,
            content = content
        )
    }
}

@Composable
private fun WorkoutFormSheetBody(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    footer: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            BodyHeaderIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Close",
                onClick = onDismiss
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            footer()
        }
    }
}

// -----------------------------------------------------------------------------
// 1. CreatePlanSheet
// -----------------------------------------------------------------------------

@Composable
fun CreatePlanSheet(
    onDismiss: () -> Unit,
    onCreate: (name: String, splitType: SplitType, description: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var splitType by remember { mutableStateOf(SplitType.CUSTOM) }
    var attemptedSubmit by remember { mutableStateOf(false) }

    val nameError = attemptedSubmit && name.isBlank()

    WorkoutFormBottomSheet(
        title = "Create Workout Plan",
        subtitle = "Build a custom training split",
        onDismiss = onDismiss,
        modifier = modifier,
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BodySecondaryTonalButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
                BodyPrimaryButton(
                    onClick = {
                        val cleanName = name.trim()
                        if (cleanName.isNotEmpty()) {
                            onCreate(cleanName, splitType, description.trim())
                        } else {
                            attemptedSubmit = true
                        }
                    },
                    modifier = Modifier.weight(1.3f)
                ) {
                    Text("Create Plan", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) {
        CreatePlanFormFields(
            name = name,
            onNameChange = { name = it },
            nameError = nameError,
            splitType = splitType,
            onSplitTypeChange = { splitType = it },
            description = description,
            onDescriptionChange = { description = it }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@VisibleForTesting
@Composable
internal fun CreatePlanFormFields(
    name: String,
    onNameChange: (String) -> Unit,
    nameError: Boolean,
    splitType: SplitType,
    onSplitTypeChange: (SplitType) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit
) {
    OutlinedTextField(
        value = name,
        onValueChange = onNameChange,
        label = { Text("Plan Name") },
        placeholder = { Text("e.g. Hypertrophy 4-Day") },
        singleLine = true,
        isError = nameError,
        supportingText = if (nameError) {
            { Text("Enter a name for your workout plan") }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        modifier = Modifier.fillMaxWidth()
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Split Type",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SplitType.entries.forEach { option ->
                BodyFilterPill(
                    label = option.label,
                    selected = splitType == option,
                    onClick = { onSplitTypeChange(option) }
                )
            }
        }
    }

    OutlinedTextField(
        value = description,
        onValueChange = onDescriptionChange,
        label = { Text("Description (optional)") },
        placeholder = { Text("Focus, progression style, or schedule notes") },
        minLines = 2,
        maxLines = 3,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth()
    )
}

// -----------------------------------------------------------------------------
// 2. AddWorkoutDaySheet
// -----------------------------------------------------------------------------

@Composable
fun AddWorkoutDaySheet(
    onDismiss: () -> Unit,
    onAdd: (title: String, dayOfWeek: Int) -> Unit,
    initialDayOfWeek: Int = 1,
    modifier: Modifier = Modifier
) {
    var title by remember { mutableStateOf("") }
    var selectedDayOfWeek by remember(initialDayOfWeek) {
        mutableIntStateOf(initialDayOfWeek.coerceIn(1, 7))
    }
    var attemptedSubmit by remember { mutableStateOf(false) }

    val titleError = attemptedSubmit && title.isBlank()

    WorkoutFormBottomSheet(
        title = "Add Workout Day",
        subtitle = "Schedule a training day in this split",
        onDismiss = onDismiss,
        modifier = modifier,
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BodySecondaryTonalButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
                BodyPrimaryButton(
                    onClick = {
                        val cleanTitle = title.trim()
                        if (cleanTitle.isNotEmpty()) {
                            onAdd(cleanTitle, selectedDayOfWeek)
                        } else {
                            attemptedSubmit = true
                        }
                    },
                    modifier = Modifier.weight(1.3f)
                ) {
                    Text("Add Day", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Day Title") },
            placeholder = { Text("e.g. Upper Body A") },
            singleLine = true,
            isError = titleError,
            supportingText = if (titleError) {
                { Text("Enter a title for this workout day") }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth()
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Scheduled Day",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items((1..7).toList(), key = { it }) { dow ->
                    BodyFilterPill(
                        label = dayOfWeekShortName(dow),
                        selected = selectedDayOfWeek == dow,
                        onClick = { selectedDayOfWeek = dow }
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 3. ExerciseEditorSheet
// -----------------------------------------------------------------------------

@Composable
fun ExerciseEditorSheet(
    existing: ExerciseTemplateEntity?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        muscleGroup: String,
        targetSets: Int,
        targetReps: String,
        restSeconds: Int
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var muscleGroup by remember(existing) { mutableStateOf(existing?.muscleGroup ?: StandardMuscleGroups.first()) }
    var targetSetsText by remember(existing) { mutableStateOf((existing?.targetSets ?: 3).toString()) }
    var targetReps by remember(existing) { mutableStateOf(existing?.targetReps ?: "8-12") }
    var restSecondsText by remember(existing) { mutableStateOf((existing?.restSeconds ?: 90).toString()) }
    var attemptedSubmit by remember { mutableStateOf(false) }

    val nameError = attemptedSubmit && name.isBlank()

    WorkoutFormBottomSheet(
        title = if (existing == null) "Add Exercise" else "Edit Exercise",
        subtitle = "Set targets, muscle group & rest timer",
        onDismiss = onDismiss,
        modifier = modifier,
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BodySecondaryTonalButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
                BodyPrimaryButton(
                    onClick = {
                        val cleanName = name.trim()
                        if (cleanName.isNotEmpty()) {
                            val sets = (targetSetsText.toIntOrNull() ?: 3).coerceIn(1, 20)
                            val reps = targetReps.trim().ifEmpty { "8-12" }
                            val rest = (restSecondsText.toIntOrNull() ?: 90).coerceIn(0, 600)
                            val muscle = muscleGroup.trim().ifEmpty { "General" }
                            onSave(cleanName, muscle, sets, reps, rest)
                        } else {
                            attemptedSubmit = true
                        }
                    },
                    modifier = Modifier.weight(1.3f)
                ) {
                    Text(
                        text = if (existing == null) "Add Exercise" else "Save Changes",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) {
        ExerciseEditorFormFields(
            name = name,
            onNameChange = { name = it },
            nameError = nameError,
            muscleGroup = muscleGroup,
            onMuscleGroupChange = { muscleGroup = it },
            targetSetsText = targetSetsText,
            onTargetSetsChange = { targetSetsText = it.filter(Char::isDigit).take(2) },
            targetReps = targetReps,
            onTargetRepsChange = { targetReps = it },
            restSecondsText = restSecondsText,
            onRestSecondsChange = { restSecondsText = it.filter(Char::isDigit).take(3) }
        )
    }
}

@VisibleForTesting
@Composable
internal fun ExerciseEditorFormFields(
    name: String,
    onNameChange: (String) -> Unit,
    nameError: Boolean,
    muscleGroup: String,
    onMuscleGroupChange: (String) -> Unit,
    targetSetsText: String,
    onTargetSetsChange: (String) -> Unit,
    targetReps: String,
    onTargetRepsChange: (String) -> Unit,
    restSecondsText: String,
    onRestSecondsChange: (String) -> Unit
) {
    OutlinedTextField(
        value = name,
        onValueChange = onNameChange,
        label = { Text("Exercise Name") },
        placeholder = { Text("e.g. Incline Dumbbell Press") },
        singleLine = true,
        isError = nameError,
        supportingText = if (nameError) {
            { Text("Enter an exercise name") }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        modifier = Modifier.fillMaxWidth()
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Muscle Group",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StandardMuscleGroups, key = { it }) { muscle ->
                BodyFilterPill(
                    label = muscle,
                    selected = muscleGroup.equals(muscle, ignoreCase = true),
                    onClick = { onMuscleGroupChange(muscle) }
                )
            }
        }
        OutlinedTextField(
            value = muscleGroup,
            onValueChange = onMuscleGroupChange,
            label = { Text("Custom or Selected Muscle") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth()
        )
    }

    // Max 2-column numeric row (eliminates 3-column cramping on 360dp devices)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = targetSetsText,
            onValueChange = onTargetSetsChange,
            label = { Text("Target Sets") },
            placeholder = { Text("3") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = targetReps,
            onValueChange = onTargetRepsChange,
            label = { Text("Target Reps") },
            placeholder = { Text("8-12") },
            singleLine = true,
            modifier = Modifier.weight(1.2f)
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Rest Timer Presets",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val currentRest = restSecondsText.toIntOrNull()
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(RestTimerPresetSeconds, key = { it }) { preset ->
                BodyFilterPill(
                    label = "${preset}s",
                    selected = currentRest == preset,
                    onClick = { onRestSecondsChange(preset.toString()) }
                )
            }
        }
        OutlinedTextField(
            value = restSecondsText,
            onValueChange = onRestSecondsChange,
            label = { Text("Rest Duration (seconds)") },
            placeholder = { Text("90") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// -----------------------------------------------------------------------------
// 4. AddActiveExerciseSheet
// -----------------------------------------------------------------------------

@Composable
fun AddActiveExerciseSheet(
    onDismiss: () -> Unit,
    onAdd: (name: String, muscleGroup: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf("") }
    var muscleGroup by remember { mutableStateOf(StandardMuscleGroups.first()) }
    var attemptedSubmit by remember { mutableStateOf(false) }

    val nameError = attemptedSubmit && name.isBlank()

    WorkoutFormBottomSheet(
        title = "Add Exercise to Session",
        subtitle = "Log an extra movement on the fly",
        onDismiss = onDismiss,
        modifier = modifier,
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BodySecondaryTonalButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
                BodyPrimaryButton(
                    onClick = {
                        val clean = name.trim()
                        if (clean.isNotEmpty()) {
                            onAdd(clean, muscleGroup.trim().ifEmpty { "General" })
                        } else {
                            attemptedSubmit = true
                        }
                    },
                    modifier = Modifier.weight(1.3f)
                ) {
                    Text("Add to Session", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Exercise Name") },
            placeholder = { Text("e.g. Cable Fly") },
            singleLine = true,
            isError = nameError,
            supportingText = if (nameError) {
                { Text("Enter an exercise name") }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth()
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Muscle Group",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StandardMuscleGroups, key = { it }) { muscle ->
                    BodyFilterPill(
                        label = muscle,
                        selected = muscleGroup.equals(muscle, ignoreCase = true),
                        onClick = { muscleGroup = muscle }
                    )
                }
            }
            OutlinedTextField(
                value = muscleGroup,
                onValueChange = { muscleGroup = it },
                label = { Text("Custom or Selected Muscle") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// -----------------------------------------------------------------------------
// 5. ManageSplitsSheet
// -----------------------------------------------------------------------------

@Composable
fun ManageSplitsSheet(
    plans: List<WorkoutPlanWithDays>,
    activePlanId: Long?,
    onSelectPlan: (Long) -> Unit,
    onCreateNewPlan: () -> Unit,
    onDeletePlan: (WorkoutPlanEntity) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDeletePlan by remember { mutableStateOf<WorkoutPlanEntity?>(null) }

    WorkoutFormBottomSheet(
        title = "Workout Splits",
        subtitle = "Switch active routine or manage custom plans",
        onDismiss = onDismiss,
        modifier = modifier,
        footer = {
            BodyPrimaryButton(
                onClick = onCreateNewPlan,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(BodyTokens.ButtonIconSize)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Create New Split", fontWeight = FontWeight.Bold)
            }
        }
    ) {
        ManageSplitsContent(
            plans = plans,
            activePlanId = activePlanId,
            onSelectPlan = { planId ->
                onSelectPlan(planId)
                onDismiss()
            },
            onRequestDeletePlan = { pendingDeletePlan = it },
            onCreateNewPlan = onCreateNewPlan
        )
    }

    pendingDeletePlan?.let { plan ->
        AlertDialog(
            onDismissRequest = { pendingDeletePlan = null },
            title = { Text("Delete Workout Split?") },
            text = {
                Text(
                    "Delete \"${plan.name}\" and all of its scheduled days and exercise templates? Completed workout history will be kept."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePlan(plan)
                        pendingDeletePlan = null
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
                TextButton(onClick = { pendingDeletePlan = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@VisibleForTesting
@Composable
internal fun ManageSplitsContent(
    plans: List<WorkoutPlanWithDays>,
    activePlanId: Long?,
    onSelectPlan: (Long) -> Unit,
    onRequestDeletePlan: (WorkoutPlanEntity) -> Unit,
    onCreateNewPlan: () -> Unit
) {
    val fitness = MaterialTheme.fitnessColors

    if (plans.isEmpty()) {
        EmptyStatePanel(
            icon = Icons.Rounded.FitnessCenter,
            title = "No workout splits yet",
            subtitle = "Create a custom training split to organize your weekly workouts.",
            actionLabel = "Create First Split",
            onAction = onCreateNewPlan
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        plans.forEach { planWithDays ->
            val plan = planWithDays.plan
            val isActive = plan.id == activePlanId || (activePlanId == null && plan.isActive)
            val splitLabel = runCatching { SplitType.valueOf(plan.splitType).label }
                .getOrDefault(plan.splitType)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(BodyTokens.TonalCornerRadius))
                    .clickable { onSelectPlan(plan.id) }
                    .minimumInteractiveComponentSize(),
                shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                color = if (isActive) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                }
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
                            imageVector = if (isActive) Icons.Rounded.CheckCircle else Icons.Rounded.FitnessCenter,
                            contentDescription = if (isActive) "Active split" else null,
                            tint = if (isActive) fitness.hitGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = plan.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$splitLabel • ${planWithDays.days.size} day${if (planWithDays.days.size == 1) "" else "s"}" +
                                    if (plan.isPreset) " • Preset" else " • Custom",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!plan.isPreset) {
                        Spacer(modifier = Modifier.width(8.dp))
                        BodyHeaderIconButton(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ${plan.name}",
                            onClick = { onRequestDeletePlan(plan) },
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 6. WeeklyVolumeSheet
// -----------------------------------------------------------------------------

@Composable
fun WeeklyVolumeSheet(
    volumes: List<MuscleVolumeSummary>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    WorkoutFormBottomSheet(
        title = "Weekly Muscle Volume",
        subtitle = "Last 7 days hard sets vs hypertrophy target",
        onDismiss = onDismiss,
        modifier = modifier,
        footer = {
            BodyPrimaryButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(BodyTokens.ButtonIconSize)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    ) {
        WeeklyVolumeContent(volumes = volumes)
    }
}

@VisibleForTesting
@Composable
internal fun WeeklyVolumeContent(
    volumes: List<MuscleVolumeSummary>
) {
    val fitness = MaterialTheme.fitnessColors

    if (volumes.isEmpty()) {
        EmptyStatePanel(
            icon = Icons.Rounded.FitnessCenter,
            title = "No sets logged this week",
            subtitle = "Complete a workout session to track your 7-day muscle group balance."
        )
        return
    }

    val totalCompleted = volumes.sumOf { it.completedSets }
    val totalTarget = volumes.sumOf { it.targetSets }.coerceAtLeast(1)
    val mostLagging = volumes.filter { it.isLagging }
        .maxByOrNull { it.targetSets - it.completedSets }

    // Summary strip
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "7-Day Total Hard Sets",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "$totalCompleted / $totalTarget sets",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (totalCompleted > 0 && mostLagging != null) {
                val needed = (mostLagging.targetSets - mostLagging.completedSets).coerceAtLeast(1)
                Text(
                    text = "Tip: Add $needed ${mostLagging.muscleGroup.lowercase()} set${if (needed == 1) "" else "s"} this week to stay balanced.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = fitness.partialAmber
                )
            }
        }
    }

    // Clean 1-column vertical list replacing the cramped 2-column grid
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        volumes.forEach { item ->
            val safeTarget = item.targetSets.coerceAtLeast(1)
            val ratio = (item.completedSets.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
            val isMet = item.completedSets >= safeTarget
            val barColor = when {
                isMet -> fitness.hitGreen
                item.isLagging && totalCompleted > 0 -> fitness.partialAmber
                else -> MaterialTheme.colorScheme.primary
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isMet || (item.isLagging && totalCompleted > 0)) {
                                Icon(
                                    imageVector = if (isMet) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = barColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = item.muscleGroup,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${item.completedSets} / $safeTarget sets",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isMet || (item.isLagging && totalCompleted > 0)) {
                                barColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = barColor,
                        trackColor = barColor.copy(alpha = 0.16f),
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Previews
// -----------------------------------------------------------------------------

@Preview(name = "ExerciseEditorSheet Light", showBackground = true)
@Composable
private fun ExerciseEditorSheetLightPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface {
            WorkoutFormSheetBody(
                title = "Add Exercise",
                subtitle = "Set targets, muscle group & rest timer",
                onDismiss = {},
                footer = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BodySecondaryTonalButton(onClick = {}, modifier = Modifier.weight(1f)) {
                            Text("Cancel")
                        }
                        BodyPrimaryButton(onClick = {}, modifier = Modifier.weight(1.3f)) {
                            Text("Add Exercise", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            ) {
                ExerciseEditorFormFields(
                    name = "Incline Dumbbell Press",
                    onNameChange = {},
                    nameError = false,
                    muscleGroup = "Chest",
                    onMuscleGroupChange = {},
                    targetSetsText = "3",
                    onTargetSetsChange = {},
                    targetReps = "8-12",
                    onTargetRepsChange = {},
                    restSecondsText = "90",
                    onRestSecondsChange = {}
                )
            }
        }
    }
}

@Preview(name = "WeeklyVolumeSheet Dark", showBackground = true)
@Composable
private fun WeeklyVolumeSheetDarkPreview() {
    val sample = listOf(
        MuscleVolumeSummary("Chest", 12, 12, isLagging = false),
        MuscleVolumeSummary("Back", 10, 14, isLagging = false),
        MuscleVolumeSummary("Shoulders", 4, 12, isLagging = true),
        MuscleVolumeSummary("Quads", 8, 12, isLagging = false)
    )
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface {
            WorkoutFormSheetBody(
                title = "Weekly Muscle Volume",
                subtitle = "Last 7 days hard sets vs hypertrophy target",
                onDismiss = {},
                footer = {
                    BodyPrimaryButton(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            ) {
                WeeklyVolumeContent(volumes = sample)
            }
        }
    }
}

@Preview(name = "ManageSplitsSheet Light", showBackground = true)
@Composable
private fun ManageSplitsSheetLightPreview() {
    val samplePlans = listOf(
        WorkoutPlanWithDays(
            plan = WorkoutPlanEntity(1L, "Upper / Lower 4-Day", SplitType.UPPER_LOWER.name, "", true, true),
            days = emptyList()
        ),
        WorkoutPlanWithDays(
            plan = WorkoutPlanEntity(2L, "My Hypertrophy Split", SplitType.CUSTOM.name, "", false, false),
            days = emptyList()
        )
    )
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface {
            WorkoutFormSheetBody(
                title = "Workout Splits",
                subtitle = "Switch active routine or manage custom plans",
                onDismiss = {},
                footer = {
                    BodyPrimaryButton(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                        Text("Create New Split", fontWeight = FontWeight.Bold)
                    }
                }
            ) {
                ManageSplitsContent(
                    plans = samplePlans,
                    activePlanId = 1L,
                    onSelectPlan = {},
                    onRequestDeletePlan = {},
                    onCreateNewPlan = {}
                )
            }
        }
    }
}
