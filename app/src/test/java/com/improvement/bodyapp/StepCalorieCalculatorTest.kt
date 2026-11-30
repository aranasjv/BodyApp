package com.improvement.bodyapp

import com.improvement.bodyapp.domain.StepCalorieCalculator
import org.junit.Assert.assertEquals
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
}
