package com.improvement.bodyapp.domain

import com.improvement.bodyapp.data.local.ExerciseTemplateEntity
import com.improvement.bodyapp.data.local.LoggedSetEntity
import com.improvement.bodyapp.data.local.WorkoutDayEntity
import com.improvement.bodyapp.data.local.WorkoutPlanEntity
import com.improvement.bodyapp.data.local.WorkoutSessionEntity

enum class SplitType(val label: String) {
    PPL("Push / Pull / Legs"),
    FULL_BODY("Full Body"),
    UPPER_LOWER("Upper / Lower"),
    CUSTOM("Custom")
}

enum class MealType(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACK("Snack")
}

enum class AnalysisSource {
    DEEPSEEK,
    GEMINI,
    DEMO,
    MANUAL
}

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    PINK("Pink")
}

enum class Sex(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other")
}

enum class ActivityLevel(val label: String, val multiplier: Double) {
    SEDENTARY("Sedentary", 1.2),
    LIGHT("Light (1–3d/wk)", 1.375),
    MODERATE("Moderate (3–5d/wk)", 1.55),
    ACTIVE("Active (6–7d/wk)", 1.725),
    VERY_ACTIVE("Very Active", 1.9)
}

enum class FitnessGoal(val label: String, val calorieDelta: Int) {
    LOSE_FAT("Lose Fat", -400),
    MAINTAIN("Maintain", 0),
    BUILD_MUSCLE("Build Muscle", 250)
}

enum class UnitSystem(val label: String) {
    METRIC("Metric (kg, cm, ml)"),
    IMPERIAL("Imperial (lbs, in, oz)")
}

enum class DailyHitState {
    NO_DATA,
    IN_PROGRESS,
    GOAL_HIT,
    OVER_TARGET
}

enum class ExerciseEffort(val label: String) {
    EASY("Easy"),
    SOLID("Solid"),
    NEAR_MAX("Near Max")
}

data class FoodItemEstimate(
    val name: String,
    val portion: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double
)

data class FoodAnalysisResult(
    val title: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val items: List<FoodItemEstimate>,
    val confidenceNote: String,
    val source: AnalysisSource,
    val errorMessage: String? = null
)

data class RecommendedTargets(
    val bmr: Int,
    val tdee: Int,
    val bmi: Double,
    val bmiCategory: String,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val waterMl: Int
)

data class DailyNutritionTotals(
    val dateEpochDay: Long,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val mealCount: Int
)

data class DailyTargetStatus(
    val dateEpochDay: Long,
    val totals: DailyNutritionTotals,
    val calorieTarget: Int,
    val proteinTargetG: Int,
    val carbsTargetG: Int,
    val fatTargetG: Int,
    val caloriesHit: Boolean,
    val proteinHit: Boolean,
    val isFullHit: Boolean,
    val state: DailyHitState
)

data class DayCalendarBadge(
    val dateEpochDay: Long,
    val workoutCount: Int,
    val mealCount: Int,
    val nutritionHit: Boolean,
    val hasMissedOrPartialMeals: Boolean
)

data class ExerciseHistoryHint(
    val exerciseName: String,
    val lastWeightKg: Double,
    val lastReps: Int,
    val bestWeightKg: Double,
    val bestEstimated1Rm: Double
)

data class ActiveSetUi(
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val isCompleted: Boolean,
    val isNewPr: Boolean = false
)

data class ActiveExerciseUi(
    val exerciseName: String,
    val muscleGroup: String,
    val targetReps: String,
    val restSeconds: Int,
    val historyHint: ExerciseHistoryHint?,
    val sets: List<ActiveSetUi>,
    val effort: ExerciseEffort? = null
)

data class ActiveWorkoutState(
    val workoutDayId: Long?,
    val title: String,
    val startedAtMillis: Long,
    val targetDateEpochDay: Long,
    val exercises: List<ActiveExerciseUi>,
    val notes: String = "",
    val restRemainingSeconds: Int = 0,
    val restTotalSeconds: Int = 0,
    val isRestRunning: Boolean = false
)

data class FoodScanUiState(
    val isOpen: Boolean = false,
    val targetDateEpochDay: Long = 0L,
    val photoPath: String? = null,
    val isAnalyzing: Boolean = false,
    val analysis: FoodAnalysisResult? = null,
    val mealType: MealType = MealType.LUNCH,
    val title: String = "",
    val caloriesText: String = "",
    val proteinText: String = "",
    val carbsText: String = "",
    val fatText: String = "",
    val notes: String = "",
    val editingMealId: Long? = null
)

data class WorkoutPlanWithDays(
    val plan: WorkoutPlanEntity,
    val days: List<WorkoutDayWithExercises>
)

data class WorkoutDayWithExercises(
    val day: WorkoutDayEntity,
    val exercises: List<ExerciseTemplateEntity>
)

data class WorkoutSessionWithSets(
    val session: WorkoutSessionEntity,
    val sets: List<LoggedSetEntity>
)
