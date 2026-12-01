package com.improvement.bodyapp.domain

import com.improvement.bodyapp.data.local.MealLogEntity
import com.improvement.bodyapp.data.local.WeightLogEntity
import kotlin.math.log10
import kotlin.math.roundToInt

data class BodyMeasurementEntry(
    val id: String,
    val dateEpochDay: Long,
    val waistCm: Double? = null,
    val chestCm: Double? = null,
    val armsCm: Double? = null,
    val thighsCm: Double? = null,
    val hipsCm: Double? = null,
    val neckCm: Double? = null
)

enum class ProgressPhotoPose(val label: String) {
    FRONT("Front"),
    SIDE("Side"),
    BACK("Back")
}

data class ProgressPhotoEntry(
    val id: String,
    val dateEpochDay: Long,
    val pose: ProgressPhotoPose,
    val photoPath: String,
    val weightKg: Double
)

data class WeightTrendPoint(
    val epochDay: Long,
    val rawKg: Double,
    val movingAvg7dKg: Double
)

data class WeightTrendSummary(
    val latestKg: Double,
    val latestMovingAvgKg: Double,
    val weeklyPaceKg: Double,
    val points: List<WeightTrendPoint>
)

data class MuscleVolumeSummary(
    val muscleGroup: String,
    val completedSets: Int,
    val targetSets: Int,
    val isLagging: Boolean
)

data class AdaptiveCalorieRecommendation(
    val avg7dIntake: Int,
    val avg7dActiveBurn: Int,
    val weeklyWeightPaceKg: Double,
    val currentTargetCalories: Int,
    val recommendedCalories: Int,
    val deltaCalories: Int,
    val headline: String,
    val guidance: String,
    val loggedDaysCount: Int
)

data class ProteinPacingSlot(
    val mealType: MealType,
    val currentG: Double,
    val targetG: Int,
    val isHit: Boolean
)

data class ProteinPacingSummary(
    val slots: List<ProteinPacingSlot>,
    val totalProteinG: Double,
    val targetProteinG: Int
)

data class RecoveryCheckIn(
    val dateEpochDay: Long,
    val sleepHours: Double,
    val energyScore: Int,
    val sorenessLevel: Int
) {
    val readinessScore: Int
        get() = PhysiqueCalculators.computeReadinessScore(sleepHours, energyScore, sorenessLevel)

    val readinessLabel: String
        get() = when {
            readinessScore >= 75 -> "Ready to Push"
            readinessScore >= 50 -> "Train Smart"
            else -> "Active Recovery"
        }
}

data class PhysiqueNudgeSettings(
    val eveningStepNudge: Boolean = true,
    val dinnerProteinAlert: Boolean = true,
    val hydrationPaceCheck: Boolean = false
)

data class SavedProfileSlot(
    val slotId: String,
    val displayName: String,
    val themeMode: ThemeMode,
    val sex: String,
    val age: Int,
    val heightCm: Double,
    val currentWeightKg: Double,
    val goalWeightKg: Double,
    val activityLevel: String,
    val fitnessGoal: String,
    val useAutoTargets: Boolean,
    val manualCalories: Int,
    val manualProteinG: Int,
    val manualCarbsG: Int,
    val manualFatG: Int,
    val manualWaterMl: Int,
    val weeklyWorkoutTarget: Int,
    val unitSystem: String,
    val stepGoal: Int,
    val activePlanName: String
)

object PhysiqueCalculators {

    private val weeklyTargets = listOf(
        "Chest" to 14,
        "Back" to 16,
        "Glutes" to 14,
        "Quads" to 12,
        "Hamstrings" to 10,
        "Shoulders" to 12,
        "Arms" to 12,
        "Calves" to 10,
        "Core" to 10
    )

    fun estimateBodyFatPercent(
        sex: Sex,
        heightCm: Double,
        waistCm: Double?,
        neckCm: Double?,
        hipsCm: Double?
    ): Double? {
        if (heightCm < 100.0 || waistCm == null || waistCm <= 30.0) return null
        val bf = when (sex) {
            Sex.FEMALE -> {
                val safeHips = hipsCm ?: return null
                if (safeHips <= 30.0) return null
                val safeNeck = neckCm?.takeIf { it > 15.0 } ?: (heightCm * 0.195)
                val circum = waistCm + safeHips - safeNeck
                if (circum <= 1.0) return null
                val density = 1.29579 - 0.35004 * log10(circum) + 0.22100 * log10(heightCm)
                if (density <= 0.1) return null
                495.0 / density - 450.0
            }
            Sex.MALE, Sex.OTHER -> {
                val safeNeck = neckCm?.takeIf { it > 15.0 } ?: (heightCm * 0.215)
                val diff = waistCm - safeNeck
                if (diff <= 1.0) return null
                val density = 1.0324 - 0.19077 * log10(diff) + 0.15456 * log10(heightCm)
                if (density <= 0.1) return null
                495.0 / density - 450.0
            }
        }
        return bf.takeIf { it.isFinite() }?.coerceIn(4.0, 55.0)
    }

