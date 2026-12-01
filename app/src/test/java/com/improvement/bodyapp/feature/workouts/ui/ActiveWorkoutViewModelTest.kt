package com.improvement.bodyapp.feature.workouts.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.improvement.bodyapp.core.model.ActiveExerciseDraft
import com.improvement.bodyapp.core.model.ActiveSetDraft
import com.improvement.bodyapp.core.model.ActiveWorkoutDraft
import com.improvement.bodyapp.core.model.AppSettingsSnapshot
import com.improvement.bodyapp.core.model.DEFAULT_PROFILE_ID
import com.improvement.bodyapp.core.model.UserProfileModel
import com.improvement.bodyapp.data.local.ExerciseTemplateEntity
import com.improvement.bodyapp.data.local.LoggedSetEntity
import com.improvement.bodyapp.data.local.WorkoutDayEntity
import com.improvement.bodyapp.data.local.WorkoutSessionEntity
import com.improvement.bodyapp.domain.ExerciseHistoryHint
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ActiveWorkoutViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModelStore: ViewModelStore

    private lateinit var workoutRepository: WorkoutRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var physiqueRepository: PhysiqueRepository

    private val sampleDay = WorkoutDayWithExercises(
        day = WorkoutDayEntity(id = 1L, planId = 1L, title = "Upper Push", dayOfWeek = 1, sortOrder = 0),
        exercises = listOf(
            ExerciseTemplateEntity(
                id = 1L,
                workoutDayId = 1L,
                name = "Flat Dumbbell Press",
                muscleGroup = "Chest",
                targetSets = 2,
                targetReps = "8-10",
                restSeconds = 90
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

        every { settingsRepository.settingsFlow } returns flowOf(AppSettingsSnapshot(unitSystem = UnitSystem.METRIC))
        every { physiqueRepository.observeProfile() } returns flowOf(UserProfileModel(unitSystem = UnitSystem.METRIC))
        every { workoutRepository.observeActiveWorkoutDraft() } returns flowOf(null)
        coEvery { workoutRepository.getExerciseHistoryHints(any()) } returns mapOf(
            "flat dumbbell press" to ExerciseHistoryHint(
                exerciseName = "Flat Dumbbell Press",
                lastWeightKg = 20.0,
                lastReps = 10,
                bestWeightKg = 20.0,
                bestEstimated1Rm = 26.67
            )
        )
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        testDispatcher.scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
    }

    private fun createViewModel(): ActiveWorkoutViewModel {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ActiveWorkoutViewModel(
                    workoutRepository = workoutRepository,
                    settingsRepository = settingsRepository,
                    physiqueRepository = physiqueRepository
                ) as T
            }
        }
        return ViewModelProvider(viewModelStore, factory)[ActiveWorkoutViewModel::class.java]
    }

    @Test
    fun init_restoresPersistedActiveWorkoutDraftAfterProcessDeath() = runTest(testDispatcher) {
        val persistedDraft = ActiveWorkoutDraft(
            profileId = DEFAULT_PROFILE_ID,
            workoutDayId = 1L,
            title = "Upper Push",
            startedAtMillis = 5000L,
            targetDateEpochDay = 20_400L,
            exercises = listOf(
                ActiveExerciseDraft(
                    exerciseName = "Flat Dumbbell Press",
                    muscleGroup = "Chest",
                    targetReps = "8-10",
                    restSeconds = 90,
                    sets = listOf(
                        ActiveSetDraft(1, 20.0, 10, isCompleted = true, isNewPr = false),
                        ActiveSetDraft(2, 20.0, 10, isCompleted = false, isNewPr = false)
                    )
                )
            ),
            notes = "Restored session"
        )
        every { workoutRepository.observeActiveWorkoutDraft() } returns flowOf(persistedDraft)

        val vm = createViewModel()
        advanceUntilIdle()

        val active = vm.uiState.value as ActiveWorkoutUiState.Active
        assertEquals("Upper Push", active.session.title)
        assertTrue(active.isMinimized)
        assertEquals(1, active.session.completedSetCount)
        assertEquals(200.0, active.session.completedVolumeKg, 0.01)
    }

    @Test
    fun startSession_stepWeight_applyAiSuggestion_andFinishWorkout_persistsSessionAndClearsDraft() =
        runTest(testDispatcher) {
            val savedSessionSlot = slot<WorkoutSessionEntity>()
            val savedSetsSlot = slot<List<LoggedSetEntity>>()
            coEvery { workoutRepository.saveWorkoutSession(capture(savedSessionSlot), capture(savedSetsSlot)) } returns 77L

            val vm = createViewModel()
            vm.startWorkoutFromDay(sampleDay, targetDateEpochDay = 20_400L)
            advanceUntilIdle()

            coVerify(atLeast = 1) { workoutRepository.saveActiveWorkoutDraft(any()) }

            val initial = vm.uiState.value as ActiveWorkoutUiState.Active
            val exercise = initial.session.exercises.first()
            val set1 = exercise.sets[0]

            // Step weight +2.5 kg (20.0 -> 22.5 kg)
            vm.onEvent(ActiveWorkoutUiEvent.StepSetWeight(exercise.id, set1.id, 2.5))
            advanceUntilIdle()
            val afterStep = vm.uiState.value as ActiveWorkoutUiState.Active
            assertEquals(22.5, afterStep.session.exercises.first().sets[0].weightKg, 0.01)

            // Apply AI suggestion (+2.5 kg) to uncompleted sets (set1: 22.5->25.0, set2: 20.0->22.5)
            vm.onEvent(ActiveWorkoutUiEvent.ApplyAiSuggestion(exercise.id, "+2.5 kg"))
            advanceUntilIdle()
            val afterAi = vm.uiState.value as ActiveWorkoutUiState.Active
            assertEquals(25.0, afterAi.session.exercises.first().sets[0].weightKg, 0.01)
            assertEquals(22.5, afterAi.session.exercises.first().sets[1].weightKg, 0.01)

            // Complete set 1 (triggers rest timer) and immediately skip timer before finishing
            vm.onEvent(ActiveWorkoutUiEvent.ToggleSetCompleted(exercise.id, set1.id))
            runCurrent()
            vm.onEvent(ActiveWorkoutUiEvent.SkipRestTimer)
            runCurrent()

            vm.effects.test {
                vm.onEvent(ActiveWorkoutUiEvent.ConfirmFinishWorkout)
                advanceUntilIdle()
                val effect = awaitItem() as ActiveWorkoutEffect.WorkoutSaved
                assertTrue(effect.summaryMessage.contains("Upper Push"))
                cancelAndIgnoreRemainingEvents()
            }

            assertEquals(ActiveWorkoutUiState.Idle, vm.uiState.value)
            assertEquals(1, savedSetsSlot.captured.size)
            assertEquals(25.0, savedSetsSlot.captured.first().weightKg, 0.01)
            assertTrue(savedSetsSlot.captured.first().isPr)
            coVerify(exactly = 1) { workoutRepository.clearActiveWorkoutDraft() }
        }

    @Test
    fun isolatedRestTimerState_supportsStartAdjustAndSkipWithoutMutatingSessionList() =
        runTest(testDispatcher) {
            val vm = createViewModel()
            vm.startWorkoutFromDay(sampleDay, targetDateEpochDay = 20_400L)
            runCurrent()

            val sessionBeforeTimer = vm.uiState.value

            vm.restTimerState.test {
                assertFalse(awaitItem().isRunning)

                vm.onEvent(ActiveWorkoutUiEvent.StartManualRestTimer(90))
                runCurrent()
                val started = awaitItem()
                assertEquals(90, started.remainingSeconds)
                assertEquals(90, started.totalSeconds)
                assertTrue(started.isRunning)

                // Verify uiState was NOT mutated by rest timer activation
                assertEquals(sessionBeforeTimer, vm.uiState.value)

                vm.onEvent(ActiveWorkoutUiEvent.AdjustRestTimer(-15))
                runCurrent()
                val reduced = awaitItem()
                assertEquals(75, reduced.remainingSeconds)
                assertEquals(90, reduced.totalSeconds)

                vm.onEvent(ActiveWorkoutUiEvent.AdjustRestTimer(15))
                runCurrent()
                val bumped = awaitItem()
                assertEquals(90, bumped.remainingSeconds)

                vm.onEvent(ActiveWorkoutUiEvent.SkipRestTimer)
                runCurrent()
                val skipped = awaitItem()
                assertFalse(skipped.isRunning)
                assertEquals(0, skipped.remainingSeconds)

                cancelAndIgnoreRemainingEvents()
            }
        }
}
