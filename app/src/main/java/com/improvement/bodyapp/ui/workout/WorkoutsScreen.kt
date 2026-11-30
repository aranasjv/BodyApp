package com.improvement.bodyapp.ui.workout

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.data.local.ExerciseTemplateEntity
import com.improvement.bodyapp.data.local.WorkoutDayEntity
import com.improvement.bodyapp.data.local.WorkoutPlanEntity
import com.improvement.bodyapp.domain.SplitType
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.ui.BodyAppUiState
import com.improvement.bodyapp.ui.BodyAppViewModel
import com.improvement.bodyapp.ui.theme.FitnessColors

@Composable
fun WorkoutsScreen(
    uiState: BodyAppUiState,
    viewModel: BodyAppViewModel,
    modifier: Modifier = Modifier
) {
    var selectedPlanId by remember { mutableStateOf<Long?>(null) }
    var showCreatePlanDialog by remember { mutableStateOf(false) }
    var planToDelete by remember { mutableStateOf<WorkoutPlanEntity?>(null) }
    var dayToDelete by remember { mutableStateOf<WorkoutDayEntity?>(null) }
    var showAddDayForPlanId by remember { mutableStateOf<Long?>(null) }
    var addExerciseForDayId by remember { mutableStateOf<Long?>(null) }
    var editingExercise by remember { mutableStateOf<ExerciseTemplateEntity?>(null) }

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

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Workouts & Splits",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Choose a training split or customize your own",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = { showCreatePlanDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Plan")
                }
            }
        }

        if (uiState.plans.isNotEmpty()) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                                        tint = FitnessColors.HitGreen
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

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
                                if (plan.isActive) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = FitnessColors.HitGreen.copy(alpha = 0.16f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(
                                                horizontal = 10.dp,
                                                vertical = 4.dp
                                            ),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = FitnessColors.HitGreen,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Active Split",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = FitnessColors.HitGreen
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = splitLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (!plan.isPreset) {
                                IconButton(
                                    onClick = { planToDelete = plan }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete custom plan",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                                ) {
                                    Text(
                                        text = "Preset",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = plan.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (plan.description.isNotBlank()) {
                            Text(
                                text = plan.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.startQuickEmptyWorkout() },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FitnessColors.WorkoutBlue,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Start Quick Empty Workout")
                            }
                        }
                    }
                }
            }

            if (displayedPlan.days.isEmpty()) {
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
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "No workout days yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Add your first workout day to start building this split.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(displayedPlan.days, key = { it.day.id }) { dayWithExercises ->
                    WorkoutDayCard(
                        dayWithExercises = dayWithExercises,
                        onStartWorkout = { viewModel.startWorkoutFromDay(dayWithExercises) },
                        onDeleteDay = { dayToDelete = dayWithExercises.day },
                        onAddExercise = { addExerciseForDayId = dayWithExercises.day.id },
                        onEditExercise = { editingExercise = it },
                        onDeleteExercise = { viewModel.deleteExercise(it.id) }
                    )
                }
            }

            item {
                OutlinedButton(
                    onClick = { showAddDayForPlanId = displayedPlan.plan.id },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Workout Day")
                }
            }
        }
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
}

@Composable
private fun WorkoutDayCard(
    dayWithExercises: WorkoutDayWithExercises,
    onStartWorkout: () -> Unit,
    onDeleteDay: () -> Unit,
    onAddExercise: () -> Unit,
    onEditExercise: (ExerciseTemplateEntity) -> Unit,
    onDeleteExercise: (ExerciseTemplateEntity) -> Unit
) {
    val day = dayWithExercises.day
    val exercises = dayWithExercises.exercises

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                        shape = RoundedCornerShape(8.dp),
                        color = FitnessColors.WorkoutBlue.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = dayOfWeekShortLabel(day.dayOfWeek),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = FitnessColors.WorkoutBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Column {
                        Text(
                            text = day.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${exercises.size} exercise${if (exercises.size == 1) "" else "s"} • ${dayOfWeekFullLabel(day.dayOfWeek)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDeleteDay) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete day",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (exercises.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    exercises.forEach { exercise ->
                        ExerciseTemplateRow(
                            exercise = exercise,
                            onEdit = { onEditExercise(exercise) },
                            onDelete = { onDeleteExercise(exercise) }
                        )
                    }
                }
            } else {
                Text(
                    text = "No exercises added yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onAddExercise,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Exercise")
                }

                Button(
                    onClick = onStartWorkout,
                    modifier = Modifier.weight(1.4f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Start Workout")
                }
            }
        }
    }
}

@Composable
private fun ExerciseTemplateRow(
    exercise: ExerciseTemplateEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = exercise.muscleGroup,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "${exercise.targetSets} × ${exercise.targetReps}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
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
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit exercise",
                    modifier = Modifier.size(17.dp),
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
                    modifier = Modifier.size(17.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
