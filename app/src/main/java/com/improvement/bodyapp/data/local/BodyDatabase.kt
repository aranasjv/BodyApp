package com.improvement.bodyapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
        HydrationLogEntity::class,
        DailyStepsEntity::class,
        BodyMeasurementEntity::class,
        ProgressPhotoEntity::class,
        RecoveryCheckInEntity::class,
        ActiveWorkoutDraftEntity::class,
        GroceryChecklistEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class BodyDatabase : RoomDatabase() {
    abstract fun workoutPlanDao(): WorkoutPlanDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun mealLogDao(): MealLogDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun weightLogDao(): WeightLogDao
    abstract fun hydrationDao(): HydrationDao
    abstract fun dailyStepsDao(): DailyStepsDao
    abstract fun bodyMeasurementDao(): BodyMeasurementDao
    abstract fun progressPhotoDao(): ProgressPhotoDao
    abstract fun recoveryCheckInDao(): RecoveryCheckInDao
    abstract fun activeWorkoutDraftDao(): ActiveWorkoutDraftDao
    abstract fun groceryChecklistDao(): GroceryChecklistDao

    companion object {
        @Volatile
        private var instance: BodyDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Add profileId column + index to workout_sessions, meal_logs, weight_logs
                db.execSQL("ALTER TABLE workout_sessions ADD COLUMN profileId TEXT NOT NULL DEFAULT 'you'")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_sessions_profileId ON workout_sessions(profileId)")

                db.execSQL("ALTER TABLE meal_logs ADD COLUMN profileId TEXT NOT NULL DEFAULT 'you'")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_meal_logs_profileId ON meal_logs(profileId)")

                db.execSQL("ALTER TABLE weight_logs ADD COLUMN profileId TEXT NOT NULL DEFAULT 'you'")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_weight_logs_profileId ON weight_logs(profileId)")

                // 2. Recreate hydration_logs with composite primary key (dateEpochDay, profileId)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS hydration_logs_new (
                        dateEpochDay INTEGER NOT NULL,
                        amountMl INTEGER NOT NULL,
                        profileId TEXT NOT NULL DEFAULT 'you',
                        PRIMARY KEY(dateEpochDay, profileId)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO hydration_logs_new (dateEpochDay, amountMl, profileId)
                    SELECT dateEpochDay, amountMl, 'you' FROM hydration_logs
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE hydration_logs")
                db.execSQL("ALTER TABLE hydration_logs_new RENAME TO hydration_logs")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_hydration_logs_profileId ON hydration_logs(profileId)")

                // 3. Create new Room v2 tables
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS daily_steps (
                        dateEpochDay INTEGER NOT NULL,
                        profileId TEXT NOT NULL DEFAULT 'you',
                        steps INTEGER NOT NULL,
                        goalSteps INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL,
                        PRIMARY KEY(dateEpochDay, profileId)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_daily_steps_profileId ON daily_steps(profileId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS body_measurements (
                        id TEXT NOT NULL PRIMARY KEY,
                        profileId TEXT NOT NULL DEFAULT 'you',
                        dateEpochDay INTEGER NOT NULL,
                        waistCm REAL,
                        chestCm REAL,
                        armsCm REAL,
                        thighsCm REAL,
                        hipsCm REAL,
                        neckCm REAL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_body_measurements_profileId ON body_measurements(profileId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_body_measurements_dateEpochDay ON body_measurements(dateEpochDay)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS progress_photos (
                        id TEXT NOT NULL PRIMARY KEY,
                        profileId TEXT NOT NULL DEFAULT 'you',
                        dateEpochDay INTEGER NOT NULL,
                        pose TEXT NOT NULL,
                        photoPath TEXT NOT NULL,
                        weightKg REAL NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_progress_photos_profileId ON progress_photos(profileId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_progress_photos_dateEpochDay ON progress_photos(dateEpochDay)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS recovery_checkins (
                        dateEpochDay INTEGER NOT NULL,
                        profileId TEXT NOT NULL DEFAULT 'you',
                        sleepHours REAL NOT NULL,
                        energyScore INTEGER NOT NULL,
                        sorenessLevel INTEGER NOT NULL,
                        PRIMARY KEY(dateEpochDay, profileId)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_recovery_checkins_profileId ON recovery_checkins(profileId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS active_workout_draft (
                        profileId TEXT NOT NULL PRIMARY KEY DEFAULT 'you',
                        payloadJson TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS grocery_checklist (
                        itemKey TEXT NOT NULL,
                        profileId TEXT NOT NULL DEFAULT 'you',
                        isChecked INTEGER NOT NULL,
                        PRIMARY KEY(itemKey, profileId)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_grocery_checklist_profileId ON grocery_checklist(profileId)")
            }
        }

        fun getInstance(context: Context): BodyDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BodyDatabase::class.java,
                    "bodyapp.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
