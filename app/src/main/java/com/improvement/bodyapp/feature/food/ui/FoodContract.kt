package com.improvement.bodyapp.feature.food.ui

import androidx.compose.runtime.Immutable
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.data.food.PlannedPhMeal
import com.improvement.bodyapp.domain.AdaptiveCalorieRecommendation
import com.improvement.bodyapp.domain.DailyTargetStatus
import com.improvement.bodyapp.domain.FoodAnalysisResult
import com.improvement.bodyapp.domain.FoodItemEstimate
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.domain.ProteinPacingSummary
import com.improvement.bodyapp.domain.UnitSystem

enum class FoodTab {
    DIARY,
    PH_PLAN
}

@Immutable
data class DetectedFoodItemUi(
    val index: Int,
    val estimate: FoodItemEstimate,
    val isIncluded: Boolean = true
)

@Immutable
data class FoodScanDraft(
    val isOpen: Boolean = false,
    val targetDateEpochDay: Long = 0L,
    val photoPath: String? = null,
    val isAnalyzing: Boolean = false,
    val analysis: FoodAnalysisResult? = null,
    val detectedItems: List<DetectedFoodItemUi> = emptyList(),
    val portionScale: Float = 1.0f,
    val baseCalories: Int = 0,
    val baseProteinG: Double = 0.0,
    val baseCarbsG: Double = 0.0,
    val baseFatG: Double = 0.0,
    val mealType: MealType = MealType.LUNCH,
    val title: String = "",
    val caloriesText: String = "",
    val proteinText: String = "",
    val carbsText: String = "",
    val fatText: String = "",
    val notes: String = "",
    val editingMealId: Long? = null,
    val titleError: String? = null,
    val caloriesError: String? = null
)

@Immutable
sealed interface FoodUiState {
    data object Loading : FoodUiState

    @Immutable
    data class Success(
        val selectedDateEpochDay: Long,
        val todayEpochDay: Long,
        val activeTab: FoodTab,
        val unitSystem: UnitSystem,
        val hasAiKey: Boolean,
        val dailyStatus: DailyTargetStatus,
        val proteinPacing: ProteinPacingSummary,
        val adaptiveCalorie: AdaptiveCalorieRecommendation,
        val loggedMeals: List<MealLogModel>,
        val favoriteMeals: List<MealLogModel>,
        val yesterdayHighlight: MealLogModel?,
        val loggedMealTitlesNormalized: Set<String>,
        val checkedGroceryKeys: Set<String>,
        val scanDraft: FoodScanDraft
    ) : FoodUiState

    @Immutable
    data class Error(val message: String) : FoodUiState
}

@Immutable
sealed interface FoodUiEvent {
    data class SelectDate(val epochDay: Long) : FoodUiEvent
    data class SelectTab(val tab: FoodTab) : FoodUiEvent
    data object RequestCameraCapture : FoodUiEvent
    data object RequestGalleryPick : FoodUiEvent
    data object OpenManualEntry : FoodUiEvent
    data class OpenEditMeal(val meal: MealLogModel) : FoodUiEvent
    data class UpdateScanFields(
        val title: String? = null,
        val caloriesText: String? = null,
        val proteinText: String? = null,
        val carbsText: String? = null,
        val fatText: String? = null,
        val notes: String? = null,
        val mealType: MealType? = null
    ) : FoodUiEvent
    data class ToggleDetectedItem(val index: Int) : FoodUiEvent
    data class SetPortionScale(val scale: Float) : FoodUiEvent
    data object RecalculateCaloriesFromMacros : FoodUiEvent
    data object RetryPhotoAnalysis : FoodUiEvent
    data object DismissScanSheet : FoodUiEvent
    data object SaveScanMeal : FoodUiEvent
    data class DeleteMeal(val meal: MealLogModel) : FoodUiEvent
    data class UndoDeleteMeal(val meal: MealLogModel) : FoodUiEvent
    data class ToggleFavoriteMeal(val meal: MealLogModel) : FoodUiEvent
    data class RelogMeal(val meal: MealLogModel) : FoodUiEvent
    data class LogPlannedPhMeal(val meal: PlannedPhMeal) : FoodUiEvent
    data class ToggleGroceryItem(val key: String) : FoodUiEvent
    data object ResetGroceryChecklist : FoodUiEvent
    data class ApplyAdaptiveCalorieTarget(val calories: Int) : FoodUiEvent
    data object OpenSettingsPreservingDraft : FoodUiEvent
    data object Retry : FoodUiEvent
}

@Immutable
sealed interface FoodEffect {
    data class ShowSnackbar(
        val message: String,
        val undoMeal: MealLogModel? = null
    ) : FoodEffect
    data class LaunchCamera(val captureUriString: String) : FoodEffect
    data object LaunchGallery : FoodEffect
    data object NavigateToSettings : FoodEffect
}
