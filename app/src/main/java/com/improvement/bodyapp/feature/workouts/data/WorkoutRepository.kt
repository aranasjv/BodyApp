package com.improvement.bodyapp.feature.workouts.data

import com.improvement.bodyapp.core.datastore.AppSettingsDataStore
import com.improvement.bodyapp.core.model.ActiveWorkoutDraft
import com.improvement.bodyapp.core.model.ExerciseTemplateModel
import com.improvement.bodyapp.core.model.WorkoutPlanModel
import com.improvement.bodyapp.core.model.WorkoutSessionModel
import com.improvement.bodyapp.core.network.DeepSeekCoachClient
import com.improvement.bodyapp.data.local.ActiveWorkoutDraftDao
import com.improvement.bodyapp.data.local.ActiveWorkoutDraftEntity
import com.improvement.bodyapp.data.local.ExerciseTemplateEntity
import com.improvement.bodyapp.data.local.LoggedSetEntity
import com.improvement.bodyapp.data.local.UserProfileEntity
import com.improvement.bodyapp.data.local.WorkoutDayEntity
import com.improvement.bodyapp.data.local.WorkoutPlanDao
import com.improvement.bodyapp.data.local.WorkoutPlanEntity
import com.improvement.bodyapp.data.local.WorkoutSessionDao
import com.improvement.bodyapp.data.local.WorkoutSessionEntity
import com.improvement.bodyapp.data.local.toEntity
import com.improvement.bodyapp.data.local.toModel
import com.improvement.bodyapp.domain.ExerciseHistoryHint
import com.improvement.bodyapp.domain.SplitType
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutCalculator
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.domain.WorkoutPlanWithDays
import com.improvement.bodyapp.domain.WorkoutSessionWithSets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

interface WorkoutRepository {
    fun observePlans(): Flow<List<WorkoutPlanModel>>
    fun observePlansWithDays(): Flow<List<WorkoutPlanWithDays>>
    fun observeSessionsForActiveProfile(): Flow<List<WorkoutSessionModel>>
    fun observeSessionsWithSetsForActiveProfile(): Flow<List<WorkoutSessionWithSets>>
    fun observeActiveWorkoutDraft(): Flow<ActiveWorkoutDraft?>

