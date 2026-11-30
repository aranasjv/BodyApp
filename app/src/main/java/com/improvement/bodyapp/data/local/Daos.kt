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

    @Query("SELECT COUNT(*) FROM workout_plans")
    suspend fun countPlans(): Int

    @Query("SELECT COUNT(*) FROM workout_plans WHERE name = :name")
    suspend fun countPlansByName(name: String): Int

    @Insert
    suspend fun insertPlan(plan: WorkoutPlanEntity): Long

    @Insert
    suspend fun insertDay(day: WorkoutDayEntity): Long

    @Insert
    suspend fun insertExercise(exercise: ExerciseTemplateEntity): Long

    @Insert
    suspend fun insertExercises(exercises: List<ExerciseTemplateEntity>)

    @Update
    suspend fun updateExercise(exercise: ExerciseTemplateEntity)

    @Query("UPDATE workout_plans SET isActive = (id = :planId)")
    suspend fun setActivePlan(planId: Long)

    @Query("DELETE FROM workout_plans WHERE id = :planId")
    suspend fun deletePlan(planId: Long)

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

    @Insert
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Insert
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
}

@Dao
interface MealLogDao {
    @Query("SELECT * FROM meal_logs ORDER BY dateEpochDay DESC, timestampMillis DESC")
    fun observeAllMeals(): Flow<List<MealLogEntity>>

    @Query("SELECT * FROM meal_logs WHERE isFavorite = 1 ORDER BY timestampMillis DESC")
    fun observeFavoriteMeals(): Flow<List<MealLogEntity>>

    @Query("SELECT * FROM meal_logs WHERE id = :mealId")
    suspend fun getMealById(mealId: Long): MealLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeal(meal: MealLogEntity): Long

    @Query("UPDATE meal_logs SET isFavorite = :isFavorite WHERE id = :mealId")
    suspend fun setFavorite(mealId: Long, isFavorite: Boolean)

    @Query("DELETE FROM meal_logs WHERE id = :mealId")
    suspend fun deleteMeal(mealId: Long)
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

    @Query("SELECT COUNT(*) FROM weight_logs")
    suspend fun countWeightLogs(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightLog(log: WeightLogEntity): Long

    @Query("DELETE FROM weight_logs WHERE id = :id")
    suspend fun deleteWeightLog(id: Long)
}

@Dao
interface HydrationDao {
    @Query("SELECT * FROM hydration_logs ORDER BY dateEpochDay DESC")
    fun observeAllHydration(): Flow<List<HydrationLogEntity>>

    @Query("SELECT * FROM hydration_logs WHERE dateEpochDay = :epochDay")
    suspend fun getHydrationForDay(epochDay: Long): HydrationLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHydration(log: HydrationLogEntity)
}
