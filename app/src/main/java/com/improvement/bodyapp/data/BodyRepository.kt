package com.improvement.bodyapp.data

import android.net.Uri
import com.improvement.bodyapp.data.ai.FoodPhotoAnalyzer
import com.improvement.bodyapp.data.ai.WorkoutCoachAnalyzer
import com.improvement.bodyapp.data.local.BodyDatabase
import com.improvement.bodyapp.data.local.DatabaseSeeder
import com.improvement.bodyapp.data.local.ExerciseTemplateEntity
import com.improvement.bodyapp.data.local.HydrationLogEntity
import com.improvement.bodyapp.data.local.LoggedSetEntity
import com.improvement.bodyapp.data.local.MealLogEntity
import com.improvement.bodyapp.data.local.UserProfileEntity
import com.improvement.bodyapp.data.local.WeightLogEntity
import com.improvement.bodyapp.data.local.WorkoutDayEntity
import com.improvement.bodyapp.data.local.WorkoutPlanEntity
import com.improvement.bodyapp.data.local.WorkoutSessionEntity
import com.improvement.bodyapp.data.media.MealPhotoStorage
import com.improvement.bodyapp.data.prefs.AppPreferences
import com.improvement.bodyapp.domain.BodyMeasurementEntry
import com.improvement.bodyapp.domain.ExerciseHistoryHint
import com.improvement.bodyapp.domain.FoodAnalysisResult
import com.improvement.bodyapp.domain.PhysiqueNudgeSettings
import com.improvement.bodyapp.domain.ProgressPhotoEntry
import com.improvement.bodyapp.domain.ProgressPhotoPose
import com.improvement.bodyapp.domain.RecoveryCheckIn
import com.improvement.bodyapp.domain.SavedProfileSlot
import com.improvement.bodyapp.domain.SplitType
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutCalculator
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.domain.WorkoutPlanWithDays
import com.improvement.bodyapp.domain.WorkoutSessionWithSets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class BodyRepository(
    private val db: BodyDatabase,
    private val photoStorage: MealPhotoStorage,
    private val foodAnalyzer: FoodPhotoAnalyzer,
    private val workoutCoachAnalyzer: WorkoutCoachAnalyzer,
    private val preferences: AppPreferences
) {
    private val workoutPlanDao = db.workoutPlanDao()
    private val workoutSessionDao = db.workoutSessionDao()
    private val mealLogDao = db.mealLogDao()
    private val userProfileDao = db.userProfileDao()
    private val weightLogDao = db.weightLogDao()
    private val hydrationDao = db.hydrationDao()

    val deepseekApiKey: StateFlow<String> = preferences.deepseekApiKey
    val deepseekModel: StateFlow<String> = preferences.deepseekModel
    val themeMode: StateFlow<ThemeMode> = preferences.themeMode
    val dailyStepsByDay: StateFlow<Map<Long, Int>> = preferences.dailyStepsByDay
    val stepGoal: StateFlow<Int> = preferences.stepGoal
    val measurements: StateFlow<List<BodyMeasurementEntry>> = preferences.measurements
    val progressPhotos: StateFlow<List<ProgressPhotoEntry>> = preferences.progressPhotos
    val recoveryByDay: StateFlow<Map<Long, RecoveryCheckIn>> = preferences.recoveryByDay
    val nudgeSettings: StateFlow<PhysiqueNudgeSettings> = preferences.nudgeSettings
    val activeProfileSlotId: StateFlow<String> = preferences.activeProfileSlotId
    val savedProfiles: StateFlow<List<SavedProfileSlot>> = preferences.savedProfiles

    suspend fun ensureSeeded() {
        DatabaseSeeder.seedIfEmpty(db)
    }

    fun observePlansWithDays(): Flow<List<WorkoutPlanWithDays>> {
        return workoutPlanDao.observePlansWithDays().map { relations ->
            relations.map { planRel ->
                WorkoutPlanWithDays(
                    plan = planRel.plan,
                    days = planRel.days
                        .sortedBy { it.day.sortOrder }
                        .map { dayRel ->
                            WorkoutDayWithExercises(
                                day = dayRel.day,
                                exercises = dayRel.exercises.sortedBy { it.sortOrder }
                            )
                        }
                )
            }
        }
    }

    fun observeSessionsWithSets(): Flow<List<WorkoutSessionWithSets>> {
        return workoutSessionDao.observeAllSessionsWithSets().map { relations ->
            relations.map { rel ->
                WorkoutSessionWithSets(
                    session = rel.session,
                    sets = rel.sets.sortedWith(compareBy({ it.exerciseName }, { it.setNumber }))
                )
            }
        }
    }

    fun observeAllMeals(): Flow<List<MealLogEntity>> = mealLogDao.observeAllMeals()

    fun observeFavoriteMeals(): Flow<List<MealLogEntity>> = mealLogDao.observeFavoriteMeals()

    fun observeProfile(): Flow<UserProfileEntity> {
        return userProfileDao.observeProfile().map { it ?: UserProfileEntity(id = 1) }
    }

    fun observeWeightLogs(): Flow<List<WeightLogEntity>> = weightLogDao.observeWeightLogs()

    fun observeAllHydration(): Flow<List<HydrationLogEntity>> = hydrationDao.observeAllHydration()

    suspend fun addWaterMl(epochDay: Long, deltaMl: Int) {
        val current = hydrationDao.getHydrationForDay(epochDay)?.amountMl ?: 0
        val updated = (current + deltaMl).coerceAtLeast(0)
        hydrationDao.upsertHydration(HydrationLogEntity(dateEpochDay = epochDay, amountMl = updated))
    }

    suspend fun setActivePlan(planId: Long) {
        workoutPlanDao.setActivePlan(planId)
    }

    suspend fun createCustomPlan(
        name: String,
        splitType: SplitType,
        description: String
    ): Long {
        val id = workoutPlanDao.insertPlan(
            WorkoutPlanEntity(
                name = name.trim(),
                splitType = splitType.name,
                description = description.trim(),
                isPreset = false,
                isActive = false
            )
        )
        workoutPlanDao.setActivePlan(id)
        return id
    }

    suspend fun deletePlan(planId: Long) {
        workoutPlanDao.deletePlan(planId)
    }

    suspend fun addWorkoutDay(planId: Long, title: String, dayOfWeek: Int): Long {
        val sortOrder = workoutPlanDao.nextDaySortOrder(planId)
        return workoutPlanDao.insertDay(
            WorkoutDayEntity(
                planId = planId,
                title = title.trim(),
                dayOfWeek = dayOfWeek.coerceIn(1, 7),
                sortOrder = sortOrder
            )
        )
    }

    suspend fun deleteWorkoutDay(dayId: Long) {
        workoutPlanDao.deleteDay(dayId)
    }

    suspend fun addExercise(
        dayId: Long,
        name: String,
        muscleGroup: String,
        targetSets: Int,
        targetReps: String,
        restSeconds: Int
    ): Long {
        val sortOrder = workoutPlanDao.nextExerciseSortOrder(dayId)
        return workoutPlanDao.insertExercise(
            ExerciseTemplateEntity(
                workoutDayId = dayId,
                name = name.trim(),
                muscleGroup = muscleGroup.trim().ifEmpty { "General" },
                targetSets = targetSets.coerceIn(1, 20),
                targetReps = targetReps.trim().ifEmpty { "8-12" },
                restSeconds = restSeconds.coerceIn(15, 600),
                sortOrder = sortOrder
            )
        )
    }

    suspend fun updateExercise(exercise: ExerciseTemplateEntity) {
        workoutPlanDao.updateExercise(exercise)
    }

    suspend fun deleteExercise(exerciseId: Long) {
        workoutPlanDao.deleteExercise(exerciseId)
    }

    suspend fun getExerciseHistoryHints(exerciseNames: List<String>): Map<String, ExerciseHistoryHint> {
        if (exerciseNames.isEmpty()) return emptyMap()
        val rows = workoutSessionDao.getCompletedSetHistory()
        val grouped = rows.groupBy { it.exerciseName.trim().lowercase() }

        val result = HashMap<String, ExerciseHistoryHint>()
        for (name in exerciseNames) {
            val key = name.trim().lowercase()
            val matches = grouped[key] ?: continue
            val latest = matches.firstOrNull() ?: continue
            val bestWeight = matches.maxOf { it.weightKg }
            val best1Rm = matches.maxOf { WorkoutCalculator.estimate1Rm(it.weightKg, it.reps) }
            result[key] = ExerciseHistoryHint(
                exerciseName = name,
                lastWeightKg = latest.weightKg,
                lastReps = latest.reps,
                bestWeightKg = bestWeight,
                bestEstimated1Rm = best1Rm
            )
        }
        return result
    }

    suspend fun saveWorkoutSession(
        session: WorkoutSessionEntity,
        sets: List<LoggedSetEntity>
    ): Long {
        return workoutSessionDao.insertSessionWithSets(session, sets)
    }

    suspend fun deleteWorkoutSession(sessionId: Long) {
        workoutSessionDao.deleteSession(sessionId)
    }

    fun createCameraCaptureUri(): Uri = photoStorage.createCameraCaptureUri()

    suspend fun persistPhoto(uri: Uri): String? = photoStorage.persistCompressedPhoto(uri)

    suspend fun analyzeFoodPhoto(photoPath: String): FoodAnalysisResult {
        return foodAnalyzer.analyzeFoodPhoto(
            photoPath = photoPath,
            apiKey = preferences.deepseekApiKey.value,
            preferredModel = preferences.deepseekModel.value
        )
    }

    suspend fun getMealById(mealId: Long): MealLogEntity? = mealLogDao.getMealById(mealId)

    suspend fun upsertMeal(meal: MealLogEntity): Long = mealLogDao.upsertMeal(meal)

    suspend fun setMealFavorite(mealId: Long, isFavorite: Boolean) {
        mealLogDao.setFavorite(mealId, isFavorite)
    }

    suspend fun deleteMeal(mealId: Long) {
        val meal = mealLogDao.getMealById(mealId)
        mealLogDao.deleteMeal(mealId)
        val path = meal?.photoPath
        if (!path.isNullOrBlank()) {
            val stillReferenced = mealLogDao.observeAllMeals().first().any { it.photoPath == path }
            if (!stillReferenced) {
                photoStorage.deletePhotoIfExists(path)
            }
        }
    }

    suspend fun updateProfile(profile: UserProfileEntity) {
        userProfileDao.upsertProfile(profile.copy(id = 1))
    }

    suspend fun logBodyWeight(epochDay: Long, weightKg: Double, notes: String) {
        weightLogDao.insertWeightLog(
            WeightLogEntity(
                dateEpochDay = epochDay,
                weightKg = weightKg,
                notes = notes.trim()
            )
        )
        val profile = userProfileDao.getProfileOnce() ?: UserProfileEntity(id = 1)
        userProfileDao.upsertProfile(profile.copy(id = 1, currentWeightKg = weightKg))
    }

    suspend fun deleteWeightLog(id: Long) {
        weightLogDao.deleteWeightLog(id)
    }

    fun saveDeepseekSettings(apiKey: String, model: String) {
        preferences.saveDeepseekSettings(apiKey, model)
    }

    suspend fun testDeepseekApiKey(apiKey: String, model: String): Result<String> {
        return foodAnalyzer.testApiKey(apiKey, model)
    }

    fun saveThemeMode(mode: ThemeMode) {
        preferences.saveThemeMode(mode)
    }

    fun recordHardwareStepTotal(epochDay: Long, sensorTotal: Int) {
        preferences.recordHardwareStepTotal(epochDay, sensorTotal)
    }

    fun addManualSteps(epochDay: Long, delta: Int) {
        preferences.addManualSteps(epochDay, delta)
    }

    fun setStepsForDay(epochDay: Long, exactSteps: Int) {
        preferences.setStepsForDay(epochDay, exactSteps)
    }

    fun saveStepGoal(goal: Int) {
        preferences.saveStepGoal(goal)
    }

    fun saveMeasurement(entry: BodyMeasurementEntry) {
        preferences.saveMeasurement(entry)
    }

    fun deleteMeasurement(id: String) {
        preferences.deleteMeasurement(id)
    }

    suspend fun addProgressPhotoFromUri(
        uri: Uri,
        epochDay: Long,
        pose: ProgressPhotoPose,
        weightKg: Double
    ): ProgressPhotoEntry? {
        val persistedPath = photoStorage.persistCompressedPhoto(uri) ?: return null
        val entry = ProgressPhotoEntry(
            id = "photo_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
            dateEpochDay = epochDay,
            pose = pose,
            photoPath = persistedPath,
            weightKg = weightKg
        )
        preferences.addProgressPhoto(entry)
        return entry
    }

    suspend fun deleteProgressPhoto(id: String) {
        val removed = preferences.deleteProgressPhoto(id)
        photoStorage.deletePhotoIfExists(removed?.photoPath)
    }

    fun saveRecoveryCheckIn(checkIn: RecoveryCheckIn) {
        preferences.saveRecoveryCheckIn(checkIn)
    }

    fun saveNudgeSettings(settings: PhysiqueNudgeSettings) {
        preferences.saveNudgeSettings(settings)
    }

    suspend fun switchProfileSlot(
        targetSlotId: String,
        currentProfile: UserProfileEntity,
        currentActivePlanName: String
    ) {
        val currentSlotId = preferences.activeProfileSlotId.value
        val existingCurrent = preferences.savedProfiles.value.firstOrNull { it.slotId == currentSlotId }
        val updatedCurrent = SavedProfileSlot(
            slotId = currentSlotId,
            displayName = existingCurrent?.displayName ?: if (currentSlotId == "partner") "Partner" else "You",
            themeMode = preferences.themeMode.value,
            sex = currentProfile.sex,
            age = currentProfile.age,
            heightCm = currentProfile.heightCm,
            currentWeightKg = currentProfile.currentWeightKg,
            goalWeightKg = currentProfile.goalWeightKg,
            activityLevel = currentProfile.activityLevel,
            fitnessGoal = currentProfile.fitnessGoal,
            useAutoTargets = currentProfile.useAutoTargets,
            manualCalories = currentProfile.manualCalories,
            manualProteinG = currentProfile.manualProteinG,
            manualCarbsG = currentProfile.manualCarbsG,
            manualFatG = currentProfile.manualFatG,
            manualWaterMl = currentProfile.manualWaterMl,
            weeklyWorkoutTarget = currentProfile.weeklyWorkoutTarget,
            unitSystem = currentProfile.unitSystem,
            stepGoal = preferences.stepGoal.value,
            activePlanName = currentActivePlanName
        )
        preferences.upsertProfileSlot(updatedCurrent)

        val target = preferences.savedProfiles.value.firstOrNull { it.slotId == targetSlotId } ?: return
        userProfileDao.upsertProfile(
            UserProfileEntity(
                id = 1,
                sex = target.sex,
                age = target.age,
                heightCm = target.heightCm,
                currentWeightKg = target.currentWeightKg,
                goalWeightKg = target.goalWeightKg,
                activityLevel = target.activityLevel,
                fitnessGoal = target.fitnessGoal,
                useAutoTargets = target.useAutoTargets,
                manualCalories = target.manualCalories,
                manualProteinG = target.manualProteinG,
                manualCarbsG = target.manualCarbsG,
                manualFatG = target.manualFatG,
                manualWaterMl = target.manualWaterMl,
                weeklyWorkoutTarget = target.weeklyWorkoutTarget,
                unitSystem = target.unitSystem
            )
        )
        preferences.saveThemeMode(target.themeMode)
        preferences.saveStepGoal(target.stepGoal)
        preferences.setActiveProfileSlotId(targetSlotId)

        if (target.activePlanName.isNotBlank()) {
            val allPlans = workoutPlanDao.observePlansWithDays().first()
            val match = allPlans.firstOrNull {
                it.plan.name.equals(target.activePlanName, ignoreCase = true)
            }
            if (match != null) {
                workoutPlanDao.setActivePlan(match.plan.id)
            }
        }
    }

    suspend fun buildBackupJsonString(): String {
        val profile = userProfileDao.getProfileOnce() ?: UserProfileEntity(id = 1)
        val weightLogs = weightLogDao.observeWeightLogs().first()
        val hydrationLogs = hydrationDao.observeAllHydration().first()
        val meals = mealLogDao.observeAllMeals().first()

        val root = JSONObject()
            .put("version", 1)
            .put("exportedAtMillis", System.currentTimeMillis())
            .put("preferences", preferences.exportPreferencesJson())
            .put(
                "profile",
                JSONObject()
                    .put("sex", profile.sex)
                    .put("age", profile.age)
                    .put("heightCm", profile.heightCm)
                    .put("currentWeightKg", profile.currentWeightKg)
                    .put("goalWeightKg", profile.goalWeightKg)
                    .put("activityLevel", profile.activityLevel)
                    .put("fitnessGoal", profile.fitnessGoal)
                    .put("useAutoTargets", profile.useAutoTargets)
                    .put("manualCalories", profile.manualCalories)
                    .put("manualProteinG", profile.manualProteinG)
                    .put("manualCarbsG", profile.manualCarbsG)
                    .put("manualFatG", profile.manualFatG)
                    .put("manualWaterMl", profile.manualWaterMl)
                    .put("weeklyWorkoutTarget", profile.weeklyWorkoutTarget)
                    .put("unitSystem", profile.unitSystem)
            )
        val weightArr = JSONArray()
        weightLogs.forEach { w ->
            weightArr.put(
                JSONObject()
                    .put("id", w.id)
                    .put("dateEpochDay", w.dateEpochDay)
                    .put("weightKg", w.weightKg)
                    .put("notes", w.notes)
            )
        }
        root.put("weightLogs", weightArr)

        val hydrationArr = JSONArray()
        hydrationLogs.forEach { h ->
            hydrationArr.put(
                JSONObject()
                    .put("dateEpochDay", h.dateEpochDay)
                    .put("amountMl", h.amountMl)
            )
        }
        root.put("hydrationLogs", hydrationArr)

        val mealsArr = JSONArray()
        meals.forEach { m ->
            mealsArr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("dateEpochDay", m.dateEpochDay)
                    .put("mealType", m.mealType)
                    .put("timestampMillis", m.timestampMillis)
                    .put("title", m.title)
                    .put("calories", m.calories)
                    .put("proteinG", m.proteinG)
                    .put("carbsG", m.carbsG)
                    .put("fatG", m.fatG)
                    .put("itemsJson", m.itemsJson)
                    .put("analysisSource", m.analysisSource)
                    .put("notes", m.notes)
                    .put("isFavorite", m.isFavorite)
            )
        }
        root.put("meals", mealsArr)
        return root.toString(2)
    }

    suspend fun restoreBackupJsonString(rawJson: String): Result<String> {
        return runCatching {
            val root = JSONObject(rawJson)
            root.optJSONObject("preferences")?.let { preferences.restorePreferencesJson(it) }
            root.optJSONObject("profile")?.let { p ->
                userProfileDao.upsertProfile(
                    UserProfileEntity(
                        id = 1,
                        sex = p.optString("sex", "MALE"),
                        age = p.optInt("age", 26),
                        heightCm = p.optDouble("heightCm", 175.0),
                        currentWeightKg = p.optDouble("currentWeightKg", 75.0),
                        goalWeightKg = p.optDouble("goalWeightKg", 72.0),
                        activityLevel = p.optString("activityLevel", "MODERATE"),
                        fitnessGoal = p.optString("fitnessGoal", "LOSE_FAT"),
                        useAutoTargets = p.optBoolean("useAutoTargets", true),
                        manualCalories = p.optInt("manualCalories", 2200),
                        manualProteinG = p.optInt("manualProteinG", 150),
                        manualCarbsG = p.optInt("manualCarbsG", 220),
                        manualFatG = p.optInt("manualFatG", 70),
                        manualWaterMl = p.optInt("manualWaterMl", 2600),
                        weeklyWorkoutTarget = p.optInt("weeklyWorkoutTarget", 4),
                        unitSystem = p.optString("unitSystem", "METRIC")
                    )
                )
            }
            var weightCount = 0
            root.optJSONArray("weightLogs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    weightLogDao.insertWeightLog(
                        WeightLogEntity(
                            id = o.optLong("id", 0L),
                            dateEpochDay = o.optLong("dateEpochDay", 0L),
                            weightKg = o.optDouble("weightKg", 70.0),
                            notes = o.optString("notes", "")
                        )
                    )
                    weightCount++
                }
            }
            root.optJSONArray("hydrationLogs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    hydrationDao.upsertHydration(
                        HydrationLogEntity(
                            dateEpochDay = o.optLong("dateEpochDay", 0L),
                            amountMl = o.optInt("amountMl", 0)
                        )
                    )
                }
            }
            var mealCount = 0
            root.optJSONArray("meals")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    mealLogDao.upsertMeal(
                        MealLogEntity(
                            id = o.optLong("id", 0L),
                            dateEpochDay = o.optLong("dateEpochDay", 0L),
                            mealType = o.optString("mealType", "LUNCH"),
                            timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                            title = o.optString("title", "Meal"),
                            photoPath = null,
                            calories = o.optInt("calories", 0),
                            proteinG = o.optDouble("proteinG", 0.0),
                            carbsG = o.optDouble("carbsG", 0.0),
                            fatG = o.optDouble("fatG", 0.0),
                            itemsJson = o.optString("itemsJson", "[]"),
                            analysisSource = o.optString("analysisSource", "MANUAL"),
                            notes = o.optString("notes", ""),
                            isFavorite = o.optBoolean("isFavorite", false)
                        )
                    )
                    mealCount++
                }
            }
            "Restored profile, $weightCount weigh-ins, and $mealCount meals"
        }
    }

    suspend fun generateWorkoutCoachInsight(
        sessions: List<WorkoutSessionWithSets>,
        todaysScheduledDay: WorkoutDayWithExercises?,
        activePlan: WorkoutPlanWithDays?,
        profile: UserProfileEntity,
        todaySteps: Int,
        stepCalories: Int,
        unitSystem: UnitSystem
    ): WorkoutCoachInsight {
        return workoutCoachAnalyzer.generateInsight(
            apiKey = preferences.deepseekApiKey.value,
            preferredModel = preferences.deepseekModel.value,
            sessions = sessions,
            todaysScheduledDay = todaysScheduledDay,
            activePlan = activePlan,
            profile = profile,
            todaySteps = todaySteps,
            stepCalories = stepCalories,
            unitSystem = unitSystem
        )
    }
}
