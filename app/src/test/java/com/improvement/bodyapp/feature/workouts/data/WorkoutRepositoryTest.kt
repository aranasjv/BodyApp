package com.improvement.bodyapp.feature.workouts.data

import app.cash.turbine.test
import com.improvement.bodyapp.core.datastore.AppSettingsDataStore
import com.improvement.bodyapp.core.model.ActiveExerciseDraft
import com.improvement.bodyapp.core.model.ActiveSetDraft
import com.improvement.bodyapp.core.model.ActiveWorkoutDraft
import com.improvement.bodyapp.core.model.DEFAULT_PROFILE_ID
import com.improvement.bodyapp.core.network.DeepSeekCoachClient
import com.improvement.bodyapp.data.local.ActiveWorkoutDraftDao
import com.improvement.bodyapp.data.local.ActiveWorkoutDraftEntity
import com.improvement.bodyapp.data.local.WorkoutPlanDao
import com.improvement.bodyapp.data.local.WorkoutSessionDao
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class WorkoutRepositoryTest {

    private lateinit var planDao: WorkoutPlanDao
    private lateinit var sessionDao: WorkoutSessionDao
    private lateinit var draftDao: ActiveWorkoutDraftDao
    private lateinit var settingsDataStore: AppSettingsDataStore
    private lateinit var coachClient: DeepSeekCoachClient
    private lateinit var repository: WorkoutRepositoryImpl

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    @Before
    fun setUp() {
        planDao = mockk(relaxed = true)
        sessionDao = mockk(relaxed = true)
        draftDao = mockk(relaxed = true)
        settingsDataStore = mockk(relaxed = true)
        coachClient = mockk(relaxed = true)

        every { settingsDataStore.activeProfileIdFlow } returns flowOf(DEFAULT_PROFILE_ID)

        repository = WorkoutRepositoryImpl(
            workoutPlanDao = planDao,
            workoutSessionDao = sessionDao,
            draftDao = draftDao,
            settingsDataStore = settingsDataStore,
            coachClient = coachClient,
            json = json
        )
    }

    @Test
    fun activeWorkoutDraft_saveObserveAndClear_roundTripsForProcessDeathRecovery() = runTest {
        val draftStorage = MutableStateFlow<ActiveWorkoutDraftEntity?>(null)
        every { draftDao.observeDraft(DEFAULT_PROFILE_ID) } returns draftStorage
        val entitySlot = slot<ActiveWorkoutDraftEntity>()
        coEvery { draftDao.upsertDraft(capture(entitySlot)) } answers {
            draftStorage.value = entitySlot.captured
        }
        coEvery { draftDao.clearDraft(DEFAULT_PROFILE_ID) } answers {
            draftStorage.value = null
        }

        val draft = ActiveWorkoutDraft(
            profileId = DEFAULT_PROFILE_ID,
            workoutDayId = 3L,
            title = "Upper Push",
            startedAtMillis = 10_000L,
            targetDateEpochDay = 20_400L,
            exercises = listOf(
                ActiveExerciseDraft(
                    exerciseName = "Flat Dumbbell Press",
                    muscleGroup = "Chest",
                    targetReps = "8-10",
                    restSeconds = 90,
                    sets = listOf(
                        ActiveSetDraft(1, 22.5, 10, isCompleted = true, isNewPr = true),
                        ActiveSetDraft(2, 22.5, 9, isCompleted = false, isNewPr = false)
                    )
                )
            ),
            notes = "Felt strong",
            restEndAtMillis = 99_000L,
            restTotalSeconds = 90
        )

        repository.observeActiveWorkoutDraft().test {
            assertNull(awaitItem())

            repository.saveActiveWorkoutDraft(draft)
            val restored = awaitItem()
            assertNotNull(restored)
            assertEquals(draft, restored)

            repository.clearActiveWorkoutDraft()
            assertNull(awaitItem())
            coVerify(exactly = 1) { draftDao.clearDraft(DEFAULT_PROFILE_ID) }
            cancelAndIgnoreRemainingEvents()
        }
    }
}
