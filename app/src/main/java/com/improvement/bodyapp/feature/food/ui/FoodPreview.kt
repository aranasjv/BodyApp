package com.improvement.bodyapp.feature.food.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.domain.AdaptiveCalorieRecommendation
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.DailyHitState
import com.improvement.bodyapp.domain.DailyNutritionTotals
import com.improvement.bodyapp.domain.DailyTargetStatus
import com.improvement.bodyapp.domain.FoodAnalysisResult
import com.improvement.bodyapp.domain.FoodItemEstimate
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.domain.ProteinPacingSlot
import com.improvement.bodyapp.domain.ProteinPacingSummary
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.ui.theme.BodyAppTheme

private val previewMeal1 = MealLogModel(
    id = 1L,
    dateEpochDay = 20_000L,
    mealType = MealType.BREAKFAST,
    timestampMillis = 1_730_000_000_000L,
    title = "Tuna Omelette + Garlic Rice",
    calories = 480,
    proteinG = 38.0,
    carbsG = 46.0,
    fatG = 14.0,
    analysisSource = AnalysisSource.MANUAL,
    isFavorite = true
)

private val previewMeal2 = MealLogModel(
    id = 2L,
    dateEpochDay = 20_000L,
    mealType = MealType.LUNCH,
    timestampMillis = 1_730_015_000_000L,
    title = "Grilled Chicken Rice Bowl",
    calories = 560,
    proteinG = 48.0,
    carbsG = 54.0,
    fatG = 15.0,
    analysisSource = AnalysisSource.GEMINI,
    isFavorite = false
)

private val previewDiaryState = FoodUiState.Success(
    selectedDateEpochDay = 20_000L,
    todayEpochDay = 20_000L,
    activeTab = FoodTab.DIARY,
    unitSystem = UnitSystem.METRIC,
    hasAiKey = true,
    dailyStatus = DailyTargetStatus(
        dateEpochDay = 20_000L,
        totals = DailyNutritionTotals(20_000L, 1040, 86.0, 100.0, 29.0, 2),
        calorieTarget = 2100,
        proteinTargetG = 155,
        carbsTargetG = 220,
        fatTargetG = 65,
        caloriesHit = false,
        proteinHit = false,
        isFullHit = false,
        state = DailyHitState.IN_PROGRESS
    ),
    proteinPacing = ProteinPacingSummary(
        slots = listOf(
            ProteinPacingSlot(MealType.BREAKFAST, 38.0, 39, true),
            ProteinPacingSlot(MealType.LUNCH, 48.0, 39, true),
            ProteinPacingSlot(MealType.SNACK, 0.0, 39, false),
            ProteinPacingSlot(MealType.DINNER, 0.0, 39, false)
        ),
        totalProteinG = 86.0,
        targetProteinG = 155
    ),
    adaptiveCalorie = AdaptiveCalorieRecommendation(
        avg7dIntake = 2040,
        avg7dActiveBurn = 420,
        weeklyWeightPaceKg = -0.35,
        currentTargetCalories = 2100,
        recommendedCalories = 2100,
        deltaCalories = 0,
        headline = "Right on pace",
        guidance = "Keeping 2100 kcal keeps you smoothly on track for lose fat.",
        loggedDaysCount = 6
    ),
    loggedMeals = listOf(previewMeal1, previewMeal2),
    favoriteMeals = listOf(previewMeal1),
    yesterdayHighlight = previewMeal2,
    loggedMealTitlesNormalized = setOf("tuna omelette + garlic rice"),
    checkedGroceryKeys = emptySet(),
    scanDraft = FoodScanDraft()
)

private val previewScanDraft = FoodScanDraft(
    isOpen = true,
    targetDateEpochDay = 20_000L,
    photoPath = null,
    isAnalyzing = false,
    analysis = FoodAnalysisResult(
        title = "Grilled Chicken & Rice Bowl",
        calories = 540,
        proteinG = 42.0,
        carbsG = 52.0,
        fatG = 16.0,
        items = listOf(
            FoodItemEstimate("Grilled Chicken Breast", "150 g", 248, 36.0, 0.0, 5.4),
            FoodItemEstimate("Steamed Jasmine Rice", "1 cup", 205, 4.2, 44.5, 0.4),
            FoodItemEstimate("Avocado & Greens", "1/2 cup", 87, 1.8, 7.5, 10.2)
        ),
        confidenceNote = "Analyzed with Gemini 2.5 Flash — uncheck any item to adjust.",
        source = AnalysisSource.GEMINI
    ),
    detectedItems = listOf(
        DetectedFoodItemUi(0, FoodItemEstimate("Grilled Chicken Breast", "150 g", 248, 36.0, 0.0, 5.4), true),
        DetectedFoodItemUi(1, FoodItemEstimate("Steamed Jasmine Rice", "1 cup", 205, 4.2, 44.5, 0.4), true),
        DetectedFoodItemUi(2, FoodItemEstimate("Avocado & Greens", "1/2 cup", 87, 1.8, 7.5, 10.2), false)
    ),
    portionScale = 1.0f,
    baseCalories = 540,
    baseProteinG = 42.0,
    baseCarbsG = 52.0,
    baseFatG = 16.0,
    mealType = MealType.LUNCH,
    title = "Grilled Chicken & Rice Bowl",
    caloriesText = "453",
    proteinText = "40.2",
    carbsText = "44.5",
    fatText = "5.8"
)

@Preview(name = "Food Diary Light", showBackground = true)
@Composable
private fun FoodDiaryLightPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface {
            FoodScreen(uiState = previewDiaryState, onEvent = {})
        }
    }
}

@Preview(name = "Food Diary Dark", showBackground = true)
@Composable
private fun FoodDiaryDarkPreview() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface {
            FoodScreen(uiState = previewDiaryState, onEvent = {})
        }
    }
}

@Preview(name = "Food PH Plan Light", showBackground = true)
@Composable
private fun FoodPhPlanLightPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface {
            FoodScreen(
                uiState = previewDiaryState.copy(activeTab = FoodTab.PH_PLAN),
                onEvent = {}
            )
        }
    }
}

@Preview(name = "Food Empty Dark", showBackground = true)
@Composable
private fun FoodEmptyDarkPreview() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface {
            FoodScreen(
                uiState = previewDiaryState.copy(
                    hasAiKey = false,
                    loggedMeals = emptyList(),
                    favoriteMeals = emptyList(),
                    yesterdayHighlight = null,
                    dailyStatus = previewDiaryState.dailyStatus.copy(
                        totals = DailyNutritionTotals(20_000L, 0, 0.0, 0.0, 0.0, 0),
                        state = DailyHitState.NO_DATA
                    )
                ),
                onEvent = {}
            )
        }
    }
}

@Preview(name = "FoodScanSheet Light", showBackground = true)
@Composable
private fun FoodScanSheetLightPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface {
            FoodScanSheetContent(
                draft = previewScanDraft,
                hasApiKey = true,
                onEvent = {}
            )
        }
    }
}

@Preview(name = "FoodScanSheet Dark", showBackground = true)
@Composable
private fun FoodScanSheetDarkPreview() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface {
            FoodScanSheetContent(
                draft = previewScanDraft,
                hasApiKey = false,
                onEvent = {}
            )
        }
    }
}
