package com.improvement.bodyapp.feature.settings.data

import com.improvement.bodyapp.core.datastore.AppSettingsDataStore
import com.improvement.bodyapp.core.model.AiProvider
import com.improvement.bodyapp.core.model.AppSettingsSnapshot
import com.improvement.bodyapp.core.model.PARTNER_PROFILE_ID
import com.improvement.bodyapp.core.model.UserProfileModel
import com.improvement.bodyapp.core.network.DeepSeekCoachClient
import com.improvement.bodyapp.core.network.GeminiVisionClient
import com.improvement.bodyapp.data.local.UserProfileDao
import com.improvement.bodyapp.data.local.UserProfileEntity
import com.improvement.bodyapp.data.local.WorkoutPlanDao
import com.improvement.bodyapp.domain.PhysiqueNudgeSettings
import com.improvement.bodyapp.domain.SavedProfileSlot
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.usecase.ExportBackupUseCase
import com.improvement.bodyapp.domain.usecase.RestoreBackupUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface SettingsRepository {
    val settingsFlow: Flow<AppSettingsSnapshot>

    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setStepGoal(goal: Int)
    suspend fun setUnitSystem(unitSystem: UnitSystem)
    suspend fun setAppLockEnabled(enabled: Boolean)
    suspend fun setNudgeSettings(settings: PhysiqueNudgeSettings)
    suspend fun setAiProvider(provider: AiProvider)
    suspend fun setGeminiSettings(apiKey: String, model: String)
    suspend fun setDeepseekSettings(apiKey: String, model: String)
    suspend fun getGeminiApiKey(): String
    suspend fun getDeepseekApiKey(): String
    suspend fun testGeminiApiKey(apiKey: String, model: String): Result<String>
    suspend fun testDeepseekApiKey(apiKey: String, model: String): Result<String>
    suspend fun switchProfileSlot(
        targetSlotId: String,
        currentProfile: UserProfileModel,
        currentActivePlanName: String
    ): String
    suspend fun exportBackup(destinationUriString: String): Result<String>
    suspend fun restoreBackup(sourceUriString: String): Result<String>
}

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val settingsDataStore: AppSettingsDataStore,
    private val userProfileDao: UserProfileDao,
    private val workoutPlanDao: WorkoutPlanDao,
    private val geminiVisionClient: GeminiVisionClient,
    private val deepSeekCoachClient: DeepSeekCoachClient,
    private val exportBackupUseCase: ExportBackupUseCase,
    private val restoreBackupUseCase: RestoreBackupUseCase
) : SettingsRepository {

    override val settingsFlow: Flow<AppSettingsSnapshot> = settingsDataStore.settingsFlow

    override suspend fun setThemeMode(mode: ThemeMode) = settingsDataStore.setThemeMode(mode)

    override suspend fun setStepGoal(goal: Int) = settingsDataStore.setStepGoal(goal)

    override suspend fun setUnitSystem(unitSystem: UnitSystem) = withContext(Dispatchers.IO) {
        settingsDataStore.setUnitSystem(unitSystem)
        val profile = userProfileDao.getProfileOnce() ?: UserProfileEntity(id = 1)
        userProfileDao.upsertProfile(profile.copy(id = 1, unitSystem = unitSystem.name))
    }

    override suspend fun setAppLockEnabled(enabled: Boolean) = settingsDataStore.setAppLockEnabled(enabled)

    override suspend fun setNudgeSettings(settings: PhysiqueNudgeSettings) =
        settingsDataStore.setNudgeSettings(settings)

    override suspend fun setAiProvider(provider: AiProvider) =
        settingsDataStore.setAiProvider(provider)

    override suspend fun setGeminiSettings(apiKey: String, model: String) {
        settingsDataStore.saveGeminiApiKey(apiKey)
        settingsDataStore.setGeminiModel(model)
    }

    override suspend fun setDeepseekSettings(apiKey: String, model: String) {
        settingsDataStore.saveDeepseekApiKey(apiKey)
        settingsDataStore.setDeepseekModel(model)
    }

    override suspend fun getGeminiApiKey(): String = settingsDataStore.getGeminiApiKey()

    override suspend fun getDeepseekApiKey(): String = settingsDataStore.getDeepseekApiKey()

    override suspend fun testGeminiApiKey(apiKey: String, model: String): Result<String> =
        geminiVisionClient.testApiKey(apiKey, model)

    override suspend fun testDeepseekApiKey(apiKey: String, model: String): Result<String> =
        deepSeekCoachClient.testApiKey(apiKey, model)

    override suspend fun switchProfileSlot(
        targetSlotId: String,
        currentProfile: UserProfileModel,
        currentActivePlanName: String
    ): String = withContext(Dispatchers.IO) {
        val snapshot = settingsDataStore.getSnapshotOnce()
        val normalizedTarget = AppSettingsDataStore.normalizeProfileId(targetSlotId)
        val currentSlotId = snapshot.activeProfileSlotId

        val existingCurrent = snapshot.savedProfiles.firstOrNull { it.slotId == currentSlotId }
        val updatedCurrent = SavedProfileSlot(
            slotId = currentSlotId,
            displayName = existingCurrent?.displayName ?: if (currentSlotId == PARTNER_PROFILE_ID) "Partner" else "You",
            themeMode = snapshot.themeMode,
            sex = currentProfile.sex,
            age = currentProfile.age,
            heightCm = currentProfile.heightCm,
            currentWeightKg = currentProfile.currentWeightKg,
            goalWeightKg = currentProfile.goalWeightKg,
            activityLevel = currentProfile.activityLevel,
            fitnessGoal = currentProfile.fitnessGoal,
            useAutoTargets = currentProfile.useAutoTargets,
            manualCalories = currentProfile.manualCalories,
            manualProteinG = currentProfile.manualProteinG,
            manualCarbsG = currentProfile.manualCarbsG,
            manualFatG = currentProfile.manualFatG,
            manualWaterMl = currentProfile.manualWaterMl,
            weeklyWorkoutTarget = currentProfile.weeklyWorkoutTarget,
            unitSystem = currentProfile.unitSystem.name,
            stepGoal = snapshot.stepGoal,
            activePlanName = currentActivePlanName
        )
        settingsDataStore.upsertSavedProfileSlot(updatedCurrent)

        val refreshed = settingsDataStore.getSnapshotOnce()
        val target = refreshed.savedProfiles.firstOrNull { it.slotId == normalizedTarget }
            ?: return@withContext updatedCurrent.displayName

        userProfileDao.upsertProfile(
            UserProfileEntity(
                id = 1,
                sex = target.sex,
                age = target.age,
                heightCm = target.heightCm,
                currentWeightKg = target.currentWeightKg,
                goalWeightKg = target.goalWeightKg,
                activityLevel = target.activityLevel,
                fitnessGoal = target.fitnessGoal,
                useAutoTargets = target.useAutoTargets,
                manualCalories = target.manualCalories,
                manualProteinG = target.manualProteinG,
                manualCarbsG = target.manualCarbsG,
                manualFatG = target.manualFatG,
                manualWaterMl = target.manualWaterMl,
                weeklyWorkoutTarget = target.weeklyWorkoutTarget,
                unitSystem = target.unitSystem
            )
        )
        settingsDataStore.setThemeMode(target.themeMode)
        settingsDataStore.setStepGoal(target.stepGoal)
        settingsDataStore.setActiveProfileSlotId(normalizedTarget)

        if (target.activePlanName.isNotBlank()) {
            val allPlans = workoutPlanDao.observePlansWithDays().first()
            val match = allPlans.firstOrNull {
                it.plan.name.equals(target.activePlanName, ignoreCase = true)
            }
            if (match != null) {
                workoutPlanDao.setActivePlan(match.plan.id)
            }
        }
        target.displayName
    }

    override suspend fun exportBackup(destinationUriString: String): Result<String> =
        exportBackupUseCase(destinationUriString)

    override suspend fun restoreBackup(sourceUriString: String): Result<String> =
        restoreBackupUseCase(sourceUriString)
}
