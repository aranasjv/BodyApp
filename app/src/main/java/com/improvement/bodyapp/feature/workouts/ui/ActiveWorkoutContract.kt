package com.improvement.bodyapp.feature.workouts.ui

import androidx.compose.runtime.Immutable
import com.improvement.bodyapp.domain.ExerciseEffort
import com.improvement.bodyapp.domain.ExerciseHistoryHint
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutDayWithExercises

@Immutable
data class RestTimerState(
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 0,
    val isRunning: Boolean = false
) {
    val isVisible: Boolean get() = isRunning || totalSeconds > 0
}

@Immutable
data class ActiveSetItem(
    val id: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val isCompleted: Boolean,
    val isNewPr: Boolean = false
)

@Immutable
data class ActiveExerciseItem(
    val id: String,
    val exerciseName: String,
    val muscleGroup: String,
    val targetReps: String,
    val restSeconds: Int,
    val historyHint: ExerciseHistoryHint?,
    val sets: List<ActiveSetItem>,
    val effort: ExerciseEffort? = null
)

@Immutable
data class ActiveWorkoutSessionUi(
    val workoutDayId: Long?,
    val title: String,
    val startedAtMillis: Long,
    val targetDateEpochDay: Long,
    val exercises: List<ActiveExerciseItem>,
    val notes: String = "",
    val completedVolumeKg: Double = 0.0,
    val completedSetCount: Int = 0,
    val totalSetCount: Int = 0,
    val prCount: Int = 0
)

@Immutable
sealed interface ActiveWorkoutUiState {
    data object Idle : ActiveWorkoutUiState

    @Immutable
    data class Active(
        val session: ActiveWorkoutSessionUi,
        val unitSystem: UnitSystem,
        val themeMode: ThemeMode,
        val preferFemalePhotos: Boolean,
        val coachInsight: WorkoutCoachInsight? = null,
        val isMinimized: Boolean = false
    ) : ActiveWorkoutUiState
}

@Immutable
sealed interface ActiveWorkoutUiEvent {
    data class UpdateSet(
        val exerciseId: String,
        val setId: String,
        val weightKg: Double,
        val reps: Int
    ) : ActiveWorkoutUiEvent

    data class StepSetWeight(
        val exerciseId: String,
        val setId: String,
        val deltaDisplayUnits: Double
    ) : ActiveWorkoutUiEvent

    data class ToggleSetCompleted(
        val exerciseId: String,
        val setId: String
    ) : ActiveWorkoutUiEvent

    data class AddSet(val exerciseId: String) : ActiveWorkoutUiEvent

    data class RemoveSet(
        val exerciseId: String,
        val setId: String
    ) : ActiveWorkoutUiEvent

    data class SetEffort(
        val exerciseId: String,
        val effort: ExerciseEffort
    ) : ActiveWorkoutUiEvent

    data class ApplyAiSuggestion(
        val exerciseId: String,
        val actionBadge: String
    ) : ActiveWorkoutUiEvent

    data class AddExercise(
        val name: String,
        val muscleGroup: String
    ) : ActiveWorkoutUiEvent

    data class RemoveExercise(val exerciseId: String) : ActiveWorkoutUiEvent

    data class UpdateNotes(val notes: String) : ActiveWorkoutUiEvent

    data class AdjustRestTimer(val deltaSeconds: Int) : ActiveWorkoutUiEvent
    data class StartManualRestTimer(val seconds: Int) : ActiveWorkoutUiEvent
    data object SkipRestTimer : ActiveWorkoutUiEvent

    data object Minimize : ActiveWorkoutUiEvent
    data object Resume : ActiveWorkoutUiEvent
    data object ConfirmFinishWorkout : ActiveWorkoutUiEvent
    data object ConfirmDiscardWorkout : ActiveWorkoutUiEvent
}

@Immutable
sealed interface ActiveWorkoutEffect {
    data class ShowSnackbar(val message: String) : ActiveWorkoutEffect
    data class WorkoutSaved(val summaryMessage: String) : ActiveWorkoutEffect
    data object WorkoutDiscarded : ActiveWorkoutEffect
}
