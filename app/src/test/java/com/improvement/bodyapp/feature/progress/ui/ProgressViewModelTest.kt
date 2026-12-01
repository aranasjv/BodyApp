package com.improvement.bodyapp.feature.progress.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import app.cash.turbine.test
import com.improvement.bodyapp.core.model.AppSettingsSnapshot
import com.improvement.bodyapp.core.model.BodyMeasurementModel
import com.improvement.bodyapp.core.model.DEFAULT_PROFILE_ID
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.core.model.ProgressPhotoModel
import com.improvement.bodyapp.core.model.RecoveryCheckInModel
import com.improvement.bodyapp.core.model.UserProfileModel
import com.improvement.bodyapp.core.model.WeightLogModel
import com.improvement.bodyapp.core.model.WorkoutPlanModel
import com.improvement.bodyapp.core.model.WorkoutSessionModel
import com.improvement.bodyapp.data.media.MealPhotoStorage
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.feature.food.data.NutritionRepository
import com.improvement.bodyapp.feature.progress.data.ActivityRepository
import com.improvement.bodyapp.feature.progress.data.PhysiqueRepository
import com.improvement.bodyapp.feature.settings.data.SettingsRepository
import com.improvement.bodyapp.feature.workouts.data.WorkoutRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModelStore: ViewModelStore
    private var activeVm: ProgressViewModel? = null

    private lateinit var activityRepository: ActivityRepository
    private lateinit var physiqueRepository: PhysiqueRepository
    private lateinit var workoutRepository: WorkoutRepository
    private lateinit var nutritionRepository: NutritionRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var photoStorage: MealPhotoStorage

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModelStore = ViewModelStore()
        activityRepository = mockk(relaxed = true)
        physiqueRepository = mockk(relaxed = true)
        workoutRepository = mockk(relaxed = true)
        nutritionRepository = mockk(relaxed = true)
        settingsRepository = mockk(relaxed = true)
        photoStorage = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        val scopeJob = activeVm?.viewModelScope?.coroutineContext?.get(Job)
        activeVm = null
        viewModelStore.clear()
        testDispatcher.scheduler.advanceUntilIdle()
        val deadline = System.currentTimeMillis() + 500L
        while (scopeJob != null && !scopeJob.isCompleted && System.currentTimeMillis() < deadline) {
            Thread.sleep(5)
            testDispatcher.scheduler.advanceUntilIdle()
        }
        Dispatchers.resetMain()
    }

    private fun stubHappyPath(
        unitSystem: UnitSystem = UnitSystem.METRIC,
        meals: List<MealLogModel> = emptyList(),
        sessions: List<WorkoutSessionModel> = emptyList(),
        weights: List<WeightLogModel> = emptyList(),
        measurements: List<BodyMeasurementModel> = emptyList(),
        stepsMap: Map<Long, Int> = emptyMap()
    ) {
        every { physiqueRepository.observeProfile() } returns flowOf(UserProfileModel(unitSystem = unitSystem))
        every { settingsRepository.settingsFlow } returns flowOf(AppSettingsSnapshot(unitSystem = unitSystem, stepGoal = 8_000))
        every { nutritionRepository.observeMealsForActiveProfile() } returns flowOf(meals)
        every { workoutRepository.observeSessionsForActiveProfile() } returns flowOf(sessions)
        every { workoutRepository.observePlans() } returns flowOf(emptyList<WorkoutPlanModel>())
        every { activityRepository.observeDailyStepsMapForActiveProfile() } returns flowOf(stepsMap)
        every { physiqueRepository.observeWeightLogsForActiveProfile() } returns flowOf(weights)
        every { physiqueRepository.observeMeasurementsForActiveProfile() } returns flowOf(measurements)
        every { physiqueRepository.observeProgressPhotosForActiveProfile() } returns flowOf(emptyList<ProgressPhotoModel>())
        every { physiqueRepository.observeRecoveryByDayForActiveProfile() } returns flowOf(emptyMap<Long, RecoveryCheckInModel>())
    }

    private fun createViewModel(): ProgressViewModel {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ProgressViewModel(
                    activityRepository = activityRepository,
                    physiqueRepository = physiqueRepository,
                    workoutRepository = workoutRepository,
                    nutritionRepository = nutritionRepository,
                    settingsRepository = settingsRepository,
                    photoStorage = photoStorage
                ) as T
            }
        }
        return ViewModelProvider(viewModelStore, factory)[ProgressViewModel::class.java].also {
            activeVm = it
        }
    }

    @Test
    fun uiState_transitionsFromLoadingToSuccess_andSwitchesProgressTabs() = runTest(testDispatcher) {
        val today = CalendarUtils.todayEpochDay()
        stubHappyPath(
            weights = listOf(
                WeightLogModel(1L, DEFAULT_PROFILE_ID, today - 2, 75.0),
                WeightLogModel(2L, DEFAULT_PROFILE_ID, today, 74.4)
            ),
            stepsMap = mapOf(today to 9_200)
        )

        val vm = createViewModel()
        vm.uiState.test {
            assertEquals(ProgressUiState.Loading, awaitItem())
            val initial = awaitItem() as ProgressUiState.Success
            assertEquals(ProgressTab.CALENDAR, initial.selectedTab)
            assertEquals(9_200, initial.activity.todaySteps)
            assertEquals(74.4, initial.physique.latestWeightKg, 0.01)

            vm.onEvent(ProgressUiEvent.SelectTab(ProgressTab.ACTIVITY))
            val activityState = awaitItem() as ProgressUiState.Success
            assertEquals(ProgressTab.ACTIVITY, activityState.selectedTab)

            vm.onEvent(ProgressUiEvent.SelectTab(ProgressTab.PHYSIQUE))
            val physiqueState = awaitItem() as ProgressUiState.Success
            assertEquals(ProgressTab.PHYSIQUE, physiqueState.selectedTab)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun logWeightAndTapeMeasurements_delegateToPhysiqueRepository() = runTest(testDispatcher) {
        stubHappyPath(unitSystem = UnitSystem.METRIC)
        val measurementSlot = slot<BodyMeasurementModel>()
        coEvery { physiqueRepository.logBodyWeight(any(), any(), any()) } returns Unit
        coEvery { physiqueRepository.saveMeasurement(capture(measurementSlot)) } returns Unit

        val vm = createViewModel()
        vm.uiState.test {
            awaitItem() // Loading
            awaitItem() // Success

            vm.onEvent(ProgressUiEvent.LogWeight(73.6))
            vm.onEvent(
                ProgressUiEvent.LogTapeMeasurements(
                    TapeMeasurementDraft(
                        waist = "81.5",
                        chest = "102",
                        arms = "36.5",
                        thighs = "",
                        hips = "",
                        neck = "38"
                    )
                )
            )
            advanceUntilIdle()

            val today = CalendarUtils.todayEpochDay()
            coVerify(exactly = 1) { physiqueRepository.logBodyWeight(today, 73.6, "") }
            coVerify(exactly = 1) { physiqueRepository.saveMeasurement(any()) }
            assertEquals(81.5, measurementSlot.captured.waistCm!!, 0.01)
            assertEquals(102.0, measurementSlot.captured.chestCm!!, 0.01)
            assertEquals(36.5, measurementSlot.captured.armsCm!!, 0.01)
            assertEquals(38.0, measurementSlot.captured.neckCm!!, 0.01)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deleteMealWeightAndMeasurement_supportUndoRestorationAndEmitSnackbarEffects() = runTest(testDispatcher) {
        val today = CalendarUtils.todayEpochDay()
        val meal = MealLogModel(
            id = 5L,
            profileId = DEFAULT_PROFILE_ID,
            dateEpochDay = today,
            mealType = MealType.DINNER,
            timestampMillis = 100L,
            title = "Chicken Adobo",
            calories = 540,
            proteinG = 46.0,
            carbsG = 52.0,
            fatG = 14.0
        )
        val weight = WeightLogModel(id = 7L, profileId = DEFAULT_PROFILE_ID, dateEpochDay = today, weightKg = 74.2, notes = "AM")
        val measurement = BodyMeasurementModel(id = "meas_1", profileId = DEFAULT_PROFILE_ID, dateEpochDay = today, waistCm = 80.0)

        stubHappyPath()
        coEvery { nutritionRepository.deleteMeal(5L) } returns Unit
        coEvery { nutritionRepository.upsertMeal(any()) } returns 99L
        coEvery { physiqueRepository.deleteWeightLog(7L) } returns Unit
        coEvery { physiqueRepository.logBodyWeight(any(), any(), any()) } returns Unit
        coEvery { physiqueRepository.deleteMeasurement("meas_1") } returns Unit
        coEvery { physiqueRepository.saveMeasurement(any()) } returns Unit

        val vm = createViewModel()
        vm.effects.test {
            // 1. Delete & Undo Meal
            vm.onEvent(ProgressUiEvent.DeleteMeal(meal))
            advanceUntilIdle()
            val deleteMealEffect = awaitItem() as ProgressEffect.ShowSnackbar
            assertEquals("Undo", deleteMealEffect.undoActionLabel)
            coVerify(exactly = 1) { nutritionRepository.deleteMeal(5L) }

            vm.onEvent(ProgressUiEvent.UndoLastDelete)
            advanceUntilIdle()
            assertNotNull(awaitItem() as ProgressEffect.ShowSnackbar)
            coVerify(exactly = 1) { nutritionRepository.upsertMeal(meal.copy(id = 0L)) }

            // 2. Delete & Undo Weight
            vm.onEvent(ProgressUiEvent.DeleteWeight(weight))
            advanceUntilIdle()
            val deleteWeightEffect = awaitItem() as ProgressEffect.ShowSnackbar
            assertEquals("Undo", deleteWeightEffect.undoActionLabel)

            vm.onEvent(ProgressUiEvent.UndoLastDelete)
            advanceUntilIdle()
            assertNotNull(awaitItem() as ProgressEffect.ShowSnackbar)
            coVerify(exactly = 1) { physiqueRepository.logBodyWeight(today, 74.2, "AM") }

            // 3. Delete & Undo Measurement
            vm.onEvent(ProgressUiEvent.DeleteMeasurement(measurement))
            advanceUntilIdle()
            val deleteMeasEffect = awaitItem() as ProgressEffect.ShowSnackbar
            assertEquals("Undo", deleteMeasEffect.undoActionLabel)

            vm.onEvent(ProgressUiEvent.UndoLastDelete)
            advanceUntilIdle()
            assertNotNull(awaitItem() as ProgressEffect.ShowSnackbar)
            coVerify(exactly = 1) { physiqueRepository.saveMeasurement(measurement) }

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun repositoryFailure_emitsErrorStateAndRecoversOnRetry() = runTest(testDispatcher) {
        var shouldFail = true
        stubHappyPath()
        every { physiqueRepository.observeProfile() } answers {
            flow {
                if (shouldFail) {
                    throw RuntimeException("Storage unavailable")
                } else {
                    emit(UserProfileModel())
                }
            }
        }

        val vm = createViewModel()
        vm.uiState.test {
            assertEquals(ProgressUiState.Loading, awaitItem())
            val error = awaitItem() as ProgressUiState.Error
            assertTrue(error.message.contains("Storage unavailable"))

            shouldFail = false
            vm.onEvent(ProgressUiEvent.Retry)
            val recovered = awaitItem()
            assertTrue(recovered is ProgressUiState.Success)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