    fun computeWeightTrend(
        logs: List<WeightLogEntity>,
        fallbackWeightKg: Double
    ): WeightTrendSummary {
        if (logs.isEmpty()) {
            return WeightTrendSummary(
                latestKg = fallbackWeightKg,
                latestMovingAvgKg = fallbackWeightKg,
                weeklyPaceKg = 0.0,
                points = emptyList()
            )
        }
        val byDay = logs.groupBy { it.dateEpochDay }
            .toSortedMap()
            .map { (day, entries) -> day to entries.map { it.weightKg }.average() }

        val points = byDay.mapIndexed { _, (day, raw) ->
            val window = byDay.filter { (d, _) -> d in (day - 6L)..day }.map { it.second }
            val avg = if (window.isNotEmpty()) window.average() else raw
            WeightTrendPoint(
                epochDay = day,
                rawKg = raw,
                movingAvg7dKg = avg
            )
        }
        val latest = points.last()
        val recentPoints = points.filter { it.epochDay >= latest.epochDay - 14L }
        val pace = if (recentPoints.size >= 2) {
            val first = recentPoints.first()
            val last = recentPoints.last()
            val spanDays = (last.epochDay - first.epochDay).coerceAtLeast(1L)
            if (spanDays >= 3L) {
                ((last.movingAvg7dKg - first.movingAvg7dKg) / spanDays.toDouble()) * 7.0
            } else {
                0.0
            }
        } else {
            0.0
        }
        return WeightTrendSummary(
            latestKg = latest.rawKg,
            latestMovingAvgKg = latest.movingAvg7dKg,
            weeklyPaceKg = pace,
            points = points.takeLast(21)
        )
    }

    fun computeWeeklyMuscleVolume(
        sessions: List<WorkoutSessionWithSets>,
        plans: List<WorkoutPlanWithDays>,
        todayEpochDay: Long
    ): List<MuscleVolumeSummary> {
        val templateLookup = HashMap<String, String>()
        plans.forEach { plan ->
            plan.days.forEach { day ->
                day.exercises.forEach { ex ->
                    templateLookup[ex.name.trim().lowercase()] = ex.muscleGroup
                }
            }
        }

        val counts = linkedMapOf<String, Int>().apply {
            weeklyTargets.forEach { (group, _) -> put(group, 0) }
        }
        val minDay = todayEpochDay - 6L
        sessions.filter { it.session.dateEpochDay in minDay..todayEpochDay }
            .forEach { sessionWithSets ->
                sessionWithSets.sets.filter { it.isCompleted }.forEach { set ->
                    val normalizedGroup = mapToCoreMuscleGroup(
                        exerciseName = set.exerciseName,
                        templateMuscleGroup = templateLookup[set.exerciseName.trim().lowercase()]
                    )
                    if (normalizedGroup != null && counts.containsKey(normalizedGroup)) {
                        counts[normalizedGroup] = (counts[normalizedGroup] ?: 0) + 1
                    }
                }
            }

        return weeklyTargets.map { (group, target) ->
            val completed = counts[group] ?: 0
            MuscleVolumeSummary(
                muscleGroup = group,
                completedSets = completed,
                targetSets = target,
                isLagging = completed < (target * 0.7).roundToInt()
            )
        }
    }

    fun mapToCoreMuscleGroup(
        exerciseName: String,
        templateMuscleGroup: String?
    ): String? {
        val combined = "${templateMuscleGroup.orEmpty()} $exerciseName".lowercase()
        return when {
            // Specific / compound disambiguations first (prevent Rear Delt -> Chest, Overhead Triceps -> Shoulders, Leg Curl -> Arms)
            combined.contains("rear delt") || combined.contains("reverse fly") ||
                combined.contains("face pull") -> "Shoulders"
            combined.contains("leg curl") || combined.contains("hamstring") ||
                combined.contains("romanian") || combined.contains("rdl") -> "Hamstrings"
            combined.contains("tricep") || combined.contains("bicep") ||
                combined.contains("brachialis") || combined.contains("pushdown") ||
                combined.contains("curl") -> "Arms"
            combined.contains("calf") || combined.contains("calves") -> "Calves"
            combined.contains("glute") || combined.contains("bridge") ||
                combined.contains("hip thrust") || combined.contains("donkey") ||
                combined.contains("hydrant") || combined.contains("swing") -> "Glutes"
            combined.contains("quad") || combined.contains("squat") ||
                combined.contains("lunge") || combined.contains("leg press") ||
                combined.contains("leg extension") -> "Quads"
            combined.contains("chest") || combined.contains("bench") ||
                combined.contains("push-up") || combined.contains("push up") ||
                combined.contains("pushup") || combined.contains("floor press") ||
                combined.contains("fly") || combined.contains("pec") -> "Chest"
            combined.contains("back") || combined.contains("row") ||
                combined.contains("pull") || combined.contains("lat") ||
                combined.contains("deadlift") -> "Back"
            combined.contains("shoulder") || combined.contains("delt") ||
                combined.contains("overhead") || combined.contains("lateral") ||
                combined.contains("arnold") || combined.contains("halo") -> "Shoulders"
            combined.contains("core") || combined.contains("plank") ||
                combined.contains("bug") || combined.contains("twist") ||
                combined.contains("crunch") || combined.contains("ab") ||
                combined.contains("oblique") -> "Core"
            else -> null
        }
    }

