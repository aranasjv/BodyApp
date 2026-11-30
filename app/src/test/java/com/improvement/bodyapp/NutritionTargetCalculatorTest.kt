package com.improvement.bodyapp

import com.improvement.bodyapp.data.local.UserProfileEntity
import com.improvement.bodyapp.domain.ActivityLevel
import com.improvement.bodyapp.domain.FitnessGoal
import com.improvement.bodyapp.domain.NutritionTargetCalculator
import com.improvement.bodyapp.domain.Sex
import com.improvement.bodyapp.domain.UnitConverter
import com.improvement.bodyapp.domain.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionTargetCalculatorTest {

    @Test
    fun mifflinStJeor_bmrAndTdee_variesBySexAndActivity() {
        val male = NutritionTargetCalculator.calculate(
            sex = Sex.MALE,
            age = 30,
            heightCm = 180.0,
            weightKg = 80.0,
            activityLevel = ActivityLevel.MODERATE,
            fitnessGoal = FitnessGoal.MAINTAIN
        )
        // 10*80 + 6.25*180 - 5*30 + 5 = 800 + 1125 - 150 + 5 = 1780
        assertEquals(1780, male.bmr)
        // 1780 * 1.55 = 2759.0
        assertEquals(2759, male.tdee)

        val female = NutritionTargetCalculator.calculate(
            sex = Sex.FEMALE,
            age = 30,
            heightCm = 180.0,
            weightKg = 80.0,
            activityLevel = ActivityLevel.SEDENTARY,
            fitnessGoal = FitnessGoal.MAINTAIN
        )
        // 800 + 1125 - 150 - 161 = 1614
        assertEquals(1614, female.bmr)
        // 1614 * 1.2 = 1936.8 -> 1937
        assertEquals(1937, female.tdee)

        val other = NutritionTargetCalculator.calculate(
            sex = Sex.OTHER,
            age = 30,
            heightCm = 180.0,
            weightKg = 80.0,
            activityLevel = ActivityLevel.LIGHT,
            fitnessGoal = FitnessGoal.MAINTAIN
        )
        // 800 + 1125 - 150 - 78 = 1697
        assertEquals(1697, other.bmr)
        // 1697 * 1.375 = 2333.375 -> 2333
        assertEquals(2333, other.tdee)
    }

    @Test
    fun bmi_andCategories_areClassifiedCorrectly() {
        val underweight = NutritionTargetCalculator.calculate(
            sex = Sex.FEMALE,
            age = 25,
            heightCm = 170.0,
            weightKg = 50.0,
            activityLevel = ActivityLevel.LIGHT,
            fitnessGoal = FitnessGoal.MAINTAIN
        )
        // 50 / (1.7^2) = 17.301 -> 17.3
        assertEquals(17.3, underweight.bmi, 0.01)
        assertEquals("Underweight", underweight.bmiCategory)

        val normal = NutritionTargetCalculator.calculate(
            sex = Sex.MALE,
            age = 26,
            heightCm = 175.0,
            weightKg = 70.0,
            activityLevel = ActivityLevel.MODERATE,
            fitnessGoal = FitnessGoal.MAINTAIN
        )
        // 70 / (1.75^2) = 22.857 -> 22.9
        assertEquals(22.9, normal.bmi, 0.01)
        assertEquals("Normal", normal.bmiCategory)

        val overweight = NutritionTargetCalculator.calculate(
            sex = Sex.MALE,
            age = 35,
            heightCm = 175.0,
            weightKg = 85.0,
            activityLevel = ActivityLevel.MODERATE,
            fitnessGoal = FitnessGoal.LOSE_FAT
        )
        // 85 / 3.0625 = 27.755 -> 27.8
        assertEquals(27.8, overweight.bmi, 0.01)
        assertEquals("Overweight", overweight.bmiCategory)

        val obese = NutritionTargetCalculator.calculate(
            sex = Sex.MALE,
            age = 40,
            heightCm = 170.0,
            weightKg = 95.0,
            activityLevel = ActivityLevel.SEDENTARY,
            fitnessGoal = FitnessGoal.LOSE_FAT
        )
        // 95 / 2.89 = 32.87 -> 32.9
        assertEquals(32.9, obese.bmi, 0.01)
        assertEquals("Obese", obese.bmiCategory)
    }

    @Test
    fun macros_differBetweenLoseFatMaintainAndBuildMuscle() {
        val loseFat = NutritionTargetCalculator.calculate(
            sex = Sex.MALE,
            age = 28,
            heightCm = 178.0,
            weightKg = 80.0,
            activityLevel = ActivityLevel.MODERATE,
            fitnessGoal = FitnessGoal.LOSE_FAT
        )
        val maintain = NutritionTargetCalculator.calculate(
            sex = Sex.MALE,
            age = 28,
            heightCm = 178.0,
            weightKg = 80.0,
            activityLevel = ActivityLevel.MODERATE,
            fitnessGoal = FitnessGoal.MAINTAIN
        )
        val buildMuscle = NutritionTargetCalculator.calculate(
            sex = Sex.MALE,
            age = 28,
            heightCm = 178.0,
            weightKg = 80.0,
            activityLevel = ActivityLevel.MODERATE,
            fitnessGoal = FitnessGoal.BUILD_MUSCLE
        )

        assertEquals(maintain.tdee - 400, loseFat.calories)
        assertEquals(maintain.tdee, maintain.calories)
        assertEquals(maintain.tdee + 250, buildMuscle.calories)

        // 2.0 g/kg for Lose Fat and Build Muscle; 1.6 g/kg for Maintain
        assertEquals(160, loseFat.proteinG)
        assertEquals(128, maintain.proteinG)
        assertEquals(160, buildMuscle.proteinG)

        assertTrue(buildMuscle.carbsG > loseFat.carbsG)
        assertTrue(buildMuscle.fatG > loseFat.fatG)
        assertEquals(2800, maintain.waterMl) // 80 * 35
    }

    @Test
    fun calculateFromEntity_andMinimumCaloriesClamp() {
        val tinyProfile = UserProfileEntity(
            sex = "UNKNOWN_SEX",
            age = 18,
            heightCm = 145.0,
            currentWeightKg = 40.0,
            activityLevel = "UNKNOWN_ACT",
            fitnessGoal = "LOSE_FAT"
        )
        val targets = NutritionTargetCalculator.calculate(tinyProfile)
        assertTrue(targets.bmr >= 800)
        assertTrue(targets.calories >= 1200)
        assertTrue(targets.proteinG >= 50)
        assertTrue(targets.carbsG >= 50)
        assertTrue(targets.fatG >= 30)
    }

    @Test
    fun unitConverter_weightHeightWaterConversions() {
        // Weight kg <-> lbs
        assertEquals(75.0, UnitConverter.kgToDisplay(75.0, UnitSystem.METRIC), 0.001)
        val lbs = UnitConverter.kgToDisplay(75.0, UnitSystem.IMPERIAL)
        assertEquals(165.3467, lbs, 0.01)
        assertEquals(75.0, UnitConverter.displayToKg(lbs, UnitSystem.IMPERIAL), 0.001)
        assertEquals("75.0 kg", UnitConverter.formatWeight(75.0, UnitSystem.METRIC))
        assertEquals("165.3 lbs", UnitConverter.formatWeight(75.0, UnitSystem.IMPERIAL))

        // Height cm <-> ft/in
        val (feet, inches) = UnitConverter.cmToFeetInches(180.0)
        assertEquals(5, feet)
        assertEquals(11, inches) // 180 / 2.54 = 70.866 -> 71 in = 5'11"
        val backToCm = UnitConverter.feetInchesToCm(5, 11)
        assertEquals(180.34, backToCm, 0.01)
        assertEquals("180 cm", UnitConverter.formatHeight(180.0, UnitSystem.METRIC))
        assertEquals("5'11\"", UnitConverter.formatHeight(180.0, UnitSystem.IMPERIAL))

        // Water ml <-> oz
        val oz = UnitConverter.mlToOz(1000)
        assertEquals(33.814, oz, 0.01)
        assertEquals(1000, UnitConverter.ozToMl(oz))
        assertEquals("250 ml", UnitConverter.formatWater(250, UnitSystem.METRIC))
        assertEquals("8 oz", UnitConverter.formatWater(250, UnitSystem.IMPERIAL))
    }
}
