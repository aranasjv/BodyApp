package com.improvement.bodyapp.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class DayWithExercisesRelation(
    @Embedded val day: WorkoutDayEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "workoutDayId"
    )
    val exercises: List<ExerciseTemplateEntity>
)

data class PlanWithDaysRelation(
    @Embedded val plan: WorkoutPlanEntity,
    @Relation(
        entity = WorkoutDayEntity::class,
        parentColumn = "id",
        entityColumn = "planId"
    )
    val days: List<DayWithExercisesRelation>
)

data class SessionWithSetsRelation(
    @Embedded val session: WorkoutSessionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "sessionId"
    )
    val sets: List<LoggedSetEntity>
)

data class CompletedSetHistoryRow(
    val exerciseName: String,
    val weightKg: Double,
    val reps: Int,
    val completedAtMillis: Long
)

@Dao
interface WorkoutPlanDao {
    @Transaction
    @Query("SELECT * FROM workout_plans ORDER BY isPreset DESC, id ASC")
    fun observePlansWithDays(): Flow<List<PlanWithDaysRelation>>

    @Transaction
    @Query("SELECT * FROM workout_plans ORDER BY isPreset DESC, id ASC")
    suspend fun getAllPlansWithDaysOnce(): List<PlanWithDaysRelation>

    @Query("SELECT COUNT(*) FROM workout_plans")
    suspend fun countPlans(): Int

    @Query("SELECT COUNT(*) FROM workout_plans WHERE name = :name")
    suspend fun countPlansByName(name: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: WorkoutPlanEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDay(day: WorkoutDayEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: ExerciseTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<ExerciseTemplateEntity>)

    @Update
    suspend fun updateExercise(exercise: ExerciseTemplateEntity)

    @Query("UPDATE workout_plans SET isActive = (id = :planId)")
    suspend fun setActivePlan(planId: Long)

    @Query("DELETE FROM workout_plans WHERE id = :planId")
    suspend fun deletePlan(planId: Long)

    @Query("DELETE FROM workout_plans")
    suspend fun clearAllPlans()

    @Query("DELETE FROM workout_days WHERE id = :dayId")
    suspend fun deleteDay(dayId: Long)

    @Query("DELETE FROM exercise_templates WHERE id = :exerciseId")
    suspend fun deleteExercise(exerciseId: Long)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM workout_days WHERE planId = :planId")
    suspend fun nextDaySortOrder(planId: Long): Int

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM exercise_templates WHERE workoutDayId = :dayId")
    suspend fun nextExerciseSortOrder(dayId: Long): Int
}

@Dao
interface WorkoutSessionDao {
    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY dateEpochDay DESC, completedAtMillis DESC")
    fun observeAllSessionsWithSets(): Flow<List<SessionWithSetsRelation>>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE profileId = :profileId ORDER BY dateEpochDay DESC, completedAtMillis DESC")
    fun observeSessionsByProfile(profileId: String): Flow<List<SessionWithSetsRelation>>

    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY dateEpochDay DESC, completedAtMillis DESC")
    suspend fun getAllSessionsWithSetsOnce(): List<SessionWithSetsRelation>

    @Query(
        """
        SELECT ls.exerciseName AS exerciseName,
               ls.weightKg AS weightKg,
               ls.reps AS reps,
               ws.completedAtMillis AS completedAtMillis
        FROM logged_sets ls
        INNER JOIN workout_sessions ws ON ls.sessionId = ws.id
        WHERE ls.isCompleted = 1 AND ls.weightKg > 0 AND ls.reps > 0
        ORDER BY ws.completedAtMillis DESC, ls.id DESC
        """
    )
    suspend fun getCompletedSetHistory(): List<CompletedSetHistoryRow>

    @Query(
        """
        SELECT ls.exerciseName AS exerciseName,
               ls.weightKg AS weightKg,
               ls.reps AS reps,
               ws.completedAtMillis AS completedAtMillis
        FROM logged_sets ls
        INNER JOIN workout_sessions ws ON ls.sessionId = ws.id
        WHERE ws.profileId = :profileId AND ls.isCompleted = 1 AND ls.weightKg > 0 AND ls.reps > 0
        ORDER BY ws.completedAtMillis DESC, ls.id DESC
        """
    )
    suspend fun getCompletedSetHistoryForProfile(profileId: String): List<CompletedSetHistoryRow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<LoggedSetEntity>)

