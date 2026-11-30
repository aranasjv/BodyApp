package com.improvement.bodyapp.domain

import com.improvement.bodyapp.data.local.UserProfileEntity
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

object NutritionTargetCalculator {

    fun calculate(profile: UserProfileEntity): RecommendedTargets {
        val sex = runCatching { Sex.valueOf(profile.sex) }.getOrDefault(Sex.MALE)
        val activity = runCatching { ActivityLevel.valueOf(profile.activityLevel) }
            .getOrDefault(ActivityLevel.MODERATE)
        val goal = runCatching { FitnessGoal.valueOf(profile.fitnessGoal) }
            .getOrDefault(FitnessGoal.MAINTAIN)
        return calculate(
            sex = sex,
            age = profile.age,
            heightCm = profile.heightCm,
            weightKg = profile.currentWeightKg,
            activityLevel = activity,
            fitnessGoal = goal
        )
    }

    fun calculate(
        sex: Sex,
        age: Int,
        heightCm: Double,
        weightKg: Double,
        activityLevel: ActivityLevel,
        fitnessGoal: FitnessGoal
    ): RecommendedTargets {
        val safeAge = age.coerceIn(13, 100)
        val safeHeight = heightCm.coerceIn(100.0, 250.0)
        val safeWeight = weightKg.coerceIn(30.0, 300.0)

        val sexOffset = when (sex) {
            Sex.MALE -> 5.0
            Sex.FEMALE -> -161.0
            Sex.OTHER -> -78.0
        }
        val bmrRaw = (10.0 * safeWeight) + (6.25 * safeHeight) - (5.0 * safeAge) + sexOffset
        val bmr = max(800, bmrRaw.roundToInt())
        val tdee = (bmr * activityLevel.multiplier).roundToInt()

        val heightMeters = safeHeight / 100.0
        val bmiRaw = safeWeight / (heightMeters * heightMeters)
        val bmi = (bmiRaw * 10.0).roundToInt() / 10.0
        val bmiCategory = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Normal"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }

        val calories = max(1200, tdee + fitnessGoal.calorieDelta)
        val proteinPerKg = when (fitnessGoal) {
            FitnessGoal.LOSE_FAT, FitnessGoal.BUILD_MUSCLE -> 2.0
            FitnessGoal.MAINTAIN -> 1.6
        }
        val proteinG = (safeWeight * proteinPerKg).roundToInt().coerceAtLeast(50)
        val fatG = ((calories * 0.25) / 9.0).roundToInt().coerceAtLeast(30)
        val remainingCalories = calories - (proteinG * 4) - (fatG * 9)
        val carbsG = max(50, (remainingCalories / 4.0).roundToInt())
        val waterMl = (safeWeight * 35.0).roundToInt()

        return RecommendedTargets(
            bmr = bmr,
            tdee = tdee,
            bmi = bmi,
            bmiCategory = bmiCategory,
            calories = calories,
            proteinG = proteinG,
            carbsG = carbsG,
            fatG = fatG,
            waterMl = waterMl
        )
    }
}

object UnitConverter {
    private const val KG_TO_LBS = 2.20462262185
    private const val ML_TO_OZ = 0.0338140227
    private const val CM_PER_INCH = 2.54

    fun kgToDisplay(kg: Double, unitSystem: UnitSystem): Double {
        return when (unitSystem) {
            UnitSystem.METRIC -> kg
            UnitSystem.IMPERIAL -> kg * KG_TO_LBS
        }
    }

    fun displayToKg(value: Double, unitSystem: UnitSystem): Double {
        return when (unitSystem) {
            UnitSystem.METRIC -> value
            UnitSystem.IMPERIAL -> value / KG_TO_LBS
        }
    }

    fun formatWeight(kg: Double, unitSystem: UnitSystem): String {
        val display = kgToDisplay(kg, unitSystem)
        val unit = if (unitSystem == UnitSystem.METRIC) "kg" else "lbs"
        return String.format(Locale.US, "%.1f %s", display, unit)
    }

    fun cmToFeetInches(cm: Double): Pair<Int, Int> {
        val totalInches = (cm / CM_PER_INCH).roundToInt().coerceAtLeast(0)
        val feet = totalInches / 12
        val inches = totalInches % 12
        return feet to inches
    }

    fun feetInchesToCm(feet: Int, inches: Int): Double {
        val totalInches = (feet.coerceAtLeast(0) * 12) + inches.coerceIn(0, 11)
        return totalInches * CM_PER_INCH
    }

    fun formatHeight(cm: Double, unitSystem: UnitSystem): String {
        return when (unitSystem) {
            UnitSystem.METRIC -> "${cm.roundToInt()} cm"
            UnitSystem.IMPERIAL -> {
                val (feet, inches) = cmToFeetInches(cm)
                "${feet}'${inches}\""
            }
        }
    }

    fun mlToOz(ml: Int): Double = ml * ML_TO_OZ

    fun ozToMl(oz: Double): Int = (oz / ML_TO_OZ).roundToInt()

    fun formatWater(ml: Int, unitSystem: UnitSystem): String {
        return when (unitSystem) {
            UnitSystem.METRIC -> "$ml ml"
            UnitSystem.IMPERIAL -> "${mlToOz(ml).roundToInt()} oz"
        }
    }
}
