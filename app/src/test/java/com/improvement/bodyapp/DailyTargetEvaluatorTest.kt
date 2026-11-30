package com.improvement.bodyapp

import com.improvement.bodyapp.domain.DailyHitState
import com.improvement.bodyapp.domain.DailyNutritionTotals
import com.improvement.bodyapp.domain.DailyTargetEvaluator
import com.improvement.bodyapp.domain.DailyTargetStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyTargetEvaluatorTest {

    private fun statusFor(
        epochDay: Long,
        calories: Int,
        proteinG: Double,
        mealCount: Int,
        calorieTarget: Int = 2000,
        proteinTargetG: Int = 150
    ): DailyTargetStatus {
        return DailyTargetEvaluator.evaluate(
            totals = DailyNutritionTotals(
                dateEpochDay = epochDay,
                calories = calories,
                proteinG = proteinG,
                carbsG = 200.0,
                fatG = 60.0,
                mealCount = mealCount
            ),
            calorieTarget = calorieTarget,
            proteinTargetG = proteinTargetG,
            carbsTargetG = 220,
            fatTargetG = 65
        )
    }

    @Test
    fun evaluate_noMeals_returnsNoData() {
        val status = statusFor(epochDay = 100L, calories = 0, proteinG = 0.0, mealCount = 0)
        assertEquals(DailyHitState.NO_DATA, status.state)
        assertFalse(status.caloriesHit)
        assertFalse(status.proteinHit)
        assertFalse(status.isFullHit)
    }

    @Test
    fun evaluate_withinPlusMinus10PercentCaloriesAndAtLeast90PercentProtein_returnsGoalHit() {
        // Exact lower boundary: 1800 kcal (90% of 2000), 135g protein (90% of 150)
        val lowerBoundary = statusFor(epochDay = 100L, calories = 1800, proteinG = 135.0, mealCount = 3)
        assertTrue(lowerBoundary.caloriesHit)
        assertTrue(lowerBoundary.proteinHit)
        assertTrue(lowerBoundary.isFullHit)
        assertEquals(DailyHitState.GOAL_HIT, lowerBoundary.state)

        // Exact upper boundary: 2200 kcal (110% of 2000), 160g protein
        val upperBoundary = statusFor(epochDay = 101L, calories = 2200, proteinG = 160.0, mealCount = 4)
        assertTrue(upperBoundary.caloriesHit)
        assertTrue(upperBoundary.proteinHit)
        assertTrue(upperBoundary.isFullHit)
        assertEquals(DailyHitState.GOAL_HIT, upperBoundary.state)
    }

    @Test
    fun evaluate_inProgressWhenUnderCaloriesOrUnderProtein() {
        val underCalories = statusFor(epochDay = 100L, calories = 1799, proteinG = 150.0, mealCount = 2)
        assertFalse(underCalories.caloriesHit)
        assertTrue(underCalories.proteinHit)
        assertFalse(underCalories.isFullHit)
        assertEquals(DailyHitState.IN_PROGRESS, underCalories.state)

        val underProtein = statusFor(epochDay = 101L, calories = 2000, proteinG = 134.9, mealCount = 3)
        assertTrue(underProtein.caloriesHit)
        assertFalse(underProtein.proteinHit)
        assertFalse(underProtein.isFullHit)
        assertEquals(DailyHitState.IN_PROGRESS, underProtein.state)
    }

    @Test
    fun evaluate_overTargetWhenExceeding110PercentCalories() {
        val over = statusFor(epochDay = 100L, calories = 2201, proteinG = 180.0, mealCount = 4)
        assertFalse(over.caloriesHit)
        assertTrue(over.proteinHit)
        assertFalse(over.isFullHit)
        assertEquals(DailyHitState.OVER_TARGET, over.state)
    }

    @Test
    fun calculateCurrentStreak_handlesTodayHitTodayInProgressTodayOverAndGaps() {
        val hit100 = statusFor(100L, 2000, 150.0, 3)
        val hit101 = statusFor(101L, 1950, 145.0, 3)
        val hit102 = statusFor(102L, 2100, 155.0, 3)
        val inProgress103 = statusFor(103L, 900, 70.0, 1)
        val over103 = statusFor(103L, 2500, 160.0, 4)

        // Today (102) is hit -> counts 102, 101, 100
        val mapHitToday = mapOf(100L to hit100, 101L to hit101, 102L to hit102)
        assertEquals(3, DailyTargetEvaluator.calculateCurrentStreak(mapHitToday, todayEpochDay = 102L))

        // Today (103) is still in progress -> carries streak from yesterday (102, 101, 100)
        val mapInProgressToday = mapHitToday + (103L to inProgress103)
        assertEquals(3, DailyTargetEvaluator.calculateCurrentStreak(mapInProgressToday, todayEpochDay = 103L))

        // Today (103) is over target -> breaks streak immediately to 0
        val mapOverToday = mapHitToday + (103L to over103)
        assertEquals(0, DailyTargetEvaluator.calculateCurrentStreak(mapOverToday, todayEpochDay = 103L))

        // Gap at day 101 -> only day 102 counts
        val mapWithGap = mapOf(100L to hit100, 102L to hit102)
        assertEquals(1, DailyTargetEvaluator.calculateCurrentStreak(mapWithGap, todayEpochDay = 102L))
    }

    @Test
    fun calculateBestStreak_findsLongestConsecutiveRun() {
        assertEquals(0, DailyTargetEvaluator.calculateBestStreak(emptyMap()))

        val statuses = mapOf(
            10L to statusFor(10L, 2000, 150.0, 3),
            11L to statusFor(11L, 2000, 150.0, 3),
            12L to statusFor(12L, 1200, 60.0, 2), // in progress - breaks streak
            13L to statusFor(13L, 2000, 150.0, 3),
            14L to statusFor(14L, 1900, 140.0, 3),
            15L to statusFor(15L, 2100, 155.0, 3),
            16L to statusFor(16L, 2400, 160.0, 4) // over target
        )
        assertEquals(3, DailyTargetEvaluator.calculateBestStreak(statuses))
    }
}
