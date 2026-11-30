package com.improvement.bodyapp.domain

object DailyTargetEvaluator {

    fun evaluate(
        totals: DailyNutritionTotals,
        calorieTarget: Int,
        proteinTargetG: Int,
        carbsTargetG: Int,
        fatTargetG: Int
    ): DailyTargetStatus {
        val safeCalorieTarget = calorieTarget.coerceAtLeast(1)
        val minCalories = safeCalorieTarget * 0.9
        val maxCalories = safeCalorieTarget * 1.1

        val caloriesHit = totals.mealCount > 0 &&
            totals.calories >= minCalories &&
            totals.calories <= maxCalories
        val proteinHit = totals.mealCount > 0 &&
            totals.proteinG >= proteinTargetG * 0.9
        val isFullHit = caloriesHit && proteinHit

        val state = when {
            totals.mealCount == 0 -> DailyHitState.NO_DATA
            totals.calories > maxCalories -> DailyHitState.OVER_TARGET
            isFullHit -> DailyHitState.GOAL_HIT
            else -> DailyHitState.IN_PROGRESS
        }

        return DailyTargetStatus(
            dateEpochDay = totals.dateEpochDay,
            totals = totals,
            calorieTarget = calorieTarget,
            proteinTargetG = proteinTargetG,
            carbsTargetG = carbsTargetG,
            fatTargetG = fatTargetG,
            caloriesHit = caloriesHit,
            proteinHit = proteinHit,
            isFullHit = isFullHit,
            state = state
        )
    }

    fun calculateCurrentStreak(
        statusesByEpochDay: Map<Long, DailyTargetStatus>,
        todayEpochDay: Long
    ): Int {
        val todayStatus = statusesByEpochDay[todayEpochDay]
        var cursor = when {
            todayStatus?.isFullHit == true -> todayEpochDay
            todayStatus?.state == DailyHitState.OVER_TARGET -> return 0
            else -> todayEpochDay - 1L
        }

        var streak = 0
        while (statusesByEpochDay[cursor]?.isFullHit == true) {
            streak++
            cursor--
        }
        return streak
    }

    fun calculateBestStreak(statusesByEpochDay: Map<Long, DailyTargetStatus>): Int {
        val hitDays = statusesByEpochDay.values
            .filter { it.isFullHit }
            .map { it.dateEpochDay }
            .sorted()

        if (hitDays.isEmpty()) return 0

        var best = 1
        var current = 1
        for (i in 1 until hitDays.size) {
            if (hitDays[i] == hitDays[i - 1] + 1L) {
                current++
                if (current > best) best = current
            } else if (hitDays[i] != hitDays[i - 1]) {
                current = 1
            }
        }
        return best
    }
}
