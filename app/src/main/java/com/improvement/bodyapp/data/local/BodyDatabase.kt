package com.improvement.bodyapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WorkoutPlanEntity::class,
        WorkoutDayEntity::class,
        ExerciseTemplateEntity::class,
        WorkoutSessionEntity::class,
        LoggedSetEntity::class,
        MealLogEntity::class,
        UserProfileEntity::class,
        WeightLogEntity::class,
        HydrationLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BodyDatabase : RoomDatabase() {
    abstract fun workoutPlanDao(): WorkoutPlanDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun mealLogDao(): MealLogDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun weightLogDao(): WeightLogDao
    abstract fun hydrationDao(): HydrationDao

    companion object {
        @Volatile
        private var instance: BodyDatabase? = null

        fun getInstance(context: Context): BodyDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BodyDatabase::class.java,
                    "bodyapp.db"
                ).build().also { instance = it }
            }
        }
    }
}
