package com.improvement.bodyapp

import com.improvement.bodyapp.domain.DailyActivityRecord
import com.improvement.bodyapp.domain.StepCalorieCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StepCalorieCalculatorTest {

    @Test
    fun zeroSteps_returnsZeroBurnAndDistance() {
        val summary = StepCalorieCalculator.calculate(
            steps = 0,
            weightKg = 70.0,
            heightCm = 170.0
        )
        assertEquals(0, summary.steps)
        assertEquals(0, summary.caloriesBurned)
        assertEquals(0.0, summary.distanceKm, 0.0001)
    }

    @Test
    fun tenThousandSteps_calculatesRealisticDistanceAndWalkingBurn() {
        val summary = StepCalorieCalculator.calculate(
            steps = 10_000,
            weightKg = 70.0,
            heightCm = 170.0,
            goalSteps = 8_000
        )
        assertEquals(10_000, summary.steps)
        assertEquals(8_000, summary.goalSteps)
        assertTrue("Expected ~7.0 km, got ${summary.distanceKm}", summary.distanceKm in 6.5..7.5)
        assertTrue("Expected ~350 kcal, got ${summary.caloriesBurned}", summary.caloriesBurned in 310..400)
    }

    @Test
    fun heavierBodyWeight_burnsMoreWalkingCaloriesForSameSteps() {
        val lighter = StepCalorieCalculator.calculate(steps = 6_000, weightKg = 55.0, heightCm = 165.0)
        val heavier = StepCalorieCalculator.calculate(steps = 6_000, weightKg = 85.0, heightCm = 165.0)
        assertTrue(heavier.caloriesBurned > lighter.caloriesBurned)
    }

    @Test
    fun estimateWorkoutCalories_scalesWithDurationSetsAndWeight() {
        assertEquals(0, StepCalorieCalculator.estimateWorkoutCalories(0, 0, 70.0))
        val light = StepCalorieCalculator.estimateWorkoutCalories(durationMinutes = 30, completedSets = 10, weightKg = 55.0)
        val heavy = StepCalorieCalculator.estimateWorkoutCalories(durationMinutes = 45, completedSets = 16, weightKg = 80.0)
        assertTrue("Expected positive workout burn, got $light", light > 50)
        assertTrue("Expected heavier/longer session to burn more", heavy > light)
    }

    @Test
    fun dailyActivityRecord_computesTotalBurnExpenditureNetAndGoalHit() {
        val record = DailyActivityRecord(
            epochDay = 20_000L,
            steps = 8_500,
            goalSteps = 8_000,
            distanceKm = 6.2,
            walkingCalories = 290,
            workoutCalories = 260,
            workoutMinutes = 42,
            workoutCount = 1,
            caloriesEaten = 1_900,
            estimatedBmr = 1_550
        )
        assertEquals(550, record.totalActiveBurn)
        assertEquals(2_100, record.totalEstimatedExpenditure)
        assertEquals(-200, record.netBalance)
        assertTrue(record.stepGoalHit)

        val missed = record.copy(steps = 5_000)
        assertFalse(missed.stepGoalHit)
    }

    @Test
    fun summarizeWeek_aggregatesTotalsAndProjectedDeficit() {
        val empty = StepCalorieCalculator.summarizeWeek(emptyList())
        assertEquals(0, empty.totalSteps)
        assertEquals(0, empty.totalActiveBurn)
        assertEquals(0.0, empty.projectedWeeklyWeightChangeKg, 0.0001)

        val days = (0 until 7).map { i ->
            DailyActivityRecord(
                epochDay = 20_000L + i,
                steps = if (i < 5) 9_000 else 5_000,
                goalSteps = 8_000,
                distanceKm = if (i < 5) 6.5 else 3.6,
                walkingCalories = if (i < 5) 310 else 170,
                workoutCalories = if (i % 2 == 0) 240 else 0,
                workoutMinutes = if (i % 2 == 0) 40 else 0,
                workoutCount = if (i % 2 == 0) 1 else 0,
                caloriesEaten = 1_800,
                estimatedBmr = 1_600
            )
        }
        val summary = StepCalorieCalculator.summarizeWeek(days)
        assertEquals(5 * 9_000 + 2 * 5_000, summary.totalSteps)
        assertEquals((5 * 9_000 + 2 * 5_000) / 7, summary.averageSteps)
        assertEquals(5, summary.stepGoalHitDays)
        assertEquals(5 * 310 + 2 * 170, summary.totalWalkingBurn)
        assertEquals(4 * 240, summary.totalWorkoutBurn)
        assertEquals(summary.totalWalkingBurn + summary.totalWorkoutBurn, summary.totalActiveBurn)
        assertEquals(4 * 40 + 5 * (9_000 / 100) + 2 * (5_000 / 100), summary.totalActiveMinutes)
        assertEquals(4, summary.totalWorkouts)
        assertTrue("Expected negative weekly kg trend in deficit", summary.projectedWeeklyWeightChangeKg < 0.0)
    }
}
