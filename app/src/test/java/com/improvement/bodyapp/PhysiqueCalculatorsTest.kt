package com.improvement.bodyapp

import com.improvement.bodyapp.data.local.LoggedSetEntity
import com.improvement.bodyapp.data.local.MealLogEntity
import com.improvement.bodyapp.data.local.WeightLogEntity
import com.improvement.bodyapp.data.local.WorkoutSessionEntity
import com.improvement.bodyapp.domain.DailyActivityRecord
import com.improvement.bodyapp.domain.FitnessGoal
import com.improvement.bodyapp.domain.PhysiqueCalculators
import com.improvement.bodyapp.domain.Sex
import com.improvement.bodyapp.domain.WorkoutSessionWithSets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhysiqueCalculatorsTest {

    @Test
    fun estimateBodyFatPercent_computesValidMaleAndFemaleAndNullOnMissing() {
        val maleBf = PhysiqueCalculators.estimateBodyFatPercent(
            sex = Sex.MALE,
            heightCm = 175.0,
            waistCm = 82.0,
            neckCm = 38.0,
            hipsCm = null
        )
        assertNotNull(maleBf)
        assertTrue("Expected ~13-17% BF, got $maleBf", maleBf!! in 10.0..22.0)

        val femaleMissingHips = PhysiqueCalculators.estimateBodyFatPercent(
            sex = Sex.FEMALE,
            heightCm = 162.0,
            waistCm = 70.0,
            neckCm = 32.0,
            hipsCm = null
        )
        assertNull(femaleMissingHips)

        val femaleValid = PhysiqueCalculators.estimateBodyFatPercent(
            sex = Sex.FEMALE,
            heightCm = 162.0,
            waistCm = 70.0,
            neckCm = 32.0,
            hipsCm = 94.0
        )
        assertNotNull(femaleValid)
        assertTrue("Expected realistic female BF%, got $femaleValid", femaleValid!! in 15.0..35.0)
    }

    @Test
    fun computeWeightTrend_smooths7DayAverageAndDetectsNegativePace() {
        val logs = (0..13).map { i ->
            WeightLogEntity(
                id = i.toLong() + 1L,
                dateEpochDay = 20_000L + i,
                weightKg = 72.0 - (i * 0.08) + if (i % 2 == 0) 0.3 else -0.2
            )
        }
        val summary = PhysiqueCalculators.computeWeightTrend(logs, fallbackWeightKg = 72.0)
        assertEquals(14, summary.points.size)
        assertTrue("Expected negative weekly pace, got ${summary.weeklyPaceKg}", summary.weeklyPaceKg < -0.2)
    }

    @Test
    fun computeWeeklyMuscleVolume_countsRecentSetsAndFlagsLagging() {
        val today = 20_050L
        val session = WorkoutSessionWithSets(
            session = WorkoutSessionEntity(
                id = 1L,
                dateEpochDay = today,
                workoutDayId = null,
                title = "Upper Push",
                startedAtMillis = 0L,
                completedAtMillis = 1000L,
                totalVolumeKg = 1000.0
            ),
            sets = (1..12).map { idx ->
                LoggedSetEntity(
                    id = idx.toLong(),
                    sessionId = 1L,
                    exerciseName = "Incline Dumbbell Bench Press",
                    setNumber = idx,
                    weightKg = 24.0,
                    reps = 10,
                    isCompleted = true
                )
            }
        )
        val staleSession = session.copy(
            session = session.session.copy(id = 2L, dateEpochDay = today - 10L)
        )
        val summary = PhysiqueCalculators.computeWeeklyMuscleVolume(
            sessions = listOf(session, staleSession),
            plans = emptyList(),
            todayEpochDay = today
        )
        val chest = summary.first { it.muscleGroup == "Chest" }
        val quads = summary.first { it.muscleGroup == "Quads" }
        assertEquals(12, chest.completedSets)
        assertFalse(chest.isLagging)
        assertEquals(0, quads.completedSets)
        assertTrue(quads.isLagging)
    }

    @Test
    fun computeAdaptiveCalories_handlesInsufficientDaysStalledLossAndOnPace() {
        val sparseDays = listOf(
            DailyActivityRecord(20_000L, 7000, 8000, 5.0, 260, 0, 0, 0, 2000, 1600)
        )
        val flatTrend = PhysiqueCalculators.computeWeightTrend(
            (0..6).map { WeightLogEntity(dateEpochDay = 20_000L + it, weightKg = 72.0) },
            72.0
        )
        val sparseRec = PhysiqueCalculators.computeAdaptiveCalories(
            goal = FitnessGoal.LOSE_FAT,
            currentCalories = 2100,
            activity7Days = sparseDays,
            weightTrend = flatTrend
        )
        assertEquals(0, sparseRec.deltaCalories)

        val fullDays = (0..6).map { i ->
            DailyActivityRecord(20_000L + i, 8000, 8000, 5.6, 280, 200, 35, 1, 2050, 1600)
        }
        val stalledRec = PhysiqueCalculators.computeAdaptiveCalories(
            goal = FitnessGoal.LOSE_FAT,
            currentCalories = 2100,
            activity7Days = fullDays,
            weightTrend = flatTrend
        )
        assertEquals(-150, stalledRec.deltaCalories)
        assertEquals(1950, stalledRec.recommendedCalories)

        val losingTrend = PhysiqueCalculators.computeWeightTrend(
            (0..6).map { WeightLogEntity(dateEpochDay = 20_000L + it, weightKg = 72.0 - it * 0.06) },
            71.6
        )
        val onPaceRec = PhysiqueCalculators.computeAdaptiveCalories(
            goal = FitnessGoal.LOSE_FAT,
            currentCalories = 2100,
            activity7Days = fullDays,
            weightTrend = losingTrend
        )
        assertEquals(0, onPaceRec.deltaCalories)
    }

    @Test
    fun computeProteinPacing_evaluatesFourMealSlots() {
        val meals = listOf(
            MealLogEntity(dateEpochDay = 20_000L, mealType = "BREAKFAST", timestampMillis = 1L, title = "Eggs", photoPath = null, calories = 400, proteinG = 35.0, carbsG = 20.0, fatG = 15.0, analysisSource = "MANUAL"),
            MealLogEntity(dateEpochDay = 20_000L, mealType = "LUNCH", timestampMillis = 2L, title = "Chicken", photoPath = null, calories = 550, proteinG = 45.0, carbsG = 50.0, fatG = 12.0, analysisSource = "MANUAL")
        )
        val pacing = PhysiqueCalculators.computeProteinPacing(meals, targetProteinG = 140)
        assertEquals(4, pacing.slots.size)
        assertEquals(80.0, pacing.totalProteinG, 0.01)
        assertTrue(pacing.slots.first { it.mealType.name == "BREAKFAST" }.isHit)
        assertFalse(pacing.slots.first { it.mealType.name == "DINNER" }.isHit)
    }

    @Test
    fun computeReadinessScore_ranksRestedAboveFatigued() {
        val fresh = PhysiqueCalculators.computeReadinessScore(sleepHours = 8.0, energyScore = 5, sorenessLevel = 1)
        val tired = PhysiqueCalculators.computeReadinessScore(sleepHours = 5.0, energyScore = 2, sorenessLevel = 3)
        assertTrue("Expected high score >= 90, got $fresh", fresh >= 90)
        assertTrue("Expected low score <= 50, got $tired", tired <= 50)
        assertTrue(fresh > tired)
    }
}
