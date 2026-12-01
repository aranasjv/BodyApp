package com.improvement.bodyapp.data.local

import android.content.Context
import androidx.room.withTransaction
import com.improvement.bodyapp.core.datastore.AppSettingsDataStore
import com.improvement.bodyapp.core.model.DEFAULT_PROFILE_ID
import com.improvement.bodyapp.data.media.MealPhotoStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single idempotent startup initializer responsible for:
 * 1. Seeding default profile, starting weigh-in, and preset workout plans.
 * 2. One-time migration from legacy SharedPreferences (`bodyapp_prefs`) into DataStore + Room v2 tables.
 * 3. Cleaning up stale temporary camera captures in cacheDir.
 */
@Singleton
class DatabaseInitializer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: BodyDatabase,
    private val settingsDataStore: AppSettingsDataStore,
    private val photoStorage: MealPhotoStorage
) {
    private val mutex = Mutex()
    @Volatile
    private var initialized = false

    suspend fun ensureInitialized() {
        if (initialized) return
        mutex.withLock {
            if (initialized) return
            withContext(Dispatchers.IO) {
                DatabaseSeeder.seedIfEmpty(db)
                val migratedSettings = settingsDataStore.migrateLegacyPrefsIfNeeded()
                if (migratedSettings) {
                    migrateLegacyTimeSeriesToRoom()
                }
                photoStorage.cleanupStaleCameraCaptures()
                initialized = true
            }
        }
    }

    private suspend fun migrateLegacyTimeSeriesToRoom() {
        val legacy = context.applicationContext.getSharedPreferences("bodyapp_prefs", Context.MODE_PRIVATE)
        val stepGoal = legacy.getInt("step_goal", 8_000).coerceIn(1_000, 100_000)

        val stepsEntities = mutableListOf<DailyStepsEntity>()
        legacy.getString("daily_steps_json", null)?.let { raw ->
            runCatching {
                val obj = JSONObject(raw)
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val day = key.toLongOrNull() ?: continue
                    val count = obj.optInt(key, 0).coerceAtLeast(0)
                    stepsEntities.add(
                        DailyStepsEntity(
                            dateEpochDay = day,
                            profileId = DEFAULT_PROFILE_ID,
                            steps = count,
                            goalSteps = stepGoal,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                }
            }
        }

        val measurementEntities = mutableListOf<BodyMeasurementEntity>()
        legacy.getString("measurements_json", null)?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { continue }
                    measurementEntities.add(
                        BodyMeasurementEntity(
                            id = id,
                            profileId = DEFAULT_PROFILE_ID,
                            dateEpochDay = o.optLong("dateEpochDay", 0L),
                            waistCm = o.optPositiveDoubleOrNull("waistCm"),
                            chestCm = o.optPositiveDoubleOrNull("chestCm"),
                            armsCm = o.optPositiveDoubleOrNull("armsCm"),
                            thighsCm = o.optPositiveDoubleOrNull("thighsCm"),
                            hipsCm = o.optPositiveDoubleOrNull("hipsCm"),
                            neckCm = o.optPositiveDoubleOrNull("neckCm")
                        )
                    )
                }
            }
        }

        val photoEntities = mutableListOf<ProgressPhotoEntity>()
        legacy.getString("progress_photos_json", null)?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { continue }
                    val path = o.optString("photoPath").ifBlank { continue }
                    photoEntities.add(
                        ProgressPhotoEntity(
                            id = id,
                            profileId = DEFAULT_PROFILE_ID,
                            dateEpochDay = o.optLong("dateEpochDay", 0L),
                            pose = o.optString("pose", "FRONT"),
                            photoPath = path,
                            weightKg = o.optDouble("weightKg", 0.0)
                        )
                    )
                }
            }
        }

        val recoveryEntities = mutableListOf<RecoveryCheckInEntity>()
        legacy.getString("recovery_by_day_json", null)?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val day = o.optLong("dateEpochDay", Long.MIN_VALUE)
                    if (day == Long.MIN_VALUE) continue
                    recoveryEntities.add(
                        RecoveryCheckInEntity(
                            dateEpochDay = day,
                            profileId = DEFAULT_PROFILE_ID,
                            sleepHours = o.optDouble("sleepHours", 7.0).coerceIn(2.0, 14.0),
                            energyScore = o.optInt("energyScore", 4).coerceIn(1, 5),
                            sorenessLevel = o.optInt("sorenessLevel", 1).coerceIn(1, 3)
                        )
                    )
                }
            }
        }

        if (stepsEntities.isEmpty() && measurementEntities.isEmpty() && photoEntities.isEmpty() && recoveryEntities.isEmpty()) {
            return
        }

        db.withTransaction {
            if (stepsEntities.isNotEmpty()) db.dailyStepsDao().upsertAll(stepsEntities)
            if (measurementEntities.isNotEmpty()) db.bodyMeasurementDao().upsertAll(measurementEntities)
            if (photoEntities.isNotEmpty()) db.progressPhotoDao().upsertAll(photoEntities)
            if (recoveryEntities.isNotEmpty()) db.recoveryCheckInDao().upsertAll(recoveryEntities)
        }
    }

    private fun JSONObject.optPositiveDoubleOrNull(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val v = optDouble(key, Double.NaN)
        return if (v.isFinite() && v > 0.0) v else null
    }
}
