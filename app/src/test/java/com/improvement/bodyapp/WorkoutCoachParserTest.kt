package com.improvement.bodyapp

import com.improvement.bodyapp.data.ai.WorkoutCoachParser
import com.improvement.bodyapp.data.local.ExerciseTemplateEntity
import com.improvement.bodyapp.data.local.LoggedSetEntity
import com.improvement.bodyapp.data.local.WorkoutDayEntity
import com.improvement.bodyapp.data.local.WorkoutSessionEntity
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.CalendarUtils
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.domain.WorkoutSessionWithSets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutCoachParserTest {

    @Test
    fun parseDeepseekJson_stripsFencesAndExtractsProgressionSuggestions() {
        val raw = """
            ```json
            {
              "headline": "Strong Upper Push Momentum",
              "summary": "You hit 3 sessions this week and burned 180 kcal walking today.",
              "progress_highlights": ["3 workouts this week", "1 new PR"],
              "suggestions": [
                {
                  "exercise_name": "Flat Dumbbell Press",
                  "action_badge": "+2.5 kg",
                  "detail": "You cleared 10 reps on all sets; bump to 18.5 kg next session."
                },
                {
                  "exercise_name": "Dumbbell Lateral Raise",
                  "action_badge": "+1-2 reps",
                  "detail": "Keep current dumbbells and push from 12 to 14 clean reps."
                }
              ]
            }
            ```
        """.trimIndent()

        val parsed = WorkoutCoachParser.parse(raw, AnalysisSource.DEEPSEEK)
        assertNotNull(parsed)
        assertEquals(AnalysisSource.DEEPSEEK, parsed!!.source)
        assertEquals("Strong Upper Push Momentum", parsed.headline)
        assertEquals(2, parsed.progressHighlights.size)
        assertEquals(2, parsed.suggestions.size)
        assertEquals("+2.5 kg", parsed.suggestions[0].actionBadge)
        assertEquals("Dumbbell Lateral Raise", parsed.suggestions[1].exerciseName)
    }

    @Test
    fun localCoach_recommendsWeightIncreaseWhenTopRepsReached_andRepBumpWhenMidRange() {
        val today = CalendarUtils.todayEpochDay()
        val sessions = listOf(
            WorkoutSessionWithSets(
                session = WorkoutSessionEntity(
                    id = 1L,
                    dateEpochDay = today - 1L,
                    workoutDayId = 1L,
                    title = "Upper Push",
                    startedAtMillis = System.currentTimeMillis() - 3600_000L,
                    completedAtMillis = System.currentTimeMillis(),
                    totalVolumeKg = 1800.0,
                    prCount = 1
                ),
                sets = listOf(
                    LoggedSetEntity(1L, 1L, "Flat Dumbbell Press", 1, 16.0, 10, isCompleted = true, isPr = true),
                    LoggedSetEntity(2L, 1L, "Flat Dumbbell Press", 2, 16.0, 10, isCompleted = true, isPr = false),
                    LoggedSetEntity(3L, 1L, "Dumbbell Lateral Raise", 1, 6.0, 13, isCompleted = true, isPr = false)
                )
            )
        )
        val scheduled = WorkoutDayWithExercises(
            day = WorkoutDayEntity(id = 1L, planId = 1L, title = "Upper Push", dayOfWeek = 1, sortOrder = 0),
            exercises = listOf(
                ExerciseTemplateEntity(1L, 1L, "Flat Dumbbell Press", "Chest", 4, "8-10", 90, sortOrder = 0),
                ExerciseTemplateEntity(2L, 1L, "Dumbbell Lateral Raise", "Shoulders", 3, "12-15", 60, sortOrder = 1)
            )
        )

        val insight = WorkoutCoachParser.buildLocalCoachInsight(
            sessions = sessions,
            todaysScheduledDay = scheduled,
            activePlan = null,
            todaySteps = 5_000,
            stepCalories = 175,
            unitSystem = UnitSystem.METRIC
        )

        assertTrue(insight.summary.contains("5000 steps") || insight.progressHighlights.any { it.contains("5000 steps") })
        val pressTip = insight.suggestions.first { it.exerciseName == "Flat Dumbbell Press" }
        val raiseTip = insight.suggestions.first { it.exerciseName == "Dumbbell Lateral Raise" }
        assertTrue("Expected kg weight bump, got ${pressTip.actionBadge}", pressTip.actionBadge.contains("kg"))
        assertTrue("Expected rep bump, got ${raiseTip.actionBadge}", raiseTip.actionBadge.contains("rep"))
    }
}
