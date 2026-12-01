package com.improvement.bodyapp.feature.progress.ui

import androidx.compose.runtime.Immutable
import com.improvement.bodyapp.core.designsystem.StepsBarPoint
import com.improvement.bodyapp.core.designsystem.WeightChartPoint
import com.improvement.bodyapp.core.model.BodyMeasurementModel
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.core.model.ProgressPhotoModel
import com.improvement.bodyapp.core.model.RecoveryCheckInModel
import com.improvement.bodyapp.core.model.WeightLogModel
import com.improvement.bodyapp.core.model.WorkoutSessionModel
import com.improvement.bodyapp.domain.ActivityLevel
import com.improvement.bodyapp.domain.DailyActivityRecord
import com.improvement.bodyapp.domain.DailyTargetStatus
import com.improvement.bodyapp.domain.DayCalendarBadge
import com.improvement.bodyapp.domain.FitnessGoal
import com.improvement.bodyapp.domain.ProgressPhotoPose
import com.improvement.bodyapp.domain.RecommendedTargets
import com.improvement.bodyapp.domain.Sex
import com.improvement.bodyapp.domain.UnitSystem
import java.time.YearMonth

enum class ProgressTab(val label: String) {
    CALENDAR("Calendar"),
    ACTIVITY("Activity"),
    PHYSIQUE("Physique")
}

enum class InsightAccent {
    WORKOUT_BLUE,
    WATER_CYAN,
    HIT_GREEN,
    PARTIAL_AMBER
}

enum class MeasurementDeltaTone {
    POSITIVE,
    WARNING,
    NEUTRAL,
    PRIMARY
}

@Immutable
data class ActivityInsightTile(
    val tag: String,
    val value: String,
    val subtitle: String,
    val accent: InsightAccent
)

@Immutable
data class MeasurementDisplayTile(
    val label: String,
    val value: String,
    val deltaText: String,
    val deltaTone: MeasurementDeltaTone
)

@Immutable
data class BodyProfileDraft(
    val sex: Sex = Sex.MALE,
    val age: Int = 26,
    val heightCm: Double = 175.0,
    val currentWeightKg: Double = 75.0,
    val goalWeightKg: Double = 72.0,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATE,
    val fitnessGoal: FitnessGoal = FitnessGoal.LOSE_FAT,
    val weeklyWorkoutTarget: Int = 4,
    val useAutoTargets: Boolean = true,
    val manualCalories: Int = 2200,
    val manualProteinG: Int = 150,
    val manualCarbsG: Int = 220,
    val manualFatG: Int = 70,
    val manualWaterMl: Int = 2600,
    val recommendedTargets: RecommendedTargets = RecommendedTargets(
        bmr = 1730,
        tdee = 2682,
        bmi = 24.5,
        bmiCategory = "Normal",
        calories = 2282,
        proteinG = 150,
        carbsG = 278,
        fatG = 63,
        waterMl = 2625
    ),
    val effectiveCalories: Int = 2282,
    val effectiveProteinG: Int = 150,
    val effectiveCarbsG: Int = 278,
    val effectiveFatG: Int = 63,
    val effectiveWaterMl: Int = 2625
)

@Immutable
data class CalendarSectionState(
    val selectedMonth: YearMonth,
    val selectedDateEpochDay: Long,
    val badges: Map<Long, DayCalendarBadge>,
    val monthlyWorkoutsCompleted: Int,
    val monthlyTargetHits: Int,
    val monthlyLoggedDays: Int,
    val currentNutritionStreak: Int,
    val selectedDateStatus: DailyTargetStatus,
    val selectedDateWorkouts: List<WorkoutSessionModel>,
    val selectedDateMeals: List<MealLogModel>
)

@Immutable
data class ActivitySectionState(
    val showWeekly: Boolean = true,
    val dateRangeSubtitle: String,
    val todaySteps: Int,
    val stepGoal: Int,
    val activeBurnKcal: Int,
    val walkingBurnKcal: Int,
    val workoutBurnKcal: Int,
    val stepsDisplayCount: Int,
    val weeklyBarPoints: List<StepsBarPoint>,
    val insightTiles: List<ActivityInsightTile>,
    val history14Days: List<DailyActivityRecord>
)

