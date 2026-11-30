package com.improvement.bodyapp

import android.app.Application
import com.improvement.bodyapp.data.BodyRepository
import com.improvement.bodyapp.data.ai.FoodPhotoAnalyzer
import com.improvement.bodyapp.data.ai.WorkoutCoachAnalyzer
import com.improvement.bodyapp.data.local.BodyDatabase
import com.improvement.bodyapp.data.media.MealPhotoStorage
import com.improvement.bodyapp.data.prefs.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BodyAppApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: BodyDatabase by lazy { BodyDatabase.getInstance(this) }
    val photoStorage: MealPhotoStorage by lazy { MealPhotoStorage(this) }
    val foodAnalyzer: FoodPhotoAnalyzer by lazy { FoodPhotoAnalyzer(photoStorage) }
    val workoutCoachAnalyzer: WorkoutCoachAnalyzer by lazy { WorkoutCoachAnalyzer() }
    val preferences: AppPreferences by lazy { AppPreferences(this) }
    val repository: BodyRepository by lazy {
        BodyRepository(
            db = database,
            photoStorage = photoStorage,
            foodAnalyzer = foodAnalyzer,
            workoutCoachAnalyzer = workoutCoachAnalyzer,
            preferences = preferences
        )
    }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            repository.ensureSeeded()
        }
    }
}
