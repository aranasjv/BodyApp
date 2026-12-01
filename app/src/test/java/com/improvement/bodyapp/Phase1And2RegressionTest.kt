package com.improvement.bodyapp

import com.improvement.bodyapp.core.datastore.AppSettingsDataStore
import com.improvement.bodyapp.core.model.AiProvider
import com.improvement.bodyapp.core.model.BackupPayload
import com.improvement.bodyapp.core.model.BackupSettingsPayload
import com.improvement.bodyapp.core.model.BodyMeasurementModel
import com.improvement.bodyapp.core.model.DEFAULT_PROFILE_ID
import com.improvement.bodyapp.core.model.DailyStepsModel
import com.improvement.bodyapp.core.model.ExerciseTemplateModel
import com.improvement.bodyapp.core.model.HydrationLogModel
import com.improvement.bodyapp.core.model.LoggedSetModel
import com.improvement.bodyapp.core.model.MealLogModel
import com.improvement.bodyapp.core.model.PARTNER_PROFILE_ID
import com.improvement.bodyapp.core.model.ProgressPhotoModel
import com.improvement.bodyapp.core.model.RecoveryCheckInModel
import com.improvement.bodyapp.core.model.WeightLogModel
import com.improvement.bodyapp.core.model.WorkoutDayModel
import com.improvement.bodyapp.core.model.WorkoutPlanModel
import com.improvement.bodyapp.core.model.WorkoutSessionModel
import com.improvement.bodyapp.domain.PhysiqueCalculators
import com.improvement.bodyapp.domain.ProgressPhotoPose
import com.improvement.bodyapp.domain.SplitType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase1And2RegressionTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    @Test
    fun mapToCoreMuscleGroup_fixesRearDeltOverheadTricepsAndSeparatesHamstringsArmsCalves() {
        assertEquals("Shoulders", PhysiqueCalculators.mapToCoreMuscleGroup("Dumbbell Rear Delt Fly", "Rear Delts"))
        assertEquals("Shoulders", PhysiqueCalculators.mapToCoreMuscleGroup("Face Pull", "Rear Delts"))
        assertEquals("Arms", PhysiqueCalculators.mapToCoreMuscleGroup("Dumbbell Overhead Triceps Extension", "Triceps"))
        assertEquals("Arms", PhysiqueCalculators.mapToCoreMuscleGroup("Dumbbell Hammer Curl", "Biceps"))
        assertEquals("Hamstrings", PhysiqueCalculators.mapToCoreMuscleGroup("Lying Leg Curl", "Hamstrings"))
        assertEquals("Hamstrings", PhysiqueCalculators.mapToCoreMuscleGroup("Dumbbell Romanian Deadlift", "Hamstrings"))
        assertEquals("Calves", PhysiqueCalculators.mapToCoreMuscleGroup("Standing Calf Raise", "Calves"))
        assertEquals("Chest", PhysiqueCalculators.mapToCoreMuscleGroup("Dumbbell Fly", "Chest"))
        assertEquals("Glutes", PhysiqueCalculators.mapToCoreMuscleGroup("Kettlebell Glute Bridge", "Glutes"))
    }

    @Test
    fun partnerDefaultSlot_matchesSeededWomensPlanNameExactly() {
        val defaults = AppSettingsDataStore.defaultSavedProfiles()
        val partner = defaults.first { it.slotId == PARTNER_PROFILE_ID }
        assertEquals("Women's Treadmill, Kettlebell & Mat", partner.activePlanName)
        assertEquals(DEFAULT_PROFILE_ID, AppSettingsDataStore.normalizeProfileId("primary"))
        assertEquals(DEFAULT_PROFILE_ID, AppSettingsDataStore.normalizeProfileId("you"))
        assertEquals(PARTNER_PROFILE_ID, AppSettingsDataStore.normalizeProfileId("partner"))
    }

    @Test
    fun backupPayload_roundTripsWorkoutsMealsStepsMeasurementsPhotosAndRecovery() {
        val original = BackupPayload(
            version = 2,
            exportedAtMillis = 123456789L,
            settings = BackupSettingsPayload(aiProvider = AiProvider.GEMINI.name, stepGoal = 9500),
            workoutPlans = listOf(
                WorkoutPlanModel(
                    id = 1L,
                    name = "Home Gym",
                    splitType = SplitType.CUSTOM,
                    isActive = true,
                    days = listOf(
                        WorkoutDayModel(
                            id = 1L,
                            planId = 1L,
                            title = "Upper Push",
                            dayOfWeek = 1,
                            exercises = listOf(
                                ExerciseTemplateModel(
                                    id = 1L,
                                    workoutDayId = 1L,
                                    name = "Flat Dumbbell Press",
                                    muscleGroup = "Chest",
                                    targetSets = 4,
                                    targetReps = "8-10",
                                    restSeconds = 90
                                )
                            )
                        )
                    )
                )
            ),
            workoutSessions = listOf(
                WorkoutSessionModel(
                    id = 1L,
                    profileId = DEFAULT_PROFILE_ID,
                    dateEpochDay = 20_100L,
                    title = "Upper Push",
                    startedAtMillis = 1000L,
                    completedAtMillis = 2000L,
                    totalVolumeKg = 1600.0,
                    sets = listOf(
                        LoggedSetModel(1L, 1L, "Flat Dumbbell Press", 1, 20.0, 10, true, false)
                    )
                )
            ),
            meals = listOf(
                MealLogModel(
                    id = 1L,
                    profileId = DEFAULT_PROFILE_ID,
                    dateEpochDay = 20_100L,
                    timestampMillis = 3000L,
                    title = "Chicken Inasal",
                    calories = 600,
                    proteinG = 50.0,
                    carbsG = 70.0,
                    fatG = 11.0
                )
            ),
            weightLogs = listOf(WeightLogModel(1L, DEFAULT_PROFILE_ID, 20_100L, 74.5)),
            hydrationLogs = listOf(HydrationLogModel(20_100L, DEFAULT_PROFILE_ID, 2500)),
            dailySteps = listOf(DailyStepsModel(20_100L, DEFAULT_PROFILE_ID, 8750, 9500, 4000L)),
            measurements = listOf(BodyMeasurementModel("m1", DEFAULT_PROFILE_ID, 20_100L, waistCm = 81.0)),
            progressPhotos = listOf(ProgressPhotoModel("p1", DEFAULT_PROFILE_ID, 20_100L, ProgressPhotoPose.FRONT, "/p.jpg", 74.5)),
            recoveryCheckIns = listOf(RecoveryCheckInModel(20_100L, DEFAULT_PROFILE_ID, 7.5, 4, 1))
        )

        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<BackupPayload>(encoded)

        assertEquals(original, decoded)
        assertTrue(encoded.contains("\"workoutPlans\""))
        assertTrue(encoded.contains("\"workoutSessions\""))
    }
}