    @Transaction
    suspend fun insertSessionWithSets(
        session: WorkoutSessionEntity,
        sets: List<LoggedSetEntity>
    ): Long {
        val sessionId = insertSession(session)
        if (sets.isNotEmpty()) {
            insertSets(sets.map { it.copy(sessionId = sessionId) })
        }
        return sessionId
    }

    @Query("DELETE FROM workout_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    @Query("DELETE FROM workout_sessions")
    suspend fun clearAllSessions()
}

@Dao
interface MealLogDao {
    @Query("SELECT * FROM meal_logs ORDER BY dateEpochDay DESC, timestampMillis DESC")
    fun observeAllMeals(): Flow<List<MealLogEntity>>

    @Query("SELECT * FROM meal_logs WHERE profileId = :profileId ORDER BY dateEpochDay DESC, timestampMillis DESC")
    fun observeMealsByProfile(profileId: String): Flow<List<MealLogEntity>>

    @Query("SELECT * FROM meal_logs WHERE isFavorite = 1 ORDER BY timestampMillis DESC")
    fun observeFavoriteMeals(): Flow<List<MealLogEntity>>

    @Query("SELECT * FROM meal_logs WHERE profileId = :profileId AND isFavorite = 1 ORDER BY timestampMillis DESC")
    fun observeFavoriteMealsByProfile(profileId: String): Flow<List<MealLogEntity>>

    @Query("SELECT * FROM meal_logs ORDER BY dateEpochDay DESC, timestampMillis DESC")
    suspend fun getAllMealsOnce(): List<MealLogEntity>

    @Query("SELECT * FROM meal_logs WHERE id = :mealId")
    suspend fun getMealById(mealId: Long): MealLogEntity?

    @Query("SELECT COUNT(*) FROM meal_logs WHERE photoPath = :path")
    suspend fun countByPhotoPath(path: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeal(meal: MealLogEntity): Long

    @Query("UPDATE meal_logs SET isFavorite = :isFavorite WHERE id = :mealId")
    suspend fun setFavorite(mealId: Long, isFavorite: Boolean)

    @Query("DELETE FROM meal_logs WHERE id = :mealId")
    suspend fun deleteMeal(mealId: Long)

    @Query("DELETE FROM meal_logs")
    suspend fun clearAllMeals()
}

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)
}

@Dao
interface WeightLogDao {
    @Query("SELECT * FROM weight_logs ORDER BY dateEpochDay ASC, id ASC")
    fun observeWeightLogs(): Flow<List<WeightLogEntity>>

    @Query("SELECT * FROM weight_logs WHERE profileId = :profileId ORDER BY dateEpochDay ASC, id ASC")
    fun observeWeightLogsByProfile(profileId: String): Flow<List<WeightLogEntity>>

    @Query("SELECT * FROM weight_logs ORDER BY dateEpochDay ASC, id ASC")
    suspend fun getAllWeightLogsOnce(): List<WeightLogEntity>

    @Query("SELECT COUNT(*) FROM weight_logs")
    suspend fun countWeightLogs(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightLog(log: WeightLogEntity): Long

    @Query("DELETE FROM weight_logs WHERE id = :id")
    suspend fun deleteWeightLog(id: Long)

    @Query("DELETE FROM weight_logs")
    suspend fun clearAllWeightLogs()
}

@Dao
interface HydrationDao {
    @Query("SELECT * FROM hydration_logs ORDER BY dateEpochDay DESC")
    fun observeAllHydration(): Flow<List<HydrationLogEntity>>

    @Query("SELECT * FROM hydration_logs WHERE profileId = :profileId ORDER BY dateEpochDay DESC")
    fun observeHydrationByProfile(profileId: String): Flow<List<HydrationLogEntity>>

    @Query("SELECT * FROM hydration_logs ORDER BY dateEpochDay DESC")
    suspend fun getAllHydrationOnce(): List<HydrationLogEntity>

    @Query("SELECT * FROM hydration_logs WHERE dateEpochDay = :epochDay AND profileId = :profileId")
    suspend fun getHydrationForDay(epochDay: Long, profileId: String = "you"): HydrationLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHydration(log: HydrationLogEntity)

