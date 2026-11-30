package com.improvement.bodyapp.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "workout_plans")
data class WorkoutPlanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val splitType: String,
    val description: String,
    val isPreset: Boolean,
    val isActive: Boolean
)

@Entity(
    tableName = "workout_days",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("planId")]
)
data class WorkoutDayEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val planId: Long,
    val title: String,
    val dayOfWeek: Int,
    val sortOrder: Int
)

@Entity(
    tableName = "exercise_templates",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutDayEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutDayId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workoutDayId")]
)
data class ExerciseTemplateEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val workoutDayId: Long,
    val name: String,
    val muscleGroup: String,
    val targetSets: Int,
    val targetReps: String,
    val restSeconds: Int,
    val notes: String = "",
    val sortOrder: Int = 0
)

@Entity(
    tableName = "workout_sessions",
    indices = [Index("dateEpochDay")]
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val dateEpochDay: Long,
    val workoutDayId: Long?,
    val title: String,
    val startedAtMillis: Long,
    val completedAtMillis: Long,
    val totalVolumeKg: Double,
    val prCount: Int = 0,
    val notes: String = ""
)

@Entity(
    tableName = "logged_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("exerciseName")]
)
data class LoggedSetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sessionId: Long,
    val exerciseName: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val isCompleted: Boolean,
    val isPr: Boolean = false
)

@Entity(
    tableName = "meal_logs",
    indices = [Index("dateEpochDay"), Index("isFavorite")]
)
data class MealLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val dateEpochDay: Long,
    val mealType: String,
    val timestampMillis: Long,
    val title: String,
    val photoPath: String?,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val itemsJson: String = "[]",
    val analysisSource: String,
    val notes: String = "",
    val isFavorite: Boolean = false
)

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey
    val id: Int = 1,
    val sex: String = "MALE",
    val age: Int = 26,
    val heightCm: Double = 175.0,
    val currentWeightKg: Double = 75.0,
    val goalWeightKg: Double = 72.0,
    val activityLevel: String = "MODERATE",
    val fitnessGoal: String = "LOSE_FAT",
    val useAutoTargets: Boolean = true,
    val manualCalories: Int = 2200,
    val manualProteinG: Int = 150,
    val manualCarbsG: Int = 220,
    val manualFatG: Int = 70,
    val manualWaterMl: Int = 2600,
    val weeklyWorkoutTarget: Int = 4,
    val unitSystem: String = "METRIC"
)

@Entity(
    tableName = "weight_logs",
    indices = [Index("dateEpochDay")]
)
data class WeightLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val dateEpochDay: Long,
    val weightKg: Double,
    val notes: String = ""
)

@Entity(tableName = "hydration_logs")
data class HydrationLogEntity(
    @PrimaryKey
    val dateEpochDay: Long,
    val amountMl: Int
)
