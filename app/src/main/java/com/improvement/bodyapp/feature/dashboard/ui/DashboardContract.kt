package com.improvement.bodyapp.feature.dashboard.ui

import androidx.compose.runtime.Immutable
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.core.model.RecoveryCheckInModel
import com.improvement.bodyapp.core.model.WorkoutDayModel
import com.improvement.bodyapp.domain.DailyTargetStatus
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutCoachInsight

@Immutable
data class DashboardData(
    val todayEpochDay: Long,
    val greetingTitle: String,
    val dateSubtitle: String,
    val themeMode: ThemeMode,
    val unitSystem: UnitSystem,
    val currentNutritionStreak: Int,
    val currentWorkoutStreak: Int,
    val todayRecovery: RecoveryCheckInModel?,
    val activeNudgeMessage: String?,
    val scheduledDay: WorkoutDayModel?,
    val activePlanName: String?,
    val todayWorkoutsCompleted: Int,
    val coachInsight: WorkoutCoachInsight,
    val isRefreshingCoach: Boolean,
    val isCoachSheetOpen: Boolean,
    val todayStatus: DailyTargetStatus,
    val effectiveCalories: Int,
    val effectiveProteinG: Int,
    val effectiveCarbsG: Int,
    val effectiveFatG: Int,
    val effectiveWaterMl: Int,
    val todaySteps: Int,
    val stepGoal: Int,
    val todayStepCalories: Int,
    val todayStepDistanceKm: Double,
    val todayWorkoutCalories: Int,
    val todayTotalActiveBurn: Int,
    val todayHydrationMl: Int,
    val sevenDayStatuses: List<DailyTargetStatus>,
    val todayMeals: List<MealLogModel>,
    val snackbarMessage: String? = null
)

@Immutable
sealed interface DashboardUiState {
    data object Loading : DashboardUiState
    data class Success(val data: DashboardData) : DashboardUiState
    data class Error(val message: String) : DashboardUiState
}

sealed interface DashboardUiEvent {
    data class StartScheduledWorkout(val dayId: Long) : DashboardUiEvent
    data object StartQuickWorkout : DashboardUiEvent
    data object OpenWorkoutsTab : DashboardUiEvent
    data object OpenAiMealScan : DashboardUiEvent
    data object OpenManualMeal : DashboardUiEvent
    data class AddSteps(val delta: Int) : DashboardUiEvent
    data class AddWater(val deltaMl: Int) : DashboardUiEvent
    data object CycleTheme : DashboardUiEvent
    data object OpenSettings : DashboardUiEvent
    data object OpenCoachDetail : DashboardUiEvent
    data object DismissCoachDetail : DashboardUiEvent
    data object RefreshCoach : DashboardUiEvent
    data object OpenFoodTab : DashboardUiEvent
    data class OpenProgressTab(
        val initialSectionIndex: Int = 0,
        val selectedEpochDay: Long? = null
    ) : DashboardUiEvent
    data object OpenRecoveryCheckIn : DashboardUiEvent
    data object Retry : DashboardUiEvent
    data object ClearSnackbar : DashboardUiEvent
}