    suspend fun setActivePlan(planId: Long)
    suspend fun createCustomPlan(name: String, splitType: SplitType, description: String): Long
    suspend fun deletePlan(planId: Long)
    suspend fun addWorkoutDay(planId: Long, title: String, dayOfWeek: Int): Long
    suspend fun deleteWorkoutDay(dayId: Long)
    suspend fun addExercise(
        dayId: Long,
        name: String,
        muscleGroup: String,
        targetSets: Int,
        targetReps: String,
        restSeconds: Int
    ): Long
    suspend fun updateExercise(exercise: ExerciseTemplateModel)
    suspend fun deleteExercise(exerciseId: Long)
    suspend fun getExerciseHistoryHints(exerciseNames: List<String>): Map<String, ExerciseHistoryHint>
    suspend fun saveWorkoutSession(session: WorkoutSessionEntity, sets: List<LoggedSetEntity>): Long
    suspend fun deleteWorkoutSession(sessionId: Long)
    suspend fun saveActiveWorkoutDraft(draft: ActiveWorkoutDraft)
    suspend fun clearActiveWorkoutDraft()
    suspend fun generateCoachInsight(
        sessions: List<WorkoutSessionWithSets>,
        todaysScheduledDay: WorkoutDayWithExercises?,
        activePlan: WorkoutPlanWithDays?,
        profile: UserProfileEntity,
        todaySteps: Int,
        stepCalories: Int,
        unitSystem: UnitSystem
    ): WorkoutCoachInsight
}

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class WorkoutRepositoryImpl @Inject constructor(
    private val workoutPlanDao: WorkoutPlanDao,
    private val workoutSessionDao: WorkoutSessionDao,
    private val draftDao: ActiveWorkoutDraftDao,
    private val settingsDataStore: AppSettingsDataStore,
    private val coachClient: DeepSeekCoachClient,
    private val json: Json
) : WorkoutRepository {

    override fun observePlans(): Flow<List<WorkoutPlanModel>> =
        workoutPlanDao.observePlansWithDays().map { list -> list.map { it.toModel() } }

    override fun observePlansWithDays(): Flow<List<WorkoutPlanWithDays>> =
        workoutPlanDao.observePlansWithDays().map { relations ->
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

    override fun observeSessionsForActiveProfile(): Flow<List<WorkoutSessionModel>> =
        settingsDataStore.activeProfileIdFlow.flatMapLatest { profileId ->
            workoutSessionDao.observeSessionsByProfile(profileId).map { list -> list.map { it.toModel() } }
        }

    override fun observeSessionsWithSetsForActiveProfile(): Flow<List<WorkoutSessionWithSets>> =
        settingsDataStore.activeProfileIdFlow.flatMapLatest { profileId ->
            workoutSessionDao.observeSessionsByProfile(profileId).map { relations ->
                relations.map { rel ->
                    WorkoutSessionWithSets(
                        session = rel.session,
                        sets = rel.sets.sortedWith(compareBy({ it.exerciseName }, { it.setNumber }))
                    )
                }
            }
        }

    override fun observeActiveWorkoutDraft(): Flow<ActiveWorkoutDraft?> =
        settingsDataStore.activeProfileIdFlow.flatMapLatest { profileId ->
            draftDao.observeDraft(profileId).map { entity ->
                entity?.payloadJson?.let { raw ->
                    runCatching { json.decodeFromString<ActiveWorkoutDraft>(raw) }.getOrNull()
                }
            }
        }

    override suspend fun setActivePlan(planId: Long) = withContext(Dispatchers.IO) {
        workoutPlanDao.setActivePlan(planId)
    }

    override suspend fun createCustomPlan(
        name: String,
        splitType: SplitType,
        description: String
    ): Long = withContext(Dispatchers.IO) {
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
        id
    }

    override suspend fun deletePlan(planId: Long) = withContext(Dispatchers.IO) {
        workoutPlanDao.deletePlan(planId)
    }

    override suspend fun addWorkoutDay(planId: Long, title: String, dayOfWeek: Int): Long =
        withContext(Dispatchers.IO) {
            val sortOrder = workoutPlanDao.nextDaySortOrder(planId)
            workoutPlanDao.insertDay(
                WorkoutDayEntity(
                    planId = planId,
                    title = title.trim(),
                    dayOfWeek = dayOfWeek.coerceIn(1, 7),
                    sortOrder = sortOrder
                )
            )
        }

    override suspend fun deleteWorkoutDay(dayId: Long) = withContext(Dispatchers.IO) {
        workoutPlanDao.deleteDay(dayId)
    }

    override suspend fun addExercise(
        dayId: Long,
        name: String,
        muscleGroup: String,
        targetSets: Int,
        targetReps: String,
        restSeconds: Int
    ): Long = withContext(Dispatchers.IO) {
        val sortOrder = workoutPlanDao.nextExerciseSortOrder(dayId)
        workoutPlanDao.insertExercise(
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

    override suspend fun updateExercise(exercise: ExerciseTemplateModel) = withContext(Dispatchers.IO) {
        workoutPlanDao.updateExercise(exercise.toEntity())
    }

    override suspend fun deleteExercise(exerciseId: Long) = withContext(Dispatchers.IO) {
        workoutPlanDao.deleteExercise(exerciseId)
    }

    override suspend fun getExerciseHistoryHints(
        exerciseNames: List<String>
    ): Map<String, ExerciseHistoryHint> = withContext(Dispatchers.IO) {
        if (exerciseNames.isEmpty()) return@withContext emptyMap()
        val profileId = settingsDataStore.activeProfileIdFlow.first()
        val rows = workoutSessionDao.getCompletedSetHistoryForProfile(profileId)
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
        result
    }

    override suspend fun saveWorkoutSession(
        session: WorkoutSessionEntity,
        sets: List<LoggedSetEntity>
    ): Long = withContext(Dispatchers.IO) {
        val profileId = settingsDataStore.activeProfileIdFlow.first()
        workoutSessionDao.insertSessionWithSets(session.copy(profileId = profileId), sets)
    }

    override suspend fun deleteWorkoutSession(sessionId: Long) = withContext(Dispatchers.IO) {
        workoutSessionDao.deleteSession(sessionId)
    }

    override suspend fun saveActiveWorkoutDraft(draft: ActiveWorkoutDraft) = withContext(Dispatchers.IO) {
        val profileId = settingsDataStore.activeProfileIdFlow.first()
        val normalized = draft.copy(profileId = profileId)
        draftDao.upsertDraft(
            ActiveWorkoutDraftEntity(
                profileId = profileId,
                payloadJson = json.encodeToString(normalized),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    override suspend fun clearActiveWorkoutDraft() = withContext(Dispatchers.IO) {
        val profileId = settingsDataStore.activeProfileIdFlow.first()
        draftDao.clearDraft(profileId)
    }

    override suspend fun generateCoachInsight(
        sessions: List<WorkoutSessionWithSets>,
        todaysScheduledDay: WorkoutDayWithExercises?,
        activePlan: WorkoutPlanWithDays?,
        profile: UserProfileEntity,
        todaySteps: Int,
        stepCalories: Int,
        unitSystem: UnitSystem
    ): WorkoutCoachInsight = coachClient.generateInsight(
        sessions = sessions,
        todaysScheduledDay = todaysScheduledDay,
        activePlan = activePlan,
        profile = profile,
        todaySteps = todaySteps,
        stepCalories = stepCalories,
        unitSystem = unitSystem
    )
}
