package com.improvement.bodyapp.feature.dashboard.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.improvement.bodyapp.core.model.ExerciseTemplateModel
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.core.model.WorkoutDayModel
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.DailyHitState
import com.improvement.bodyapp.domain.DailyNutritionTotals
import com.improvement.bodyapp.domain.DailyTargetStatus
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutSuggestionItem
import com.improvement.bodyapp.ui.theme.BodyAppTheme

private fun sampleDashboardData(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    restDay: Boolean = false,
    emptyMeals: Boolean = false
): DashboardData {
    val today = 20_400L
    val todayStatus = DailyTargetStatus(
        dateEpochDay = today,
        totals = DailyNutritionTotals(
            dateEpochDay = today,
            calories = if (emptyMeals) 0 else 1540,
            proteinG = if (emptyMeals) 0.0 else 128.0,
            carbsG = if (emptyMeals) 0.0 else 150.0,
            fatG = if (emptyMeals) 0.0 else 44.0,
            mealCount = if (emptyMeals) 0 else 2
        ),
        calorieTarget = 2100,
        proteinTargetG = 155,
        carbsTargetG = 210,
        fatTargetG = 65,
        caloriesHit = false,
        proteinHit = false,
        isFullHit = false,
        state = if (emptyMeals) DailyHitState.NO_DATA else DailyHitState.IN_PROGRESS
    )
    return DashboardData(
        todayEpochDay = today,
        greetingTitle = "Good Morning",
        dateSubtitle = "Tuesday, Dec 1",
        themeMode = themeMode,
        unitSystem = UnitSystem.METRIC,
        currentNutritionStreak = 5,
        currentWorkoutStreak = 3,
        todayRecovery = null,
        activeNudgeMessage = null,
        scheduledDay = if (restDay) null else WorkoutDayModel(
            id = 1L,
            planId = 1L,
            title = "Upper Push & Treadmill",
            dayOfWeek = 2,
            exercises = listOf(
                ExerciseTemplateModel(1L, 1L, "Flat Dumbbell Press", "Chest", 4, "8-10", 90),
                ExerciseTemplateModel(2L, 1L, "Incline Dumbbell Press", "Chest", 3, "10-12", 90),
                ExerciseTemplateModel(3L, 1L, "Dumbbell Lateral Raise", "Shoulders", 3, "12-15", 60)
            )
        ),
        activePlanName = "Home Gym (Dumbbell, Pulldown & Treadmill)",
        todayWorkoutsCompleted = 0,
        coachInsight = WorkoutCoachInsight(
            headline = "3 Workouts This Week • Ready to Progress",
            summary = "Strong pressing volume last week. Bump Flat Dumbbell Press by +2.5 kg today.",
            progressHighlights = listOf("3 sessions in 7d"),
            suggestions = listOf(
                WorkoutSuggestionItem("Flat Dumbbell Press", "+2.5 kg", "Cleared 10 reps cleanly across all 4 sets.")
            ),
            source = AnalysisSource.DEMO
        ),
        isRefreshingCoach = false,
        isCoachSheetOpen = false,
        todayStatus = todayStatus,
        effectiveCalories = 2100,
        effectiveProteinG = 155,
        effectiveCarbsG = 210,
        effectiveFatG = 65,
        effectiveWaterMl = 2600,
        todaySteps = 6420,
        stepGoal = 8000,
        todayStepCalories = 235,
        todayStepDistanceKm = 4.6,
        todayWorkoutCalories = 0,
        todayTotalActiveBurn = 235,
        todayHydrationMl = 1250,
        sevenDayStatuses = (0L..6L).map { idx ->
            todayStatus.copy(
                dateEpochDay = today - 6L + idx,
                state = when (idx.toInt()) {
                    0, 1, 3, 4 -> DailyHitState.GOAL_HIT
                    2 -> DailyHitState.OVER_TARGET
                    5 -> DailyHitState.IN_PROGRESS
                    else -> todayStatus.state
                }
            )
        },
        todayMeals = if (emptyMeals) emptyList() else listOf(
            MealLogModel(1L, "you", today, MealType.BREAKFAST, 1L, "Itlog, Kamatis & Garlic Rice", null, 460, 24.0, 48.0, 18.0),
            MealLogModel(2L, "you", today, MealType.LUNCH, 2L, "Chicken Inasal Breast & Talong", null, 600, 50.0, 72.0, 11.0)
        )
    )
}

@Preview(name = "Dashboard Light", showBackground = true)
@Composable
private fun DashboardLightPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface {
            DashboardScreen(
                uiState = DashboardUiState.Success(sampleDashboardData(ThemeMode.LIGHT)),
                onEvent = {}
            )
        }
    }
}

@Preview(name = "Dashboard Dark", showBackground = true)
@Composable
private fun DashboardDarkPreview() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface {
            DashboardScreen(
                uiState = DashboardUiState.Success(sampleDashboardData(ThemeMode.DARK)),
                onEvent = {}
            )
        }
    }
}

@Preview(name = "Dashboard Pink Rest Day Empty", showBackground = true)
@Composable
private fun DashboardPinkEmptyPreview() {
    BodyAppTheme(themeMode = ThemeMode.PINK) {
        Surface {
            DashboardScreen(
                uiState = DashboardUiState.Success(sampleDashboardData(ThemeMode.PINK, restDay = true, emptyMeals = true)),
                onEvent = {}
            )
        }
    }
}

@Preview(name = "Dashboard Loading", showBackground = true)
@Composable
private fun DashboardLoadingPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface {
            DashboardScreen(uiState = DashboardUiState.Loading, onEvent = {})
        }
    }
}

@Preview(name = "Dashboard Error", showBackground = true)
@Composable
private fun DashboardErrorPreview() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface {
            DashboardScreen(
                uiState = DashboardUiState.Error("Database unavailable"),
                onEvent = {}
            )
        }
    }
}
