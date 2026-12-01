package com.improvement.bodyapp.domain.usecase

import androidx.room.withTransaction
import com.improvement.bodyapp.core.datastore.AppSettingsDataStore
import com.improvement.bodyapp.core.datastore.BackupFileGateway
import com.improvement.bodyapp.core.model.AiProvider
import com.improvement.bodyapp.core.model.BackupPayload
import com.improvement.bodyapp.data.local.BodyDatabase
import com.improvement.bodyapp.data.local.ExerciseTemplateEntity
import com.improvement.bodyapp.data.local.WorkoutDayEntity
import com.improvement.bodyapp.data.local.WorkoutPlanEntity
import com.improvement.bodyapp.data.local.toEntity
import com.improvement.bodyapp.domain.PhysiqueNudgeSettings
import com.improvement.bodyapp.domain.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RestoreBackupUseCase @Inject constructor(
    private val db: BodyDatabase,
    private val settingsDataStore: AppSettingsDataStore,
    private val fileGateway: BackupFileGateway,
    private val json: Json
) {
    suspend fun restoreFromJson(rawJson: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = json.decodeFromString<BackupPayload>(rawJson)

            db.withTransaction {
                // Restore profile
                db.userProfileDao().upsertProfile(payload.profile.toEntity().copy(id = 1))

                // Restore workout plans atomically if present in backup
                if (payload.workoutPlans.isNotEmpty()) {
                    val planDao = db.workoutPlanDao()
                    planDao.clearAllPlans()
                    payload.workoutPlans.forEach { planModel ->
                        val newPlanId = planDao.insertPlan(
                            WorkoutPlanEntity(
                                id = 0L,
                                name = planModel.name,
                                splitType = planModel.splitType.name,
                                description = planModel.description,
                                isPreset = planModel.isPreset,
                                isActive = planModel.isActive
                            )
                        )
                        planModel.days.forEachIndexed { dayIdx, dayModel ->
                            val newDayId = planDao.insertDay(
                                WorkoutDayEntity(
                                    id = 0L,
                                    planId = newPlanId,
                                    title = dayModel.title,
                                    dayOfWeek = dayModel.dayOfWeek,
                                    sortOrder = dayModel.sortOrder.takeIf { it >= 0 } ?: dayIdx
                                )
                            )
                            val exercises = dayModel.exercises.mapIndexed { exIdx, ex ->
                                ExerciseTemplateEntity(
                                    id = 0L,
                                    workoutDayId = newDayId,
                                    name = ex.name,
                                    muscleGroup = ex.muscleGroup,
                                    targetSets = ex.targetSets,
                                    targetReps = ex.targetReps,
                                    restSeconds = ex.restSeconds,
                                    notes = ex.notes,
                                    sortOrder = ex.sortOrder.takeIf { it >= 0 } ?: exIdx
                                )
                            }
                            if (exercises.isNotEmpty()) {
                                planDao.insertExercises(exercises)
                            }
                        }
                    }
                }

                // Restore workout sessions & logged sets cleanly (re-assigned IDs prevent PK collisions)
                val sessionDao = db.workoutSessionDao()
                sessionDao.clearAllSessions()
                payload.workoutSessions.forEach { sessionModel ->
                    sessionDao.insertSessionWithSets(
                        session = sessionModel.toEntity().copy(id = 0L),
                        sets = sessionModel.sets.map { it.toEntity(sessionIdOverride = 0L).copy(id = 0L) }
                    )
                }

                // Restore meals
                val mealDao = db.mealLogDao()
                mealDao.clearAllMeals()
                payload.meals.forEach { meal ->
                    mealDao.upsertMeal(meal.toEntity().copy(id = 0L, photoPath = null))
                }

                // Restore weight logs
                val weightDao = db.weightLogDao()
                weightDao.clearAllWeightLogs()
                payload.weightLogs.forEach { log ->
                    weightDao.insertWeightLog(log.toEntity().copy(id = 0L))
                }

                // Restore hydration logs
                val hydrationDao = db.hydrationDao()
                hydrationDao.clearAllHydration()
                payload.hydrationLogs.forEach { log ->
                    hydrationDao.upsertHydration(log.toEntity())
                }

                // Restore v2 time-series tables
                db.dailyStepsDao().clearAllSteps()
                if (payload.dailySteps.isNotEmpty()) {
                    db.dailyStepsDao().upsertAll(payload.dailySteps.map { it.toEntity() })
                }

                db.bodyMeasurementDao().clearAllMeasurements()
                if (payload.measurements.isNotEmpty()) {
                    db.bodyMeasurementDao().upsertAll(payload.measurements.map { it.toEntity() })
                }

                db.progressPhotoDao().clearAllPhotos()
                if (payload.progressPhotos.isNotEmpty()) {
                    db.progressPhotoDao().upsertAll(payload.progressPhotos.map { it.toEntity() })
                }

                db.recoveryCheckInDao().clearAllRecovery()
                if (payload.recoveryCheckIns.isNotEmpty()) {
                    db.recoveryCheckInDao().upsertAll(payload.recoveryCheckIns.map { it.toEntity() })
                }
            }

            // Restore settings in DataStore
            val s = payload.settings
            runCatching { ThemeMode.valueOf(s.themeMode) }.getOrNull()?.let {
                settingsDataStore.setThemeMode(it)
            }
            settingsDataStore.setStepGoal(s.stepGoal)
            settingsDataStore.setActiveProfileSlotId(s.activeProfileSlotId)
            runCatching { AiProvider.valueOf(s.aiProvider) }.getOrNull()?.let {
                settingsDataStore.setAiProvider(it)
            }
            settingsDataStore.setGeminiModel(s.geminiModel)
            settingsDataStore.setDeepseekModel(s.deepseekModel)
            settingsDataStore.setNudgeSettings(
                PhysiqueNudgeSettings(
                    eveningStepNudge = s.eveningStepNudge,
                    dinnerProteinAlert = s.dinnerProteinAlert,
                    hydrationPaceCheck = s.hydrationPaceCheck
                )
            )

            "Restored ${payload.workoutPlans.size} plans, ${payload.workoutSessions.size} workouts, ${payload.meals.size} meals, and ${payload.weightLogs.size} weigh-ins"
        }
    }

    suspend operator fun invoke(sourceUriString: String): Result<String> {
        val raw = fileGateway.readUtf8(sourceUriString).getOrElse { return Result.failure(it) }
        return restoreFromJson(raw)
    }
}
