package com.improvement.bodyapp.feature.progress.data

import android.net.Uri
import com.improvement.bodyapp.core.datastore.AppSettingsDataStore
import com.improvement.bodyapp.core.model.BodyMeasurementModel
import com.improvement.bodyapp.core.model.ProgressPhotoModel
import com.improvement.bodyapp.core.model.RecoveryCheckInModel
import com.improvement.bodyapp.core.model.UserProfileModel
import com.improvement.bodyapp.core.model.WeightLogModel
import com.improvement.bodyapp.data.local.BodyMeasurementDao
import com.improvement.bodyapp.data.local.ProgressPhotoDao
import com.improvement.bodyapp.data.local.RecoveryCheckInDao
import com.improvement.bodyapp.data.local.UserProfileDao
import com.improvement.bodyapp.data.local.UserProfileEntity
import com.improvement.bodyapp.data.local.WeightLogDao
import com.improvement.bodyapp.data.local.WeightLogEntity
import com.improvement.bodyapp.data.local.toEntity
import com.improvement.bodyapp.data.local.toModel
import com.improvement.bodyapp.data.media.MealPhotoStorage
import com.improvement.bodyapp.domain.ProgressPhotoPose
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface PhysiqueRepository {
    fun observeProfile(): Flow<UserProfileModel>
    fun observeWeightLogsForActiveProfile(): Flow<List<WeightLogModel>>
    fun observeWeightLogEntitiesForActiveProfile(): Flow<List<WeightLogEntity>>
    fun observeMeasurementsForActiveProfile(): Flow<List<BodyMeasurementModel>>
    fun observeProgressPhotosForActiveProfile(): Flow<List<ProgressPhotoModel>>
    fun observeRecoveryByDayForActiveProfile(): Flow<Map<Long, RecoveryCheckInModel>>

    suspend fun updateProfile(profile: UserProfileModel)
    suspend fun logBodyWeight(epochDay: Long, weightKg: Double, notes: String = "")
    suspend fun deleteWeightLog(id: Long)
    suspend fun saveMeasurement(entry: BodyMeasurementModel)
    suspend fun deleteMeasurement(id: String)
    suspend fun addProgressPhoto(
        uri: Uri,
        epochDay: Long,
        pose: ProgressPhotoPose,
        weightKg: Double
    ): ProgressPhotoModel?
    suspend fun deleteProgressPhoto(id: String)
    suspend fun saveRecoveryCheckIn(checkIn: RecoveryCheckInModel)
}

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class PhysiqueRepositoryImpl @Inject constructor(
    private val userProfileDao: UserProfileDao,
    private val weightLogDao: WeightLogDao,
    private val measurementDao: BodyMeasurementDao,
    private val progressPhotoDao: ProgressPhotoDao,
    private val recoveryCheckInDao: RecoveryCheckInDao,
    private val settingsDataStore: AppSettingsDataStore,
    private val photoStorage: MealPhotoStorage
) : PhysiqueRepository {

    override fun observeProfile(): Flow<UserProfileModel> =
        userProfileDao.observeProfile().map { (it ?: UserProfileEntity(id = 1)).toModel() }

    override fun observeWeightLogsForActiveProfile(): Flow<List<WeightLogModel>> =
        settingsDataStore.activeProfileIdFlow.flatMapLatest { profileId ->
            weightLogDao.observeWeightLogsByProfile(profileId).map { list -> list.map { it.toModel() } }
        }

    override fun observeWeightLogEntitiesForActiveProfile(): Flow<List<WeightLogEntity>> =
        settingsDataStore.activeProfileIdFlow.flatMapLatest { profileId ->
            weightLogDao.observeWeightLogsByProfile(profileId)
        }

    override fun observeMeasurementsForActiveProfile(): Flow<List<BodyMeasurementModel>> =
        settingsDataStore.activeProfileIdFlow.flatMapLatest { profileId ->
            measurementDao.observeMeasurementsByProfile(profileId).map { list -> list.map { it.toModel() } }
        }

    override fun observeProgressPhotosForActiveProfile(): Flow<List<ProgressPhotoModel>> =
        settingsDataStore.activeProfileIdFlow.flatMapLatest { profileId ->
            progressPhotoDao.observePhotosByProfile(profileId).map { list -> list.map { it.toModel() } }
        }

    override fun observeRecoveryByDayForActiveProfile(): Flow<Map<Long, RecoveryCheckInModel>> =
        settingsDataStore.activeProfileIdFlow.flatMapLatest { profileId ->
            recoveryCheckInDao.observeRecoveryByProfile(profileId).map { list ->
                list.associate { it.dateEpochDay to it.toModel() }
            }
        }

    override suspend fun updateProfile(profile: UserProfileModel) = withContext(Dispatchers.IO) {
        userProfileDao.upsertProfile(profile.copy(id = 1).toEntity())
    }

    override suspend fun logBodyWeight(epochDay: Long, weightKg: Double, notes: String) =
        withContext(Dispatchers.IO) {
            val profileId = settingsDataStore.activeProfileIdFlow.first()
            weightLogDao.insertWeightLog(
                WeightLogEntity(
                    dateEpochDay = epochDay,
                    weightKg = weightKg,
                    notes = notes.trim(),
                    profileId = profileId
                )
            )
            val profile = userProfileDao.getProfileOnce() ?: UserProfileEntity(id = 1)
            userProfileDao.upsertProfile(profile.copy(id = 1, currentWeightKg = weightKg))
        }

    override suspend fun deleteWeightLog(id: Long) = withContext(Dispatchers.IO) {
        weightLogDao.deleteWeightLog(id)
    }

    override suspend fun saveMeasurement(entry: BodyMeasurementModel) = withContext(Dispatchers.IO) {
        val profileId = settingsDataStore.activeProfileIdFlow.first()
        measurementDao.upsertMeasurement(entry.copy(profileId = profileId).toEntity())
    }

    override suspend fun deleteMeasurement(id: String) = withContext(Dispatchers.IO) {
        measurementDao.deleteMeasurement(id)
    }

    override suspend fun addProgressPhoto(
        uri: Uri,
        epochDay: Long,
        pose: ProgressPhotoPose,
        weightKg: Double
    ): ProgressPhotoModel? = withContext(Dispatchers.IO) {
        val persistedPath = photoStorage.persistProgressPhoto(uri) ?: return@withContext null
        val profileId = settingsDataStore.activeProfileIdFlow.first()
        val model = ProgressPhotoModel(
            id = "photo_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
            profileId = profileId,
            dateEpochDay = epochDay,
            pose = pose,
            photoPath = persistedPath,
            weightKg = weightKg
        )
        progressPhotoDao.upsertPhoto(model.toEntity())
        model
    }

    override suspend fun deleteProgressPhoto(id: String) {
        withContext(Dispatchers.IO) {
            val existing = progressPhotoDao.getPhotoById(id)
            progressPhotoDao.deletePhoto(id)
            photoStorage.deletePhotoIfExists(existing?.photoPath)
        }
    }

    override suspend fun saveRecoveryCheckIn(checkIn: RecoveryCheckInModel) = withContext(Dispatchers.IO) {
        val profileId = settingsDataStore.activeProfileIdFlow.first()
        recoveryCheckInDao.upsertRecovery(checkIn.copy(profileId = profileId).toEntity())
    }
}
