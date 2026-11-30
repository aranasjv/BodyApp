package com.improvement.bodyapp.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.data.local.ExerciseTemplateEntity
import com.improvement.bodyapp.data.local.WorkoutPlanEntity
import com.improvement.bodyapp.domain.SplitType
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

internal fun dayOfWeekShortLabel(dayOfWeek: Int): String {
    return DayOfWeek.of(dayOfWeek.coerceIn(1, 7))
        .getDisplayName(TextStyle.SHORT, Locale.getDefault())
}

internal fun dayOfWeekFullLabel(dayOfWeek: Int): String {
    return DayOfWeek.of(dayOfWeek.coerceIn(1, 7))
        .getDisplayName(TextStyle.FULL, Locale.getDefault())
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateCustomPlanDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, splitType: SplitType, description: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var splitType by remember { mutableStateOf(SplitType.CUSTOM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Create Workout Plan",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Plan Name") },
                    placeholder = { Text("e.g. Hypertrophy 4-Day") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Split Type",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SplitType.entries.forEach { option ->
                            FilterChip(
                                selected = splitType == option,
                                onClick = { splitType = option },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    placeholder = { Text("Focus, progression style, or schedule notes") },
                    minLines = 2,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isNotEmpty()) {
                        onCreate(cleanName, splitType, description.trim())
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddWorkoutDayDialog(
    onDismiss: () -> Unit,
    onAdd: (title: String, dayOfWeek: Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedDayOfWeek by remember { mutableIntStateOf(1) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Workout Day",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Day Title") },
                    placeholder = { Text("e.g. Upper Body A") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Scheduled Day",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (1..7).forEach { dow ->
                            FilterChip(
                                selected = selectedDayOfWeek == dow,
                                onClick = { selectedDayOfWeek = dow },
                                label = { Text(dayOfWeekShortLabel(dow)) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isNotEmpty()) {
                        onAdd(cleanTitle, selectedDayOfWeek)
                    }
                },
                enabled = title.isNotBlank()
            ) {
                Text("Add Day")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseEditorDialog(
    existing: ExerciseTemplateEntity?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        muscleGroup: String,
        targetSets: Int,
        targetReps: String,
        restSeconds: Int
    ) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var muscleGroup by remember(existing) { mutableStateOf(existing?.muscleGroup ?: "Chest") }
    var targetSetsText by remember(existing) {
        mutableStateOf((existing?.targetSets ?: 3).toString())
    }
    var targetReps by remember(existing) { mutableStateOf(existing?.targetReps ?: "8-12") }
    var restSecondsText by remember(existing) {
        mutableStateOf((existing?.restSeconds ?: 90).toString())
    }

    val commonMuscles = listOf(
        "Chest", "Back", "Quads", "Hamstrings", "Shoulders", "Biceps", "Triceps", "Core", "Glutes"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Add Exercise" else "Edit Exercise",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Exercise Name") },
                    placeholder = { Text("e.g. Incline Dumbbell Press") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = muscleGroup,
                    onValueChange = { muscleGroup = it },
                    label = { Text("Muscle Group") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    commonMuscles.forEach { muscle ->
                        FilterChip(
                            selected = muscleGroup.equals(muscle, ignoreCase = true),
                            onClick = { muscleGroup = muscle },
                            label = { Text(muscle) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = targetSetsText,
                        onValueChange = { targetSetsText = it.filter(Char::isDigit) },
                        label = { Text("Sets") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetReps,
                        onValueChange = { targetReps = it },
                        label = { Text("Target Reps") },
                        placeholder = { Text("8-12") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = restSecondsText,
                        onValueChange = { restSecondsText = it.filter(Char::isDigit) },
                        label = { Text("Rest (s)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isNotEmpty()) {
                        val sets = (targetSetsText.toIntOrNull() ?: 3).coerceIn(1, 20)
                        val reps = targetReps.trim().ifEmpty { "8-12" }
                        val rest = (restSecondsText.toIntOrNull() ?: 90).coerceIn(0, 600)
                        val muscle = muscleGroup.trim().ifEmpty { "General" }
                        onSave(cleanName, muscle, sets, reps, rest)
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text(if (existing == null) "Add" else "Save")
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
fun DeletePlanConfirmDialog(
    plan: WorkoutPlanEntity,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Workout Plan?") },
        text = {
            Text(
                text = if (plan.isPreset) {
                    "\"${plan.name}\" is a built-in preset split. Are you sure you want to delete it and all its days?"
                } else {
                    "Delete \"${plan.name}\" and all of its workout days and exercises? Completed workout history will be kept."
                }
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddActiveExerciseDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, muscleGroup: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var muscleGroup by remember { mutableStateOf("Chest") }
    val quickMuscles = listOf("Chest", "Back", "Legs", "Shoulders", "Arms", "Core")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Exercise to Session",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Exercise Name") },
                    placeholder = { Text("e.g. Cable Fly") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = muscleGroup,
                    onValueChange = { muscleGroup = it },
                    label = { Text("Muscle Group") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    quickMuscles.forEach { muscle ->
                        FilterChip(
                            selected = muscleGroup.equals(muscle, ignoreCase = true),
                            onClick = { muscleGroup = muscle },
                            label = { Text(muscle) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = name.trim()
                    if (clean.isNotEmpty()) {
                        onAdd(clean, muscleGroup.trim().ifEmpty { "General" })
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