    @Query("DELETE FROM hydration_logs")
    suspend fun clearAllHydration()
}

@Dao
interface DailyStepsDao {
    @Query("SELECT * FROM daily_steps WHERE profileId = :profileId ORDER BY dateEpochDay DESC")
    fun observeStepsByProfile(profileId: String): Flow<List<DailyStepsEntity>>

    @Query("SELECT * FROM daily_steps ORDER BY dateEpochDay DESC")
    suspend fun getAllStepsOnce(): List<DailyStepsEntity>

    @Query("SELECT * FROM daily_steps WHERE dateEpochDay = :epochDay AND profileId = :profileId")
    suspend fun getStepsForDay(epochDay: Long, profileId: String): DailyStepsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSteps(entity: DailyStepsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<DailyStepsEntity>)

    @Query("DELETE FROM daily_steps")
    suspend fun clearAllSteps()
}

@Dao
interface BodyMeasurementDao {
    @Query("SELECT * FROM body_measurements WHERE profileId = :profileId ORDER BY dateEpochDay DESC, id DESC")
    fun observeMeasurementsByProfile(profileId: String): Flow<List<BodyMeasurementEntity>>

    @Query("SELECT * FROM body_measurements ORDER BY dateEpochDay DESC, id DESC")
    suspend fun getAllMeasurementsOnce(): List<BodyMeasurementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeasurement(entity: BodyMeasurementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<BodyMeasurementEntity>)

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteMeasurement(id: String)

    @Query("DELETE FROM body_measurements")
    suspend fun clearAllMeasurements()
}

@Dao
interface ProgressPhotoDao {
    @Query("SELECT * FROM progress_photos WHERE profileId = :profileId ORDER BY dateEpochDay ASC, id ASC")
    fun observePhotosByProfile(profileId: String): Flow<List<ProgressPhotoEntity>>

    @Query("SELECT * FROM progress_photos ORDER BY dateEpochDay ASC, id ASC")
    suspend fun getAllPhotosOnce(): List<ProgressPhotoEntity>

    @Query("SELECT * FROM progress_photos WHERE id = :id")
    suspend fun getPhotoById(id: String): ProgressPhotoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPhoto(entity: ProgressPhotoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ProgressPhotoEntity>)

    @Query("DELETE FROM progress_photos WHERE id = :id")
    suspend fun deletePhoto(id: String)

    @Query("DELETE FROM progress_photos")
    suspend fun clearAllPhotos()
}

@Dao
interface RecoveryCheckInDao {
    @Query("SELECT * FROM recovery_checkins WHERE profileId = :profileId ORDER BY dateEpochDay DESC")
    fun observeRecoveryByProfile(profileId: String): Flow<List<RecoveryCheckInEntity>>

    @Query("SELECT * FROM recovery_checkins ORDER BY dateEpochDay DESC")
    suspend fun getAllRecoveryOnce(): List<RecoveryCheckInEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecovery(entity: RecoveryCheckInEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<RecoveryCheckInEntity>)

    @Query("DELETE FROM recovery_checkins")
    suspend fun clearAllRecovery()
}

@Dao
interface ActiveWorkoutDraftDao {
    @Query("SELECT * FROM active_workout_draft WHERE profileId = :profileId")
    fun observeDraft(profileId: String): Flow<ActiveWorkoutDraftEntity?>

    @Query("SELECT * FROM active_workout_draft WHERE profileId = :profileId")
    suspend fun getDraftOnce(profileId: String): ActiveWorkoutDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(entity: ActiveWorkoutDraftEntity)

    @Query("DELETE FROM active_workout_draft WHERE profileId = :profileId")
    suspend fun clearDraft(profileId: String)
}

@Dao
interface GroceryChecklistDao {
    @Query("SELECT * FROM grocery_checklist WHERE profileId = :profileId AND isChecked = 1")
    fun observeCheckedItems(profileId: String): Flow<List<GroceryChecklistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(entity: GroceryChecklistEntity)

    @Query("DELETE FROM grocery_checklist WHERE profileId = :profileId")
    suspend fun clearForProfile(profileId: String)
}
