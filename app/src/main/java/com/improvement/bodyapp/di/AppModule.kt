package com.improvement.bodyapp.di

import android.content.Context
import com.improvement.bodyapp.core.datastore.AndroidBackupFileGateway
import com.improvement.bodyapp.core.datastore.BackupFileGateway
import com.improvement.bodyapp.data.local.ActiveWorkoutDraftDao
import com.improvement.bodyapp.data.local.BodyDatabase
import com.improvement.bodyapp.data.local.BodyMeasurementDao
import com.improvement.bodyapp.data.local.DailyStepsDao
import com.improvement.bodyapp.data.local.GroceryChecklistDao
import com.improvement.bodyapp.data.local.HydrationDao
import com.improvement.bodyapp.data.local.MealLogDao
import com.improvement.bodyapp.data.local.ProgressPhotoDao
import com.improvement.bodyapp.data.local.RecoveryCheckInDao
import com.improvement.bodyapp.data.local.UserProfileDao
import com.improvement.bodyapp.data.local.WeightLogDao
import com.improvement.bodyapp.data.local.WorkoutPlanDao
import com.improvement.bodyapp.data.local.WorkoutSessionDao
import com.improvement.bodyapp.data.media.MealPhotoStorage
import com.improvement.bodyapp.feature.food.data.NutritionRepository
import com.improvement.bodyapp.feature.food.data.NutritionRepositoryImpl
import com.improvement.bodyapp.feature.progress.data.ActivityRepository
import com.improvement.bodyapp.feature.progress.data.ActivityRepositoryImpl
import com.improvement.bodyapp.feature.progress.data.PhysiqueRepository
import com.improvement.bodyapp.feature.progress.data.PhysiqueRepositoryImpl
import com.improvement.bodyapp.feature.settings.data.SettingsRepository
import com.improvement.bodyapp.feature.settings.data.SettingsRepositoryImpl
import com.improvement.bodyapp.feature.workouts.data.WorkoutRepository
import com.improvement.bodyapp.feature.workouts.data.WorkoutRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppProvideModule {

    @Provides
    @Singleton
    fun provideBodyDatabase(@ApplicationContext context: Context): BodyDatabase =
        BodyDatabase.getInstance(context)

    @Provides
    fun provideWorkoutPlanDao(db: BodyDatabase): WorkoutPlanDao = db.workoutPlanDao()

    @Provides
    fun provideWorkoutSessionDao(db: BodyDatabase): WorkoutSessionDao = db.workoutSessionDao()

    @Provides
    fun provideMealLogDao(db: BodyDatabase): MealLogDao = db.mealLogDao()

    @Provides
    fun provideUserProfileDao(db: BodyDatabase): UserProfileDao = db.userProfileDao()

    @Provides
    fun provideWeightLogDao(db: BodyDatabase): WeightLogDao = db.weightLogDao()

    @Provides
    fun provideHydrationDao(db: BodyDatabase): HydrationDao = db.hydrationDao()

    @Provides
    fun provideDailyStepsDao(db: BodyDatabase): DailyStepsDao = db.dailyStepsDao()

    @Provides
    fun provideBodyMeasurementDao(db: BodyDatabase): BodyMeasurementDao = db.bodyMeasurementDao()

    @Provides
    fun provideProgressPhotoDao(db: BodyDatabase): ProgressPhotoDao = db.progressPhotoDao()

    @Provides
    fun provideRecoveryCheckInDao(db: BodyDatabase): RecoveryCheckInDao = db.recoveryCheckInDao()

    @Provides
    fun provideActiveWorkoutDraftDao(db: BodyDatabase): ActiveWorkoutDraftDao = db.activeWorkoutDraftDao()

    @Provides
    fun provideGroceryChecklistDao(db: BodyDatabase): GroceryChecklistDao = db.groceryChecklistDao()

    @Provides
    @Singleton
    fun provideMealPhotoStorage(@ApplicationContext context: Context): MealPhotoStorage =
        MealPhotoStorage(context)

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
        explicitNulls = false
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AppBindModule {

    @Binds
    @Singleton
    abstract fun bindBackupFileGateway(impl: AndroidBackupFileGateway): BackupFileGateway

    @Binds
    @Singleton
    abstract fun bindWorkoutRepository(impl: WorkoutRepositoryImpl): WorkoutRepository

    @Binds
    @Singleton
    abstract fun bindNutritionRepository(impl: NutritionRepositoryImpl): NutritionRepository

    @Binds
    @Singleton
    abstract fun bindActivityRepository(impl: ActivityRepositoryImpl): ActivityRepository

    @Binds
    @Singleton
    abstract fun bindPhysiqueRepository(impl: PhysiqueRepositoryImpl): PhysiqueRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
}