    fun computeAdaptiveCalories(
        goal: FitnessGoal,
        currentCalories: Int,
        activity7Days: List<DailyActivityRecord>,
        weightTrend: WeightTrendSummary
    ): AdaptiveCalorieRecommendation {
        val logged = activity7Days.filter { it.caloriesEaten > 0 }
        val avgIntake = if (logged.isNotEmpty()) logged.map { it.caloriesEaten }.average().roundToInt() else 0
        val avgBurn = if (activity7Days.isNotEmpty()) {
            activity7Days.map { it.totalActiveBurn }.average().roundToInt()
        } else {
            0
        }
        val pace = weightTrend.weeklyPaceKg

        if (logged.size < 3 || weightTrend.points.size < 3) {
            return AdaptiveCalorieRecommendation(
                avg7dIntake = avgIntake,
                avg7dActiveBurn = avgBurn,
                weeklyWeightPaceKg = pace,
                currentTargetCalories = currentCalories,
                recommendedCalories = currentCalories,
                deltaCalories = 0,
                headline = "Keep logging 3+ days for weekly calibration",
                guidance = "Keeping $currentCalories kcal while collecting 7-day intake and weigh-in data.",
                loggedDaysCount = logged.size
            )
        }

        val delta = when (goal) {
            FitnessGoal.LOSE_FAT -> when {
                pace > -0.15 -> -150
                pace < -0.90 -> 150
                else -> 0
            }
            FitnessGoal.BUILD_MUSCLE -> when {
                pace < 0.08 -> 150
                pace > 0.55 -> -120
                else -> 0
            }
            FitnessGoal.MAINTAIN -> when {
                pace > 0.25 -> -120
                pace < -0.25 -> 120
                else -> 0
            }
        }
        val recommended = (currentCalories + delta).coerceIn(1200, 4500)
        val actualDelta = recommended - currentCalories
        val (headline, guidance) = when {
            actualDelta == 0 -> "Right on pace" to
                "Keeping calories at $recommended kcal keeps you smoothly on track for ${goal.label.lowercase()}."
            actualDelta < 0 -> "Trim ${-actualDelta} kcal to stay on pace" to
                "7-day trend slowed relative to goal. Lowering to $recommended kcal (or adding +1,500 daily steps) nudges progress forward."
            else -> "Add +$actualDelta kcal for recovery" to
                "Weight pace is outrunning your target. Bumping to $recommended kcal protects strength and lean muscle."
        }
        return AdaptiveCalorieRecommendation(
            avg7dIntake = avgIntake,
            avg7dActiveBurn = avgBurn,
            weeklyWeightPaceKg = pace,
            currentTargetCalories = currentCalories,
            recommendedCalories = recommended,
            deltaCalories = actualDelta,
            headline = headline,
            guidance = guidance,
            loggedDaysCount = logged.size
        )
    }

    fun computeProteinPacing(
        meals: List<MealLogEntity>,
        targetProteinG: Int
    ): ProteinPacingSummary {
        val safeTarget = targetProteinG.coerceAtLeast(40)
        val slotTarget = (safeTarget / 4.0).roundToInt().coerceAtLeast(15)
        val order = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.SNACK, MealType.DINNER)
        val grouped = meals.groupBy { raw ->
            runCatching { MealType.valueOf(raw.mealType) }.getOrDefault(MealType.SNACK)
        }
        val slots = order.map { type ->
            val current = grouped[type].orEmpty().sumOf { it.proteinG }
            ProteinPacingSlot(
                mealType = type,
                currentG = current,
                targetG = slotTarget,
                isHit = current >= slotTarget * 0.85
            )
        }
        return ProteinPacingSummary(
            slots = slots,
            totalProteinG = meals.sumOf { it.proteinG },
            targetProteinG = safeTarget
        )
    }

    fun computeReadinessScore(
        sleepHours: Double,
        energyScore: Int,
        sorenessLevel: Int
    ): Int {
        val sleepPts = (((sleepHours.coerceIn(3.0, 9.0) - 3.0) / 5.0) * 45.0)
            .roundToInt()
            .coerceIn(0, 45)
        val energyPts = (energyScore.coerceIn(1, 5) * 7)
        val sorenessPts = when (sorenessLevel.coerceIn(1, 3)) {
            1 -> 20
            2 -> 12
            else -> 4
        }
        return (sleepPts + energyPts + sorenessPts).coerceIn(0, 100)
    }
}