@Immutable
data class PhysiqueSectionState(
    val latestWeightKg: Double,
    val latestMovingAvgKg: Double,
    val goalWeightKg: Double,
    val weeklyPaceLabel: String,
    val chartRawPoints: List<WeightChartPoint>,
    val chartAvgPoints: List<WeightChartPoint>,
    val recentWeightLogs: List<WeightLogModel>,
    val todayRecovery: RecoveryCheckInModel?,
    val todayReadinessScore: Int?,
    val todayReadinessLabel: String?,
    val measurementTiles: List<MeasurementDisplayTile>,
    val recentMeasurements: List<BodyMeasurementModel>,
    val latestTapeDraft: TapeMeasurementDraft,
    val selectedPose: ProgressPhotoPose = ProgressPhotoPose.FRONT,
    val progressPhotosForPose: List<ProgressPhotoModel>,
    val beforePhotoId: String? = null,
    val afterPhotoId: String? = null,
    val bodyProfileDraft: BodyProfileDraft
)

@Immutable
sealed interface ProgressUiState {
    data object Loading : ProgressUiState

    @Immutable
    data class Error(val message: String) : ProgressUiState

    @Immutable
    data class Success(
        val selectedTab: ProgressTab = ProgressTab.CALENDAR,
        val todayEpochDay: Long,
        val unitSystem: UnitSystem = UnitSystem.METRIC,
        val calendar: CalendarSectionState,
        val activity: ActivitySectionState,
        val physique: PhysiqueSectionState,
        val activePlanDays: List<Pair<Long, String>> = emptyList()
    ) : ProgressUiState
}

@Immutable
sealed interface ProgressEffect {
    data class ShowSnackbar(
        val message: String,
        val undoActionLabel: String? = null
    ) : ProgressEffect

    data class StartWorkoutForDate(
        val epochDay: Long,
        val dayId: Long?
    ) : ProgressEffect

    data class ScanMealForDate(val epochDay: Long) : ProgressEffect
    data class PickMealGalleryForDate(val epochDay: Long) : ProgressEffect
    data class ManualMealForDate(val epochDay: Long) : ProgressEffect
    data object OpenSettings : ProgressEffect
}

sealed interface ProgressUiEvent {
    data class SelectTab(val tab: ProgressTab) : ProgressUiEvent
    data object PreviousMonth : ProgressUiEvent
    data object NextMonth : ProgressUiEvent
    data object JumpToToday : ProgressUiEvent
    data class SelectCalendarDate(val epochDay: Long) : ProgressUiEvent
    data class LogHistoricalWorkout(val epochDay: Long, val dayId: Long?) : ProgressUiEvent
    data class ScanMealPhoto(val epochDay: Long) : ProgressUiEvent
    data class PickMealGallery(val epochDay: Long) : ProgressUiEvent
    data class ManualMealEntry(val epochDay: Long) : ProgressUiEvent
    data class DeleteWorkout(val session: WorkoutSessionModel) : ProgressUiEvent
    data class DeleteMeal(val meal: MealLogModel) : ProgressUiEvent
    data class SetActivityWeekly(val showWeekly: Boolean) : ProgressUiEvent
    data class AddManualSteps(val delta: Int) : ProgressUiEvent
    data class SaveTodaySteps(val steps: Int) : ProgressUiEvent
    data class SaveStepGoal(val goal: Int) : ProgressUiEvent
    data class LogWeight(val displayValue: Double) : ProgressUiEvent
    data class DeleteWeight(val weight: WeightLogModel) : ProgressUiEvent
    data class SaveRecoveryCheckIn(
        val sleepHours: Double,
        val energy: Int,
        val soreness: Int
    ) : ProgressUiEvent
    data class LogTapeMeasurements(val draft: TapeMeasurementDraft) : ProgressUiEvent
    data class DeleteMeasurement(val entry: BodyMeasurementModel) : ProgressUiEvent
    data class SelectPhotoPose(val pose: ProgressPhotoPose) : ProgressUiEvent
    data class SelectComparePhotos(val beforeId: String, val afterId: String) : ProgressUiEvent
    data class AddProgressPhoto(val uriString: String, val pose: ProgressPhotoPose) : ProgressUiEvent
    data class DeleteProgressPhoto(val photoId: String) : ProgressUiEvent
    data class SaveBodyProfile(val draft: BodyProfileDraft) : ProgressUiEvent
    data object UndoLastDelete : ProgressUiEvent
    data object OpenSettings : ProgressUiEvent
    data object Retry : ProgressUiEvent
}
