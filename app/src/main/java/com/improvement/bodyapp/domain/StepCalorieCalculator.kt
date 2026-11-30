package com.improvement.bodyapp.domain

import kotlin.math.roundToInt

data class StepSummary(
    val steps: Int,
    val goalSteps: Int,
    val caloriesBurned: Int,
    val distanceKm: Double
)

data class DailyActivityRecord(
    val epochDay: Long,
    val steps: Int,
    val goalSteps: Int,
    val distanceKm: Double,
    val walkingCalories: Int,
    val workoutCalories: Int,
    val workoutMinutes: Int,
    val workoutCount: Int,
    val caloriesEaten: Int,
    val estimatedBmr: Int
) {
    val totalActiveBurn: Int get() = walkingCalories + workoutCalories
    val totalEstimatedExpenditure: Int get() = estimatedBmr + totalActiveBurn
    val netBalance: Int get() = caloriesEaten - totalEstimatedExpenditure
    val stepGoalHit: Boolean get() = steps >= goalSteps
}

data class WeeklyActivitySummary(
    val days: List<DailyActivityRecord>,
    val totalSteps: Int,
    val averageSteps: Int,
    val stepGoalHitDays: Int,
    val totalDistanceKm: Double,
    val totalWalkingBurn: Int,
    val totalWorkoutBurn: Int,
    val totalActiveBurn: Int,
    val totalActiveMinutes: Int,
    val totalWorkouts: Int,
    val projectedWeeklyWeightChangeKg: Double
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

    /**
     * Estimates calories burned during strength/cardio training using standard ~5.0 MET formula:
     * kcal = minutes * (MET * 3.5 * weightKg / 200).
     */
    fun estimateWorkoutCalories(
        durationMinutes: Int,
        completedSets: Int,
        weightKg: Double
    ): Int {
        if (durationMinutes <= 0 && completedSets <= 0) return 0
        val safeWeightKg = weightKg.coerceIn(35.0, 200.0)
        val effectiveMinutes = durationMinutes.coerceAtLeast(completedSets * 2).coerceIn(1, 240)
        return (effectiveMinutes * (5.0 * 3.5 * safeWeightKg / 200.0)).roundToInt().coerceAtLeast(0)
    }

    fun summarizeWeek(records: List<DailyActivityRecord>): WeeklyActivitySummary {
        if (records.isEmpty()) {
            return WeeklyActivitySummary(
                days = emptyList(),
                totalSteps = 0,
                averageSteps = 0,
                stepGoalHitDays = 0,
                totalDistanceKm = 0.0,
                totalWalkingBurn = 0,
                totalWorkoutBurn = 0,
                totalActiveBurn = 0,
                totalActiveMinutes = 0,
                totalWorkouts = 0,
                projectedWeeklyWeightChangeKg = 0.0
            )
        }
        val totalSteps = records.sumOf { it.steps }
        val loggedMealDays = records.filter { it.caloriesEaten > 0 }
        val projectedKg = if (loggedMealDays.isNotEmpty()) {
            val avgNet = loggedMealDays.map { it.netBalance }.average()
            (avgNet * 7.0) / 7700.0
        } else {
            0.0
        }
        return WeeklyActivitySummary(
            days = records,
            totalSteps = totalSteps,
            averageSteps = (totalSteps.toDouble() / records.size).roundToInt(),
            stepGoalHitDays = records.count { it.stepGoalHit },
            totalDistanceKm = records.sumOf { it.distanceKm },
            totalWalkingBurn = records.sumOf { it.walkingCalories },
            totalWorkoutBurn = records.sumOf { it.workoutCalories },
            totalActiveBurn = records.sumOf { it.totalActiveBurn },
            totalActiveMinutes = records.sumOf { it.workoutMinutes + (it.steps / 100) },
            totalWorkouts = records.sumOf { it.workoutCount },
            projectedWeeklyWeightChangeKg = projectedKg
        )
    }
}
