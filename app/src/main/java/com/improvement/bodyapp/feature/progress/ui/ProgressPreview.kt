package com.improvement.bodyapp.feature.progress.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.core.designsystem.StepsBarPoint
import com.improvement.bodyapp.core.designsystem.WeightChartPoint
import com.improvement.bodyapp.core.model.BodyMeasurementModel
import com.improvement.bodyapp.core.model.LoggedSetModel
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.core.model.RecoveryCheckInModel
import com.improvement.bodyapp.core.model.WeightLogModel
import com.improvement.bodyapp.core.model.WorkoutSessionModel
import com.improvement.bodyapp.domain.DailyActivityRecord
import com.improvement.bodyapp.domain.DailyHitState
import com.improvement.bodyapp.domain.DailyNutritionTotals
import com.improvement.bodyapp.domain.DailyTargetStatus
import com.improvement.bodyapp.domain.DayCalendarBadge
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.ui.theme.BodyAppTheme
import java.time.LocalDate
import java.time.YearMonth

private val sampleToday = LocalDate.of(2026, 12, 1).toEpochDay()

private fun sampleSuccessState(
    tab: ProgressTab,
    emptyCalendarDay: Boolean = false
): ProgressUiState.Success {
    val workouts = if (emptyCalendarDay) {
        emptyList()
    } else {
        listOf(
            WorkoutSessionModel(
                id = 1L,
                dateEpochDay = sampleToday,
                title = "Upper Body Push & Pull",
                startedAtMillis = 1_000_000L,
                completedAtMillis = 3_700_000L,
                totalVolumeKg = 6420.0,
                prCount = 2,
                sets = listOf(
                    LoggedSetModel(1, 1, "Bench Press", 1, 80.0, 8, true, true),
                    LoggedSetModel(2, 1, "Bench Press", 2, 80.0, 8, true, false),
                    LoggedSetModel(3, 1, "Barbell Row", 1, 70.0, 10, true, true)
                )
            )
        )
    }

    val meals = if (emptyCalendarDay) {
        emptyList()
    } else {
        listOf(
            MealLogModel(
                id = 10L,
                dateEpochDay = sampleToday,
                mealType = MealType.LUNCH,
                timestampMillis = 1_700_000_000L,
                title = "Chicken Adobo & Rice",
                calories = 640,
                proteinG = 48.0,
                carbsG = 66.0,
                fatG = 18.0
            )
        )
    }

    val status = DailyTargetStatus(
        dateEpochDay = sampleToday,
        totals = DailyNutritionTotals(
            dateEpochDay = sampleToday,
            calories = if (emptyCalendarDay) 0 else 1980,
            proteinG = if (emptyCalendarDay) 0.0 else 152.0,
            carbsG = if (emptyCalendarDay) 0.0 else 210.0,
            fatG = if (emptyCalendarDay) 0.0 else 56.0,
            mealCount = meals.size
        ),
        calorieTarget = 2100,
        proteinTargetG = 150,
        carbsTargetG = 220,
        fatTargetG = 65,
        caloriesHit = !emptyCalendarDay,
        proteinHit = !emptyCalendarDay,
        isFullHit = !emptyCalendarDay,
        state = if (emptyCalendarDay) DailyHitState.NO_DATA else DailyHitState.GOAL_HIT
    )

    val badges = mapOf(
        sampleToday to DayCalendarBadge(sampleToday, 1, 3, nutritionHit = true, hasMissedOrPartialMeals = false),
        sampleToday - 1L to DayCalendarBadge(sampleToday - 1L, 0, 2, nutritionHit = false, hasMissedOrPartialMeals = true),
        sampleToday - 2L to DayCalendarBadge(sampleToday - 2L, 1, 3, nutritionHit = true, hasMissedOrPartialMeals = false)
    )

    return ProgressUiState.Success(
        selectedTab = tab,
        todayEpochDay = sampleToday,
        unitSystem = UnitSystem.METRIC,
        calendar = CalendarSectionState(
            selectedMonth = YearMonth.of(2026, 12),
            selectedDateEpochDay = sampleToday,
            badges = badges,
            monthlyWorkoutsCompleted = 11,
            monthlyTargetHits = 16,
            monthlyLoggedDays = 20,
            currentNutritionStreak = 5,
            selectedDateStatus = status,
            selectedDateWorkouts = workouts,
            selectedDateMeals = meals
        ),
        activity = ActivitySectionState(
            showWeekly = true,
            dateRangeSubtitle = "Nov 25 – Dec 1 • 7-Day Summary",
            todaySteps = 6840,
            stepGoal = 8000,
            activeBurnKcal = 3120,
            walkingBurnKcal = 1940,
            workoutBurnKcal = 1180,
            stepsDisplayCount = 52400,
            weeklyBarPoints = listOf(
                StepsBarPoint("W", 8400, 410, true),
                StepsBarPoint("T", 6200, 290, false),
                StepsBarPoint("F", 9100, 460, true),
                StepsBarPoint("S", 5400, 220, false),
                StepsBarPoint("S", 8800, 440, true),
                StepsBarPoint("M", 9800, 510, true),
                StepsBarPoint("T", 6840, 340, false)
            ),
            insightTiles = listOf(
                ActivityInsightTile("STEPS", "52,400", "4/7 days hit goal", InsightAccent.WORKOUT_BLUE),
                ActivityInsightTile("DISTANCE", "38.2 km", "Avg 7,486/day", InsightAccent.WATER_CYAN),
                ActivityInsightTile("ACTIVE TIME", "6h 15m", "4 workouts", InsightAccent.HIT_GREEN),
                ActivityInsightTile("WEEKLY PACE", "-0.38 kg", "Projected net balance", InsightAccent.PARTIAL_AMBER)
            ),
            history14Days = listOf(
                DailyActivityRecord(sampleToday, 6840, 8000, 4.9, 250, 240, 45, 1, 1980, 1730),
                DailyActivityRecord(sampleToday - 1L, 9800, 8000, 7.1, 360, 0, 0, 0, 2050, 1730)
            )
        ),
        physique = PhysiqueSectionState(
            latestWeightKg = 74.2,
            latestMovingAvgKg = 74.7,
            goalWeightKg = 72.0,
            weeklyPaceLabel = "-0.4 kg/wk",
            chartRawPoints = listOf(
                WeightChartPoint("Nov 25", 75.4f),
                WeightChartPoint("Nov 27", 75.1f),
                WeightChartPoint("Nov 29", 74.7f),
                WeightChartPoint("Dec 1", 74.2f)
            ),
            chartAvgPoints = listOf(
                WeightChartPoint("Nov 25", 75.4f),
                WeightChartPoint("Nov 27", 75.2f),
                WeightChartPoint("Nov 29", 74.9f),
                WeightChartPoint("Dec 1", 74.7f)
            ),
            recentWeightLogs = listOf(
                WeightLogModel(id = 1L, dateEpochDay = sampleToday, weightKg = 74.2),
                WeightLogModel(id = 2L, dateEpochDay = sampleToday - 2L, weightKg = 74.7)
            ),
            todayRecovery = RecoveryCheckInModel(
                dateEpochDay = sampleToday,
                sleepHours = 7.5,
                energyScore = 4,
                sorenessLevel = 1
            ),
            todayReadinessScore = 84,
            todayReadinessLabel = "Ready to Push",
            measurementTiles = listOf(
                MeasurementDisplayTile("WAIST", "81.0 cm", "-0.8 cm", MeasurementDeltaTone.POSITIVE),
                MeasurementDisplayTile("CHEST", "102.5 cm", "+0.5 cm", MeasurementDeltaTone.POSITIVE),
                MeasurementDisplayTile("ARMS", "36.2 cm", "+0.2 cm", MeasurementDeltaTone.POSITIVE),
                MeasurementDisplayTile("EST. BF%", "15.2%", "US Navy est.", MeasurementDeltaTone.PRIMARY)
            ),
            recentMeasurements = listOf(
                BodyMeasurementModel(
                    id = "m1",
                    dateEpochDay = sampleToday,
                    waistCm = 81.0,
                    chestCm = 102.5,
                    armsCm = 36.2
                )
            ),
            latestTapeDraft = TapeMeasurementDraft(waist = "81.0", chest = "102.5", arms = "36.2"),
            progressPhotosForPose = emptyList(),
            bodyProfileDraft = BodyProfileDraft()
        ),
        activePlanDays = listOf(1L to "Upper Body Push & Pull", 2L to "Lower Body Strength")
    )
}

