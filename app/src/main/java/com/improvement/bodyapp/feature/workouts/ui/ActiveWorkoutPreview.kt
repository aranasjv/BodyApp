package com.improvement.bodyapp.feature.workouts.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.ExerciseEffort
import com.improvement.bodyapp.domain.ExerciseHistoryHint
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutSuggestionItem
import com.improvement.bodyapp.ui.theme.BodyAppTheme
import kotlinx.coroutines.flow.MutableStateFlow

private val previewActiveSession = ActiveWorkoutSessionUi(
    workoutDayId = 10L,
    title = "Upper Body Push",
    startedAtMillis = System.currentTimeMillis() - 1_120_000L,
    targetDateEpochDay = 20_000L,
    exercises = listOf(
        ActiveExerciseItem(
            id = "ex1",
            exerciseName = "Incline Dumbbell Press",
            muscleGroup = "Chest",
            targetReps = "8-12",
            restSeconds = 90,
            historyHint = ExerciseHistoryHint("Incline Dumbbell Press", 20.0, 10, 22.5, 29.0),
            sets = listOf(
                ActiveSetItem("s1", 1, 22.5, 10, isCompleted = true, isNewPr = true),
                ActiveSetItem("s2", 2, 22.5, 10, isCompleted = false, isNewPr = false),
                ActiveSetItem("s3", 3, 22.5, 10, isCompleted = false, isNewPr = false)
            ),
            effort = ExerciseEffort.SOLID
        ),
        ActiveExerciseItem(
            id = "ex2",
            exerciseName = "Dumbbell Lateral Raise",
            muscleGroup = "Shoulders",
            targetReps = "12-15",
            restSeconds = 60,
            historyHint = ExerciseHistoryHint("Dumbbell Lateral Raise", 8.0, 14, 10.0, 14.0),
            sets = listOf(
                ActiveSetItem("s4", 1, 8.0, 14, isCompleted = false, isNewPr = false),
                ActiveSetItem("s5", 2, 8.0, 14, isCompleted = false, isNewPr = false)
            ),
            effort = null
        )
    ),
    notes = "Focus on 2s controlled negative.",
    completedVolumeKg = 225.0,
    completedSetCount = 1,
    totalSetCount = 5,
    prCount = 1
)

private val previewActiveState = ActiveWorkoutUiState.Active(
    session = previewActiveSession,
    unitSystem = UnitSystem.METRIC,
    themeMode = ThemeMode.LIGHT,
    preferFemalePhotos = false,
    coachInsight = WorkoutCoachInsight(
        headline = "Push incline press",
        summary = "Add 2.5 kg today.",
        progressHighlights = emptyList(),
        suggestions = listOf(
            WorkoutSuggestionItem(
                exerciseName = "Incline Dumbbell Press",
                actionBadge = "+2.5 kg",
                detail = "Increase load on remaining working sets."
            )
        ),
        source = AnalysisSource.DEEPSEEK
    )
)

@Preview(name = "ActiveWorkout Light", showBackground = true)
@Composable
private fun ActiveWorkoutLightPreview() {
    val restFlow = remember {
        MutableStateFlow(RestTimerState(remainingSeconds = 64, totalSeconds = 90, isRunning = true))
    }
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface {
            ActiveWorkoutScreen(
                uiState = previewActiveState,
                restTimerStateFlow = restFlow,
                onEvent = {},
                onOpenExternalUrl = {}
            )
        }
    }
}

@Preview(name = "ActiveWorkout Dark", showBackground = true)
@Composable
private fun ActiveWorkoutDarkPreview() {
    val restFlow = remember { MutableStateFlow(RestTimerState()) }
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface {
            ActiveWorkoutScreen(
                uiState = previewActiveState.copy(themeMode = ThemeMode.DARK),
                restTimerStateFlow = restFlow,
                onEvent = {},
                onOpenExternalUrl = {}
            )
        }
    }
}
