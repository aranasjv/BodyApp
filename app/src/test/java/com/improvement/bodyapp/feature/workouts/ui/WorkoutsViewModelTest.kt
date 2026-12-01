package com.improvement.bodyapp.feature.workouts.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.improvement.bodyapp.core.model.AppSettingsSnapshot
import com.improvement.bodyapp.core.model.UserProfileModel
import com.improvement.bodyapp.core.network.DeepSeekCoachClient
import com.improvement.bodyapp.data.local.BodyDatabase
import com.improvement.bodyapp.data.local.DatabaseSeeder
import com.improvement.bodyapp.data.local.ExerciseTemplateEntity
import com.improvement.bodyapp.data.local.WorkoutDayEntity
import com.improvement.bodyapp.data.local.WorkoutPlanEntity
import com.improvement.bodyapp.data.local.toModel
import com.improvement.bodyapp.domain.SplitType
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.domain.WorkoutPlanWithDays
import com.improvement.bodyapp.feature.progress.data.ActivityRepository
import com.improvement.bodyapp.feature.progress.data.PhysiqueRepository
import com.improvement.bodyapp.feature.settings.data.SettingsRepository
import com.improvement.bodyapp.feature.workouts.data.WorkoutRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class WorkoutsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModelStore: ViewModelStore

    private lateinit var workoutRepository: WorkoutRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var physiqueRepository: PhysiqueRepository
    private lateinit var activityRepository: ActivityRepository
    private lateinit var coachClient: DeepSeekCoachClient
    private lateinit var database: BodyDatabase

    private val sampleExercise = ExerciseTemplateEntity(
        id = 101L,
        workoutDayId = 10L,
        name = "Flat Dumbbell Press",
        muscleGroup = "Chest",
        targetSets = 4,
        targetReps = "8-10",
        restSeconds = 90,
        sortOrder = 0
    )

    private val samplePlan = WorkoutPlanWithDays(
        plan = WorkoutPlanEntity(
            id = 1L,
            name = "Home Gym",
            splitType = SplitType.CUSTOM.name,
            description = "Dumbbells & pulldown",
            isPreset = true,
            isActive = true
        ),
        days = listOf(
            WorkoutDayWithExercises(
                day = WorkoutDayEntity(id = 10L, planId = 1L, title = "Upper Push", dayOfWeek = 1, sortOrder = 0),
                exercises = listOf(sampleExercise)
            )
        )
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModelStore = ViewModelStore()
        workoutRepository = mockk(relaxed = true)
        settingsRepository = mockk(relaxed = true)
        physiqueRepository = mockk(relaxed = true)
        activityRepository = mockk(relaxed = true)
        coachClient = mockk(relaxed = true)
        database = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        testDispatcher.scheduler.advanceUntilIdle()
        unmockkObject(DatabaseSeeder)
        Dispatchers.resetMain()
    }

    private fun stubHappyPath(plans: List<WorkoutPlanWithDays> = listOf(samplePlan)) {
        every { workoutRepository.observePlansWithDays() } returns flowOf(plans)
        every { workoutRepository.observeSessionsWithSetsForActiveProfile() } returns flowOf(emptyList())
        every { workoutRepository.observeActiveWorkoutDraft() } returns flowOf(null)
        every { settingsRepository.settingsFlow } returns flowOf(AppSettingsSnapshot())
        every { physiqueRepository.observeProfile() } returns flowOf(UserProfileModel())
        every { activityRepository.observeDailyStepsMapForActiveProfile() } returns flowOf(emptyMap())
    }

    private fun createViewModel(): WorkoutsViewModel {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return WorkoutsViewModel(
                    workoutRepository = workoutRepository,
                    settingsRepository = settingsRepository,
                    physiqueRepository = physiqueRepository,
                    activityRepository = activityRepository,
                    coachClient = coachClient,
                    database = database
                ) as T
            }
        }
        return ViewModelProvider(viewModelStore, factory)[WorkoutsViewModel::class.java]
    }

    @Test
    fun uiState_transitionsFromLoadingToSuccess_withActivePlanAndDay() = runTest(testDispatcher) {
        stubHappyPath()

        val vm = createViewModel()
        vm.uiState.test {
            assertEquals(WorkoutsUiState.Loading, awaitItem())
            val success = awaitItem() as WorkoutsUiState.Success
            assertEquals("Home Gym", success.selectedPlan?.plan?.name)
            assertEquals("Upper Push", success.selectedDay?.day?.title)
            assertEquals(1, success.selectedDay?.exercises?.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun planDayAndExerciseCrud_andUndoDeleteExercise_delegateAndEmitEffects() = runTest(testDispatcher) {
        stubHappyPath()
        coEvery { workoutRepository.createCustomPlan("Strength", SplitType.UPPER_LOWER, "4-day") } returns 2L
        coEvery { workoutRepository.addWorkoutDay(2L, "Upper A", 1) } returns 20L
        coEvery { workoutRepository.addExercise(any(), any(), any(), any(), any(), any()) } returns 200L
        coEvery { workoutRepository.deleteExercise(101L) } returns Unit

        val vm = createViewModel()
        vm.effects.test {
            vm.onEvent(WorkoutsUiEvent.CreatePlan("Strength", SplitType.UPPER_LOWER, "4-day"))
            advanceUntilIdle()
            coVerify(exactly = 1) { workoutRepository.createCustomPlan("Strength", SplitType.UPPER_LOWER, "4-day") }
            assertTrue((awaitItem() as WorkoutsEffect.ShowSnackbar).message.contains("Strength"))

            vm.onEvent(WorkoutsUiEvent.AddWorkoutDay(2L, "Upper A", 1))
            advanceUntilIdle()
            coVerify(exactly = 1) { workoutRepository.addWorkoutDay(2L, "Upper A", 1) }
            assertTrue((awaitItem() as WorkoutsEffect.ShowSnackbar).message.contains("Upper A"))

            vm.onEvent(WorkoutsUiEvent.DeleteExercise(sampleExercise))
            advanceUntilIdle()
            val deleteEffect = awaitItem() as WorkoutsEffect.ShowSnackbar
            assertNotNull(deleteEffect.undoExercise)
            coVerify(exactly = 1) { workoutRepository.deleteExercise(101L) }

            vm.onEvent(WorkoutsUiEvent.UndoDeleteExercise(sampleExercise.toModel()))
            advanceUntilIdle()
            coVerify(exactly = 1) {
                workoutRepository.addExercise(
                    dayId = 10L,
                    name = "Flat Dumbbell Press",
                    muscleGroup = "Chest",
                    targetSets = 4,
                    targetReps = "8-10",
                    restSeconds = 90
                )
            }
            assertTrue((awaitItem() as WorkoutsEffect.ShowSnackbar).message.contains("Restored"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun restorePresets_seedsDatabaseAndEmitsConfirmationSnackbar() = runTest(testDispatcher) {
        stubHappyPath(plans = emptyList())
        mockkObject(DatabaseSeeder)
        coEvery { DatabaseSeeder.seedIfEmpty(database) } returns Unit

        val vm = createViewModel()
        vm.effects.test {
            vm.onEvent(WorkoutsUiEvent.RestorePresets)
            advanceUntilIdle()
            coVerify(exactly = 1) { DatabaseSeeder.seedIfEmpty(database) }
            val effect = awaitItem() as WorkoutsEffect.ShowSnackbar
            assertTrue(effect.message.contains("Preset", ignoreCase = true))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun repositoryError_emitsErrorStateAndHandlesRetryEvent() = runTest(testDispatcher) {
        stubHappyPath()
        every { workoutRepository.observePlansWithDays() } returns flow {
            throw IllegalStateException("Corrupted plans table")
        }

        val vm = createViewModel()
        vm.uiState.test {
            assertEquals(WorkoutsUiState.Loading, awaitItem())
            val err = awaitItem() as WorkoutsUiState.Error
            assertTrue(err.message.contains("Corrupted plans table"))
            vm.onEvent(WorkoutsUiEvent.Retry)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
