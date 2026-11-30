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
import com.improvement.bodyapp.domain.ExerciseHistoryHint
import com.improvement.bodyapp.domain.FoodAnalysisResult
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
