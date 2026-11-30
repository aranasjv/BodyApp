package com.improvement.bodyapp.domain

import kotlin.math.roundToInt

data class StepSummary(
    val steps: Int,
    val goalSteps: Int,
    val caloriesBurned: Int,
    val distanceKm: Double
)

object StepCalorieCalculator {

    const val DEFAULT_STEP_GOAL = 8_000

    /**
     * Estimates walking distance and calorie burn from daily step count, weight, and height.
     * Average walking stride is ~0.414 * height, and net walking burn averages ~0.72 kcal per kg per km.
     */
    fun calculate(
        steps: Int,
        weightKg: Double,
        heightCm: Double,
        goalSteps: Int = DEFAULT_STEP_GOAL
    ): StepSummary {
        val safeSteps = steps.coerceAtLeast(0)
        val safeHeightCm = heightCm.coerceIn(130.0, 220.0)
        val safeWeightKg = weightKg.coerceIn(35.0, 200.0)
        val strideMeters = (safeHeightCm * 0.414) / 100.0
        val distanceKm = (safeSteps * strideMeters) / 1000.0
        val caloriesBurned = (distanceKm * safeWeightKg * 0.72).roundToInt().coerceAtLeast(0)
        return StepSummary(
            steps = safeSteps,
            goalSteps = goalSteps.coerceAtLeast(1_000),
            caloriesBurned = caloriesBurned,
            distanceKm = distanceKm
        )
    }
}
