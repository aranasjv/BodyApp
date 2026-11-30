package com.improvement.bodyapp.domain

import com.improvement.bodyapp.data.local.LoggedSetEntity

object WorkoutCalculator {

    fun calculateTotalVolumeKg(sets: List<LoggedSetEntity>): Double {
        return sets.filter { it.isCompleted }
            .sumOf { (it.weightKg.coerceAtLeast(0.0)) * (it.reps.coerceAtLeast(0)) }
    }

    fun calculateActiveVolumeKg(exercises: List<ActiveExerciseUi>): Double {
        return exercises.sumOf { exercise ->
            exercise.sets.filter { it.isCompleted }
                .sumOf { (it.weightKg.coerceAtLeast(0.0)) * (it.reps.coerceAtLeast(0)) }
        }
    }

    fun estimate1Rm(weightKg: Double, reps: Int): Double {
        if (weightKg <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return weightKg
        return weightKg * (1.0 + reps / 30.0)
    }

    fun isNewPr(weightKg: Double, reps: Int, history: ExerciseHistoryHint?): Boolean {
        if (weightKg <= 0.0 || reps <= 0) return false
        if (history == null || history.bestEstimated1Rm <= 0.0) return false
        val est1Rm = estimate1Rm(weightKg, reps)
        return weightKg > history.bestWeightKg || est1Rm > history.bestEstimated1Rm
    }

    fun calculateWeeklyWorkoutStreak(
        workoutEpochDays: Set<Long>,
        todayEpochDay: Long,
        weeklyTarget: Int
    ): Int {
        if (workoutEpochDays.isEmpty() || weeklyTarget <= 0) return 0
        var weekStart = CalendarUtils.weekStartEpochDay(todayEpochDay)
        val thisWeekCount = workoutEpochDays.count { it in weekStart..(weekStart + 6L) }
        var streak = 0
        if (thisWeekCount >= weeklyTarget) {
            streak++
            weekStart -= 7L
        } else {
            weekStart -= 7L
        }
        while (true) {
            val count = workoutEpochDays.count { it in weekStart..(weekStart + 6L) }
            if (count >= weeklyTarget) {
                streak++
                weekStart -= 7L
            } else {
                break
            }
        }
        return streak
    }
}
