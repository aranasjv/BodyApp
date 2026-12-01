package com.improvement.bodyapp.feature.food.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.improvement.bodyapp.core.model.AppSettingsSnapshot
import com.improvement.bodyapp.core.model.DEFAULT_PROFILE_ID
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.core.model.UserProfileModel
import com.improvement.bodyapp.core.network.GeminiVisionClient
import com.improvement.bodyapp.data.media.MealPhotoStorage
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.FoodAnalysisResult
import com.improvement.bodyapp.domain.FoodItemEstimate
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.feature.food.data.NutritionRepository
import com.improvement.bodyapp.feature.progress.data.ActivityRepository
import com.improvement.bodyapp.feature.progress.data.PhysiqueRepository
import com.improvement.bodyapp.feature.settings.data.SettingsRepository
import com.improvement.bodyapp.feature.workouts.data.WorkoutRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FoodViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModelStore: ViewModelStore

    private lateinit var nutritionRepository: NutritionRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var physiqueRepository: PhysiqueRepository
    private lateinit var activityRepository: ActivityRepository
    private lateinit var workoutRepository: WorkoutRepository
    private lateinit var geminiVisionClient: GeminiVisionClient
    private lateinit var photoStorage: MealPhotoStorage

    private lateinit var checkedGroceryFlow: MutableStateFlow<Set<String>>

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModelStore = ViewModelStore()
        nutritionRepository = mockk(relaxed = true)
        settingsRepository = mockk(relaxed = true)
        physiqueRepository = mockk(relaxed = true)
        activityRepository = mockk(relaxed = true)
        workoutRepository = mockk(relaxed = true)
        geminiVisionClient = mockk(relaxed = true)
        photoStorage = mockk(relaxed = true)
        checkedGroceryFlow = MutableStateFlow(emptySet())

        every { nutritionRepository.observeMealsForActiveProfile() } returns flowOf(emptyList())
        every { nutritionRepository.observeFavoriteMealsForActiveProfile() } returns flowOf(emptyList())
        every { nutritionRepository.observeCheckedGroceryKeys() } returns checkedGroceryFlow
        every { physiqueRepository.observeProfile() } returns flowOf(UserProfileModel())
        every { settingsRepository.settingsFlow } returns flowOf(AppSettingsSnapshot())
        every { physiqueRepository.observeWeightLogEntitiesForActiveProfile() } returns flowOf(emptyList())
        every { activityRepository.observeDailyStepsMapForActiveProfile() } returns flowOf(emptyMap())
        every { workoutRepository.observeSessionsWithSetsForActiveProfile() } returns flowOf(emptyList())
        coEvery { settingsRepository.getGeminiApiKey() } returns "AIza-key"
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        testDispatcher.scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
    }

    private fun createViewModel(): FoodViewModel {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return FoodViewModel(
                    nutritionRepository = nutritionRepository,
                    settingsRepository = settingsRepository,
                    physiqueRepository = physiqueRepository,
                    activityRepository = activityRepository,
                    workoutRepository = workoutRepository,
                    geminiVisionClient = geminiVisionClient,
                    photoStorage = photoStorage
                ) as T
            }
        }
        return ViewModelProvider(viewModelStore, factory)[FoodViewModel::class.java]
    }

    private suspend fun ReceiveTurbine<FoodUiState>.awaitSuccessMatching(
        predicate: (FoodUiState.Success) -> Boolean
    ): FoodUiState.Success {
        while (true) {
            val item = awaitItem()
            if (item is FoodUiState.Success && predicate(item)) {
                return item
            }
        }
    }

    @Test
    fun selectTab_switchesBetweenDailyDiaryAndPhMealPlan() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.uiState.test {
            assertEquals(FoodUiState.Loading, awaitItem())
            val initial = awaitSuccessMatching { it.activeTab == FoodTab.DIARY }
            assertEquals(FoodTab.DIARY, initial.activeTab)

            vm.onEvent(FoodUiEvent.SelectTab(FoodTab.PH_PLAN))
            val phTab = awaitSuccessMatching { it.activeTab == FoodTab.PH_PLAN }
            assertEquals(FoodTab.PH_PLAN, phTab.activeTab)

            vm.onEvent(FoodUiEvent.SelectTab(FoodTab.DIARY))
            val backToDiary = awaitSuccessMatching { it.activeTab == FoodTab.DIARY }
            assertEquals(FoodTab.DIARY, backToDiary.activeTab)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun photoScan_checkableDetectedItemsAndPortionScaler_updatesCaloriesAndMacrosLive() =
        runTest(testDispatcher) {
            val mockUri = mockk<Uri>(relaxed = true)
            coEvery { photoStorage.persistCompressedPhoto(mockUri) } returns "/data/meal_photos/bowl.jpg"
            coEvery { geminiVisionClient.analyzeFoodPhoto("/data/meal_photos/bowl.jpg") } returns FoodAnalysisResult(
                title = "Chicken Rice Bowl",
                calories = 500,
                proteinG = 40.0,
                carbsG = 50.0,
                fatG = 10.0,
                items = listOf(
                    FoodItemEstimate("Chicken Breast", "150g", 300, 36.0, 0.0, 8.0),
                    FoodItemEstimate("Steamed Rice", "1 cup", 200, 4.0, 50.0, 2.0)
                ),
                confidenceNote = "Clear plate",
                source = AnalysisSource.GEMINI
            )

            val vm = createViewModel()
            advanceUntilIdle()
            vm.uiState.test {
                awaitSuccessMatching { !it.scanDraft.isOpen }

                vm.onPhotoCaptured(mockUri)
                advanceUntilIdle()

                val scanned = awaitSuccessMatching { it.scanDraft.isOpen && !it.scanDraft.isAnalyzing && it.scanDraft.caloriesText == "500" }
                assertTrue(scanned.scanDraft.isOpen)
                assertEquals("500", scanned.scanDraft.caloriesText)
                assertEquals(2, scanned.scanDraft.detectedItems.size)

                // Uncheck Rice (index 1) -> leaves Chicken only (300 kcal, 36g P, 0g C, 8g F)
                vm.onEvent(FoodUiEvent.ToggleDetectedItem(1))
                advanceUntilIdle()
                val withoutRice = awaitSuccessMatching { it.scanDraft.caloriesText == "300" }
                assertEquals("300", withoutRice.scanDraft.caloriesText)
                assertEquals("36", withoutRice.scanDraft.proteinText)

                // Scale 1.5x -> 450 kcal, 54g P, 12g F
                vm.onEvent(FoodUiEvent.SetPortionScale(1.5f))
                advanceUntilIdle()
                val scaled15 = awaitSuccessMatching { it.scanDraft.caloriesText == "450" }
                assertEquals("450", scaled15.scanDraft.caloriesText)
                assertEquals("54", scaled15.scanDraft.proteinText)
                assertEquals("12", scaled15.scanDraft.fatText)

                // Scale 0.5x -> 150 kcal, 18g P
                vm.onEvent(FoodUiEvent.SetPortionScale(0.5f))
                advanceUntilIdle()
                val scaled05 = awaitSuccessMatching { it.scanDraft.caloriesText == "150" }
                assertEquals("150", scaled05.scanDraft.caloriesText)
                assertEquals("18", scaled05.scanDraft.proteinText)

                // Scale 2.0x -> 600 kcal, 72g P
                vm.onEvent(FoodUiEvent.SetPortionScale(2.0f))
                advanceUntilIdle()
                val scaled20 = awaitSuccessMatching { it.scanDraft.caloriesText == "600" }
                assertEquals("600", scaled20.scanDraft.caloriesText)
                assertEquals("72", scaled20.scanDraft.proteinText)

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun deleteMealAndUndoDelete_delegatesToNutritionRepositoryAndEmitsUndoEffect() =
        runTest(testDispatcher) {
            val meal = MealLogModel(
                id = 42L,
                profileId = DEFAULT_PROFILE_ID,
                dateEpochDay = CalendarUtils.todayEpochDay(),
                mealType = MealType.LUNCH,
                timestampMillis = 1234L,
                title = "Chicken Inasal",
                calories = 600,
                proteinG = 50.0,
                carbsG = 72.0,
                fatG = 11.0
            )
            coEvery { nutritionRepository.deleteMeal(42L) } returns Unit
            coEvery { nutritionRepository.upsertMeal(any()) } returns 43L

            val vm = createViewModel()
            vm.effects.test {
                vm.onEvent(FoodUiEvent.DeleteMeal(meal))
                advanceUntilIdle()
                val deleteEffect = awaitItem() as FoodEffect.ShowSnackbar
                assertEquals(meal, deleteEffect.undoMeal)
                coVerify(exactly = 1) { nutritionRepository.deleteMeal(42L) }

                vm.onEvent(FoodUiEvent.UndoDeleteMeal(meal))
                advanceUntilIdle()
                val restoreEffect = awaitItem() as FoodEffect.ShowSnackbar
                assertTrue(restoreEffect.message.contains("Restored"))
                coVerify(exactly = 1) { nutritionRepository.upsertMeal(meal.copy(id = 0L)) }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun groceryChecklistToggleAndReset_delegatesToRoomBackedRepository() = runTest(testDispatcher) {
        coEvery { nutritionRepository.toggleGroceryItem(any(), any()) } answers {
            val key = firstArg<String>()
            val checked = secondArg<Boolean>()
            checkedGroceryFlow.value = if (checked) {
                checkedGroceryFlow.value + key
            } else {
                checkedGroceryFlow.value - key
            }
        }
        coEvery { nutritionRepository.resetGroceryChecklist() } answers {
            checkedGroceryFlow.value = emptySet()
        }

        val vm = createViewModel()
        advanceUntilIdle()
        vm.uiState.test {
            awaitSuccessMatching { it.checkedGroceryKeys.isEmpty() }

            vm.onEvent(FoodUiEvent.ToggleGroceryItem("day_1_Chicken breast"))
            advanceUntilIdle()
            val afterCheck = awaitSuccessMatching { "day_1_Chicken breast" in it.checkedGroceryKeys }
            assertTrue("day_1_Chicken breast" in afterCheck.checkedGroceryKeys)
            coVerify(exactly = 1) { nutritionRepository.toggleGroceryItem("day_1_Chicken breast", true) }

            vm.onEvent(FoodUiEvent.ResetGroceryChecklist)
            advanceUntilIdle()
            val afterReset = awaitSuccessMatching { it.checkedGroceryKeys.isEmpty() }
            assertTrue(afterReset.checkedGroceryKeys.isEmpty())
            coVerify(exactly = 1) { nutritionRepository.resetGroceryChecklist() }
            cancelAndIgnoreRemainingEvents()
        }
    }
}
