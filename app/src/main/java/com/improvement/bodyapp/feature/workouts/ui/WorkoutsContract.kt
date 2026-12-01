package com.improvement.bodyapp.feature.workouts.ui

import androidx.compose.runtime.Immutable
import com.improvement.bodyapp.core.model.ExerciseTemplateModel
import com.improvement.bodyapp.data.local.ExerciseTemplateEntity
import com.improvement.bodyapp.domain.MuscleVolumeSummary
import com.improvement.bodyapp.domain.SplitType
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.domain.WorkoutPlanWithDays

@Immutable
sealed interface WorkoutsUiState {
    data object Loading : WorkoutsUiState

    @Immutable
    data class Success(
        val plans: List<WorkoutPlanWithDays>,
        val selectedPlan: WorkoutPlanWithDays?,
        val selectedDay: WorkoutDayWithExercises?,
        val todayDayOfWeek: Int,
        val themeMode: ThemeMode,
        val preferFemalePhotos: Boolean,
        val coachInsight: WorkoutCoachInsight?,
        val isLoadingCoach: Boolean,
        val weeklyMuscleVolume: List<MuscleVolumeSummary>,
        val hasActiveDraft: Boolean
    ) : WorkoutsUiState

    @Immutable
    data class Error(val message: String) : WorkoutsUiState
}

@Immutable
sealed interface WorkoutsUiEvent {
    data class SelectPlan(val planId: Long) : WorkoutsUiEvent
    data class SelectDay(val dayId: Long) : WorkoutsUiEvent
    data class CreatePlan(
        val name: String,
        val splitType: SplitType,
        val description: String
    ) : WorkoutsUiEvent
    data class DeletePlan(val planId: Long) : WorkoutsUiEvent
    data class AddWorkoutDay(
        val planId: Long,
        val title: String,
        val dayOfWeek: Int
    ) : WorkoutsUiEvent
    data class DeleteWorkoutDay(val dayId: Long) : WorkoutsUiEvent
    data class AddExercise(
        val dayId: Long,
        val name: String,
        val muscleGroup: String,
        val targetSets: Int,
        val targetReps: String,
        val restSeconds: Int
    ) : WorkoutsUiEvent
    data class UpdateExercise(val exercise: ExerciseTemplateEntity) : WorkoutsUiEvent
    data class DeleteExercise(val exercise: ExerciseTemplateEntity) : WorkoutsUiEvent
    data class UndoDeleteExercise(val exercise: ExerciseTemplateModel) : WorkoutsUiEvent
    data object RefreshCoach : WorkoutsUiEvent
    data object RestorePresets : WorkoutsUiEvent
    data class StartRoutine(val day: WorkoutDayWithExercises) : WorkoutsUiEvent
    data object StartQuickWorkout : WorkoutsUiEvent
    data object ResumeActiveWorkout : WorkoutsUiEvent
    data object Retry : WorkoutsUiEvent
}

@Immutable
sealed interface WorkoutsEffect {
    data class ShowSnackbar(
        val message: String,
        val undoExercise: ExerciseTemplateModel? = null
    ) : WorkoutsEffect
    data class LaunchRoutineWorkout(val day: WorkoutDayWithExercises) : WorkoutsEffect
    data object LaunchQuickWorkout : WorkoutsEffect
    data object ResumeActiveWorkout : WorkoutsEffect
}
