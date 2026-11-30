package com.improvement.bodyapp

import com.improvement.bodyapp.data.local.LoggedSetEntity
import com.improvement.bodyapp.domain.ActiveExerciseUi
import com.improvement.bodyapp.domain.ActiveSetUi
import com.improvement.bodyapp.domain.ExerciseHistoryHint
import com.improvement.bodyapp.domain.WorkoutCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutCalculatorTest {

    @Test
    fun calculateTotalVolumeKg_ignoresUncompletedAndNegativeValues() {
        val sets = listOf(
            LoggedSetEntity(sessionId = 1L, exerciseName = "Bench Press", setNumber = 1, weightKg = 80.0, reps = 8, isCompleted = true),
            LoggedSetEntity(sessionId = 1L, exerciseName = "Bench Press", setNumber = 2, weightKg = 80.0, reps = 8, isCompleted = true),
            LoggedSetEntity(sessionId = 1L, exerciseName = "Bench Press", setNumber = 3, weightKg = 85.0, reps = 6, isCompleted = false), // ignored
            LoggedSetEntity(sessionId = 1L, exerciseName = "Squat", setNumber = 1, weightKg = 100.0, reps = 5, isCompleted = true),
            LoggedSetEntity(sessionId = 1L, exerciseName = "Squat", setNumber = 2, weightKg = -10.0, reps = 5, isCompleted = true) // clamped to 0
        )

        // (80*8) + (80*8) + (100*5) + 0 = 640 + 640 + 500 = 1780
        assertEquals(1780.0, WorkoutCalculator.calculateTotalVolumeKg(sets), 0.001)
    }

    @Test
    fun calculateActiveVolumeKg_sumsOnlyCompletedSetsAcrossExercises() {
        val exercises = listOf(
            ActiveExerciseUi(
                exerciseName = "Barbell Row",
                muscleGroup = "Back",
                targetReps = "8-10",
                restSeconds = 90,
                historyHint = null,
                sets = listOf(
                    ActiveSetUi(1, 60.0, 10, isCompleted = true),
                    ActiveSetUi(2, 60.0, 10, isCompleted = false)
                )
            ),
            ActiveExerciseUi(
                exerciseName = "Pull Ups",
                muscleGroup = "Back",
                targetReps = "8-12",
                restSeconds = 90,
                historyHint = null,
                sets = listOf(
                    ActiveSetUi(1, 10.0, 12, isCompleted = true)
                )
            )
        )
        // 600 + 120 = 720
        assertEquals(720.0, WorkoutCalculator.calculateActiveVolumeKg(exercises), 0.001)
    }

    @Test
    fun estimate1Rm_epleyFormulaAndEdgeCases() {
        assertEquals(0.0, WorkoutCalculator.estimate1Rm(0.0, 10), 0.001)
        assertEquals(0.0, WorkoutCalculator.estimate1Rm(100.0, 0), 0.001)
        assertEquals(100.0, WorkoutCalculator.estimate1Rm(100.0, 1), 0.001)
        // 100 * (1 + 10/30) = 133.333...
        assertEquals(133.3333, WorkoutCalculator.estimate1Rm(100.0, 10), 0.001)
    }

    @Test
    fun isNewPr_detectsWeightOrEstimated1RmRecords() {
        val history = ExerciseHistoryHint(
            exerciseName = "Bench Press",
            lastWeightKg = 80.0,
            lastReps = 8,
            bestWeightKg = 90.0,
            bestEstimated1Rm = 108.0 // e.g. 90 * (1 + 6/30) = 108
        )

        // Null or empty history does not flag a PR
        assertFalse(WorkoutCalculator.isNewPr(80.0, 8, null))
        assertFalse(
            WorkoutCalculator.isNewPr(
                80.0,
                8,
                history.copy(bestEstimated1Rm = 0.0)
            )
        )

        // Invalid set
        assertFalse(WorkoutCalculator.isNewPr(0.0, 5, history))
        assertFalse(WorkoutCalculator.isNewPr(95.0, 0, history))

        // Same best weight & lower/equal 1RM -> NOT PR
        assertFalse(WorkoutCalculator.isNewPr(90.0, 6, history))
        assertFalse(WorkoutCalculator.isNewPr(80.0, 10, history)) // 80*(1+10/30)=106.67 < 108

        // Beats bestWeightKg -> PR
        assertTrue(WorkoutCalculator.isNewPr(92.5, 3, history))

        // Lower weight than bestWeightKg, but higher estimated 1RM -> PR (85 * (1 + 9/30) = 110.5 > 108)
        assertTrue(WorkoutCalculator.isNewPr(85.0, 9, history))
    }

    @Test
    fun calculateWeeklyWorkoutStreak_countsConsecutiveWeeksMeetingTarget() {
        // 2026-11-30 is a Monday
        val mondayThisWeek = java.time.LocalDate.of(2026, 11, 30).toEpochDay()
        val mondayLastWeek = mondayThisWeek - 7L
        val mondayTwoWeeksAgo = mondayThisWeek - 14L

        val workoutDays = setOf(
            mondayThisWeek, mondayThisWeek + 2, mondayThisWeek + 4, // 3 this week
            mondayLastWeek, mondayLastWeek + 1, mondayLastWeek + 3, // 3 last week
            mondayTwoWeeksAgo // only 1 two weeks ago (breaks)
        )

        assertEquals(
            2,
            WorkoutCalculator.calculateWeeklyWorkoutStreak(
                workoutEpochDays = workoutDays,
                todayEpochDay = mondayThisWeek + 5,
                weeklyTarget = 3
            )
        )
    }
}
