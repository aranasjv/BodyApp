package com.improvement.bodyapp.feature.workouts.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.improvement.bodyapp.data.local.ExerciseTemplateEntity
import com.improvement.bodyapp.data.local.WorkoutDayEntity
import com.improvement.bodyapp.data.local.WorkoutPlanEntity
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.MuscleVolumeSummary
import com.improvement.bodyapp.domain.SplitType
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.domain.WorkoutPlanWithDays
import com.improvement.bodyapp.domain.WorkoutSuggestionItem
import com.improvement.bodyapp.ui.theme.BodyAppTheme

private val previewDay = WorkoutDayWithExercises(
    day = WorkoutDayEntity(
        id = 10L,
        planId = 1L,
        title = "Upper Body Push",
        dayOfWeek = 1,
        sortOrder = 0
    ),
    exercises = listOf(
        ExerciseTemplateEntity(101L, 10L, "Incline Dumbbell Press", "Chest", 3, "8-12", 90),
        ExerciseTemplateEntity(102L, 10L, "Dumbbell Shoulder Press", "Shoulders", 3, "8-10", 90),
        ExerciseTemplateEntity(103L, 10L, "Overhead Triceps Extension", "Triceps", 3, "10-12", 60)
    )
)

private val previewPlan = WorkoutPlanWithDays(
    plan = WorkoutPlanEntity(
        id = 1L,
        name = "Upper / Lower 4-Day",
        splitType = SplitType.UPPER_LOWER.name,
        description = "Hypertrophy split",
        isPreset = true,
        isActive = true
    ),
    days = listOf(
        previewDay,
        WorkoutDayWithExercises(
            day = WorkoutDayEntity(11L, 1L, "Lower Body A", 2, 1),
            exercises = emptyList()
        )
    )
)

private val previewSuccessState = WorkoutsUiState.Success(
    plans = listOf(previewPlan),
    selectedPlan = previewPlan,
    selectedDay = previewDay,
    todayDayOfWeek = 1,
    themeMode = ThemeMode.LIGHT,
    preferFemalePhotos = false,
    coachInsight = WorkoutCoachInsight(
        headline = "Ready to overload Upper Push",
        summary = "Your incline press hit top reps last session. Add 2.5 kg on working sets today.",
        progressHighlights = listOf("+2.5 kg Bench"),
        suggestions = listOf(
            WorkoutSuggestionItem(
                exerciseName = "Incline Dumbbell Press",
                actionBadge = "+2.5 kg",
                detail = "Try 22.5 kg × 8-10 on all working sets."
            )
        ),
        source = AnalysisSource.DEEPSEEK
    ),
    isLoadingCoach = false,
    weeklyMuscleVolume = listOf(
        MuscleVolumeSummary("Chest", 10, 12, false),
        MuscleVolumeSummary("Shoulders", 4, 12, true)
    ),
    hasActiveDraft = false
)

@Preview(name = "Workouts Success Light", showBackground = true)
@Composable
private fun WorkoutsSuccessLightPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface {
            WorkoutsScreen(
                uiState = previewSuccessState,
                onEvent = {},
                onOpenExternalUrl = {}
            )
        }
    }
}

@Preview(name = "Workouts Success Dark", showBackground = true)
@Composable
private fun WorkoutsSuccessDarkPreview() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface {
            WorkoutsScreen(
                uiState = previewSuccessState.copy(themeMode = ThemeMode.DARK),
                onEvent = {},
                onOpenExternalUrl = {}
            )
        }
    }
}

@Preview(name = "Workouts Empty Light", showBackground = true)
@Composable
private fun WorkoutsEmptyLightPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface {
            WorkoutsScreen(
                uiState = previewSuccessState.copy(
                    plans = emptyList(),
                    selectedPlan = null,
                    selectedDay = null,
                    coachInsight = null,
                    weeklyMuscleVolume = emptyList()
                ),
                onEvent = {},
                onOpenExternalUrl = {}
            )
        }
    }
}

@Preview(name = "Workouts Loading Dark", showBackground = true)
@Composable
private fun WorkoutsLoadingDarkPreview() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface {
            WorkoutsScreen(
                uiState = WorkoutsUiState.Loading,
                onEvent = {},
                onOpenExternalUrl = {}
            )
        }
    }
}

@Preview(name = "Workouts Error Light", showBackground = true)
@Composable
private fun WorkoutsErrorLightPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface {
            WorkoutsScreen(
                uiState = WorkoutsUiState.Error("Database could not be opened."),
                onEvent = {},
                onOpenExternalUrl = {}
            )
        }
    }
}
