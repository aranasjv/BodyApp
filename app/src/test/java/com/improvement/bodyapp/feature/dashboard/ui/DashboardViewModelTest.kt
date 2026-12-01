package com.improvement.bodyapp.feature.dashboard.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.improvement.bodyapp.core.model.AppSettingsSnapshot
import com.improvement.bodyapp.core.model.DEFAULT_PROFILE_ID
import com.improvement.bodyapp.core.model.ExerciseTemplateModel
import com.improvement.bodyapp.core.model.HydrationLogModel
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.core.model.RecoveryCheckInModel
import com.improvement.bodyapp.core.model.UserProfileModel
import com.improvement.bodyapp.core.model.WorkoutDayModel
import com.improvement.bodyapp.core.model.WorkoutPlanModel
import com.improvement.bodyapp.core.network.DeepSeekCoachClient
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.MealType
import com.improvement.bodyapp.domain.SplitType
import com.improvement.bodyapp.domain.ThemeMode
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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModelStore: ViewModelStore

    private lateinit var workoutRepository: WorkoutRepository
    private lateinit var nutritionRepository: NutritionRepository
    private lateinit var activityRepository: ActivityRepository
    private lateinit var physiqueRepository: PhysiqueRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var coachClient: DeepSeekCoachClient

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModelStore = ViewModelStore()
        workoutRepository = mockk(relaxed = true)
        nutritionRepository = mockk(relaxed = true)
        activityRepository = mockk(relaxed = true)
        physiqueRepository = mockk(relaxed = true)
        settingsRepository = mockk(relaxed = true)
        coachClient = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        testDispatcher.scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
    }

    private fun stubHappyPath(
        plans: List<WorkoutPlanModel> = emptyList(),
        meals: List<MealLogModel> = emptyList(),
        stepsMap: Map<Long, Int> = emptyMap()
    ) {
        every { workoutRepository.observePlans() } returns flowOf(plans)
        every { workoutRepository.observePlansWithDays() } returns flowOf(emptyList())
        every { workoutRepository.observeSessionsWithSetsForActiveProfile() } returns flowOf(emptyList())
        every { nutritionRepository.observeMealsForActiveProfile() } returns flowOf(meals)
        every { nutritionRepository.observeHydrationForActiveProfile() } returns flowOf(emptyList<HydrationLogModel>())
        every { physiqueRepository.observeProfile() } returns flowOf(UserProfileModel())
        every { activityRepository.observeDailyStepsMapForActiveProfile() } returns flowOf(stepsMap)
        every { physiqueRepository.observeRecoveryByDayForActiveProfile() } returns flowOf(emptyMap<Long, RecoveryCheckInModel>())
        every { settingsRepository.settingsFlow } returns flowOf(AppSettingsSnapshot())
    }

    private fun createViewModel(): DashboardViewModel {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DashboardViewModel(
                    workoutRepository = workoutRepository,
                    nutritionRepository = nutritionRepository,
                    activityRepository = activityRepository,
                    physiqueRepository = physiqueRepository,
                    settingsRepository = settingsRepository,
                    coachClient = coachClient
                ) as T
            }
        }
        return ViewModelProvider(viewModelStore, factory)[DashboardViewModel::class.java]
    }

    @Test
    fun uiState_transitionsFromLoadingToSuccess_withTodayMealsAndSteps() = runTest(testDispatcher) {
        val today = CalendarUtils.todayEpochDay()
        val todayDow = CalendarUtils.dayOfWeekNumber(today)
        val plan = WorkoutPlanModel(
            id = 1L,
            name = "Home Gym",
            splitType = SplitType.CUSTOM,
            isActive = true,
            days = listOf(
                WorkoutDayModel(
                    id = 10L,
                    planId = 1L,
                    title = "Upper Push",
                    dayOfWeek = todayDow,
                    exercises = listOf(
                        ExerciseTemplateModel(1L, 10L, "Flat Dumbbell Press", "Chest", 4, "8-10", 90)
                    )
                )
            )
        )
        val meal = MealLogModel(
            id = 1L,
            profileId = DEFAULT_PROFILE_ID,
            dateEpochDay = today,
            mealType = MealType.LUNCH,
            timestampMillis = 1000L,
            title = "Chicken Inasal",
            calories = 600,
            proteinG = 50.0,
            carbsG = 65.0,
            fatG = 12.0
        )
        stubHappyPath(
            plans = listOf(plan),
            meals = listOf(meal),
            stepsMap = mapOf(today to 6_500)
        )

        val vm = createViewModel()
        vm.uiState.test {
            assertEquals(DashboardUiState.Loading, awaitItem())
            val success = awaitItem() as DashboardUiState.Success
            assertEquals("Upper Push", success.data.scheduledDay?.title)
            assertEquals(6_500, success.data.todaySteps)
            assertEquals(600, success.data.todayStatus.totals.calories)
            assertEquals(1, success.data.todayMeals.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun restDay_setsScheduledDayNullInsteadOfFallingBackToMonday() = runTest(testDispatcher) {
        val today = CalendarUtils.todayEpochDay()
        val todayDow = CalendarUtils.dayOfWeekNumber(today)
        val differentDow = if (todayDow == 1) 2 else 1
        val plan = WorkoutPlanModel(
            id = 1L,
            name = "3-Day Split",
            isActive = true,
            days = listOf(
                WorkoutDayModel(id = 20L, planId = 1L, title = "Day A", dayOfWeek = differentDow)
            )
        )
        stubHappyPath(plans = listOf(plan))

        val vm = createViewModel()
        vm.uiState.test {
            assertEquals(DashboardUiState.Loading, awaitItem())
            val success = awaitItem() as DashboardUiState.Success
            assertNull(success.data.scheduledDay)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun addStepsAndAddWater_delegateToRepositories() = runTest(testDispatcher) {
        stubHappyPath()
        coEvery { activityRepository.addManualSteps(any(), any()) } returns Unit
        coEvery { nutritionRepository.addWaterMl(any(), any()) } returns Unit

        val vm = createViewModel()
        vm.onEvent(DashboardUiEvent.AddSteps(500))
        vm.onEvent(DashboardUiEvent.AddWater(250))
        advanceUntilIdle()

        val today = CalendarUtils.todayEpochDay()
        coVerify(exactly = 1) { activityRepository.addManualSteps(today, 500) }
        coVerify(exactly = 1) { nutritionRepository.addWaterMl(today, 250) }
    }

    @Test
    fun cycleTheme_persistsNextThemeMode() = runTest(testDispatcher) {
        val settingsFlow = MutableStateFlow(AppSettingsSnapshot(themeMode = ThemeMode.LIGHT))
        stubHappyPath()
        every { settingsRepository.settingsFlow } returns settingsFlow
        coEvery { settingsRepository.setThemeMode(any()) } returns Unit

        val vm = createViewModel()
        vm.uiState.test {
            awaitItem() // Loading
            awaitItem() // Success
            vm.onEvent(DashboardUiEvent.CycleTheme)
            advanceUntilIdle()
            coVerify(exactly = 1) { settingsRepository.setThemeMode(ThemeMode.DARK) }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun repositoryFailure_emitsErrorStateAndRecoversOnRetry() = runTest(testDispatcher) {
        var shouldFail = true
        stubHappyPath()
        every { workoutRepository.observePlans() } answers {
            flow {
                if (shouldFail) {
                    throw IllegalStateException("Disk read failure")
                } else {
                    emit(emptyList())
                }
            }
        }

        val vm = createViewModel()
        vm.uiState.test {
            assertEquals(DashboardUiState.Loading, awaitItem())
            val error = awaitItem() as DashboardUiState.Error
            assertTrue(error.message.contains("Disk read failure"))

            shouldFail = false
            vm.onEvent(DashboardUiEvent.Retry)
            val recovered = awaitItem()
            assertTrue(recovered is DashboardUiState.Success)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