@Preview(name = "Progress Loading Light", showBackground = true)
@Composable
private fun ProgressLoadingPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ProgressScreen(
                uiState = ProgressUiState.Loading,
                onEvent = {},
                contentPadding = PaddingValues(0.dp)
            )
        }
    }
}

@Preview(name = "Progress Calendar Light", showBackground = true)
@Composable
private fun ProgressCalendarLightPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ProgressScreen(
                uiState = sampleSuccessState(ProgressTab.CALENDAR),
                onEvent = {},
                contentPadding = PaddingValues(0.dp)
            )
        }
    }
}

@Preview(name = "Progress Calendar Empty Light", showBackground = true)
@Composable
private fun ProgressCalendarEmptyPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ProgressScreen(
                uiState = sampleSuccessState(ProgressTab.CALENDAR, emptyCalendarDay = true),
                onEvent = {},
                contentPadding = PaddingValues(0.dp)
            )
        }
    }
}

@Preview(name = "Progress Activity Dark", showBackground = true)
@Composable
private fun ProgressActivityDarkPreview() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ProgressScreen(
                uiState = sampleSuccessState(ProgressTab.ACTIVITY),
                onEvent = {},
                contentPadding = PaddingValues(0.dp)
            )
        }
    }
}

@Preview(name = "Progress Physique Pink", showBackground = true)
@Composable
private fun ProgressPhysiquePinkPreview() {
    BodyAppTheme(themeMode = ThemeMode.PINK) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ProgressScreen(
                uiState = sampleSuccessState(ProgressTab.PHYSIQUE),
                onEvent = {},
                contentPadding = PaddingValues(0.dp)
            )
        }
    }
}

@Preview(name = "Progress Error Dark", showBackground = true)
@Composable
private fun ProgressErrorDarkPreview() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ProgressScreen(
                uiState = ProgressUiState.Error("Database connection interrupted. Please try again."),
                onEvent = {},
                contentPadding = PaddingValues(0.dp)
            )
        }
    }
}
