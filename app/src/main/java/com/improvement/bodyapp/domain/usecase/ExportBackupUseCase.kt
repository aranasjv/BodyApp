package com.improvement.bodyapp.domain.usecase

import com.improvement.bodyapp.core.datastore.AppSettingsDataStore
import com.improvement.bodyapp.core.datastore.BackupFileGateway
import com.improvement.bodyapp.core.model.BackupPayload
import com.improvement.bodyapp.core.model.BackupSettingsPayload
import com.improvement.bodyapp.core.model.UserProfileModel
import com.improvement.bodyapp.data.local.BodyDatabase
import com.improvement.bodyapp.data.local.toModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExportBackupUseCase @Inject constructor(
    private val db: BodyDatabase,
    private val settingsDataStore: AppSettingsDataStore,
    private val fileGateway: BackupFileGateway,
    private val json: Json
) {
    suspend fun buildBackupJson(): String = withContext(Dispatchers.IO) {
        val settings = settingsDataStore.getSnapshotOnce()
        val profile = db.userProfileDao().getProfileOnce()?.toModel() ?: UserProfileModel()
        val plans = db.workoutPlanDao().getAllPlansWithDaysOnce().map { it.toModel() }
        val sessions = db.workoutSessionDao().getAllSessionsWithSetsOnce().map { it.toModel() }
        val meals = db.mealLogDao().getAllMealsOnce().map { it.toModel() }
        val weights = db.weightLogDao().getAllWeightLogsOnce().map { it.toModel() }
        val hydration = db.hydrationDao().getAllHydrationOnce().map { it.toModel() }
        val steps = db.dailyStepsDao().getAllStepsOnce().map { it.toModel() }
        val measurements = db.bodyMeasurementDao().getAllMeasurementsOnce().map { it.toModel() }
        val progressPhotos = db.progressPhotoDao().getAllPhotosOnce().map { it.toModel() }
        val recovery = db.recoveryCheckInDao().getAllRecoveryOnce().map { it.toModel() }

        val payload = BackupPayload(
            version = 2,
            exportedAtMillis = System.currentTimeMillis(),
            settings = BackupSettingsPayload(
                themeMode = settings.themeMode.name,
                stepGoal = settings.stepGoal,
                activeProfileSlotId = settings.activeProfileSlotId,
                aiProvider = settings.aiProvider.name,
                geminiModel = settings.geminiModel,
                deepseekModel = settings.deepseekModel,
                eveningStepNudge = settings.nudgeSettings.eveningStepNudge,
                dinnerProteinAlert = settings.nudgeSettings.dinnerProteinAlert,
                hydrationPaceCheck = settings.nudgeSettings.hydrationPaceCheck
            ),
            profile = profile,
            workoutPlans = plans,
            workoutSessions = sessions,
            meals = meals,
            weightLogs = weights,
            hydrationLogs = hydration,
            dailySteps = steps,
            measurements = measurements,
            progressPhotos = progressPhotos,
            recoveryCheckIns = recovery
        )
        json.encodeToString(payload)
    }

    suspend operator fun invoke(destinationUriString: String): Result<String> {
        return runCatching {
            val content = buildBackupJson()
            fileGateway.writeUtf8(destinationUriString, content).getOrThrow()
            "Full local JSON backup exported"
        }
    }
}
