package com.improvement.bodyapp.feature.progress.data

import com.improvement.bodyapp.core.datastore.AppSettingsDataStore
import com.improvement.bodyapp.core.model.DailyStepsModel
import com.improvement.bodyapp.data.local.DailyStepsDao
import com.improvement.bodyapp.data.local.DailyStepsEntity
import com.improvement.bodyapp.data.local.toModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface ActivityRepository {
    fun observeDailyStepsForActiveProfile(): Flow<List<DailyStepsModel>>
    fun observeDailyStepsMapForActiveProfile(): Flow<Map<Long, Int>>

    suspend fun recordHardwareStepTotal(epochDay: Long, sensorTotal: Int)
    suspend fun addManualSteps(epochDay: Long, delta: Int)
    suspend fun setStepsForDay(epochDay: Long, exactSteps: Int)
}

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class ActivityRepositoryImpl @Inject constructor(
    private val dailyStepsDao: DailyStepsDao,
    private val settingsDataStore: AppSettingsDataStore
) : ActivityRepository {

    private val mutex = Mutex()

    override fun observeDailyStepsForActiveProfile(): Flow<List<DailyStepsModel>> =
        settingsDataStore.activeProfileIdFlow.flatMapLatest { profileId ->
            dailyStepsDao.observeStepsByProfile(profileId).map { list -> list.map { it.toModel() } }
        }

    override fun observeDailyStepsMapForActiveProfile(): Flow<Map<Long, Int>> =
        observeDailyStepsForActiveProfile().map { list ->
            list.associate { it.dateEpochDay to it.steps }
        }

    override suspend fun recordHardwareStepTotal(epochDay: Long, sensorTotal: Int) =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val safeTotal = sensorTotal.coerceAtLeast(0)
                val settings = settingsDataStore.getSnapshotOnce()
                val profileId = settings.activeProfileSlotId
                val (savedDay, savedBaseline, savedManualOffset) = settingsDataStore.readStepSensorState()
                val currentStored = dailyStepsDao.getStepsForDay(epochDay, profileId)?.steps ?: 0

                var baseline = savedBaseline
                var manualOffset = if (savedDay == epochDay) savedManualOffset else 0

                if (savedDay != epochDay || baseline < 0 || safeTotal < baseline) {
                    if (currentStored > 0 && (savedDay != epochDay || safeTotal < baseline)) {
                        manualOffset = currentStored
                    }
                    baseline = safeTotal
                }

                val combined = ((safeTotal - baseline).coerceAtLeast(0) + manualOffset).coerceAtLeast(0)
                settingsDataStore.writeStepSensorState(
                    sensorDay = epochDay,
                    baseline = baseline,
                    manualOffset = manualOffset
                )
                dailyStepsDao.upsertSteps(
                    DailyStepsEntity(
                        dateEpochDay = epochDay,
                        profileId = profileId,
                        steps = combined,
                        goalSteps = settings.stepGoal,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }

    override suspend fun addManualSteps(epochDay: Long, delta: Int) = withContext(Dispatchers.IO) {
        val profileId = settingsDataStore.activeProfileIdFlow.first()
        val current = dailyStepsDao.getStepsForDay(epochDay, profileId)?.steps ?: 0
        setStepsForDay(epochDay, (current + delta).coerceAtLeast(0))
    }

    override suspend fun setStepsForDay(epochDay: Long, exactSteps: Int) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val safeExact = exactSteps.coerceIn(0, 200_000)
            val settings = settingsDataStore.getSnapshotOnce()
            val profileId = settings.activeProfileSlotId
            val (savedDay, baseline, prevOffset) = settingsDataStore.readStepSensorState()
            val currentStored = dailyStepsDao.getStepsForDay(epochDay, profileId)?.steps ?: 0

            val sensorDeltaToday = if (savedDay == epochDay && baseline >= 0) {
                (currentStored - prevOffset).coerceAtLeast(0)
            } else {
                0
            }
            val newOffset = safeExact - sensorDeltaToday
            settingsDataStore.writeStepSensorState(
                sensorDay = epochDay,
                baseline = baseline,
                manualOffset = newOffset
            )
            dailyStepsDao.upsertSteps(
                DailyStepsEntity(
                    dateEpochDay = epochDay,
                    profileId = profileId,
                    steps = safeExact,
                    goalSteps = settings.stepGoal,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }
}
