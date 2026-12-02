package com.improvement.bodyapp.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.improvement.bodyapp.BuildConfig
import com.improvement.bodyapp.core.model.AiProvider
import com.improvement.bodyapp.core.model.AppSettingsSnapshot
import com.improvement.bodyapp.core.model.DEFAULT_PROFILE_ID
import com.improvement.bodyapp.core.model.PARTNER_PROFILE_ID
import com.improvement.bodyapp.domain.PhysiqueNudgeSettings
import com.improvement.bodyapp.domain.SavedProfileSlot
import com.improvement.bodyapp.domain.StepCalorieCalculator
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.domain.UnitSystem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.bodySettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bodyapp_settings"
)

@Singleton
class AppSettingsDataStore @Inject constructor(
    @ApplicationContext context: Context,
    private val encryptedApiKeyStore: EncryptedApiKeyStore
) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.bodySettingsDataStore

    val settingsFlow: Flow<AppSettingsSnapshot> = dataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { prefs -> mapPreferencesToSnapshot(prefs) }

    val activeProfileIdFlow: Flow<String> = settingsFlow.map { it.activeProfileSlotId }

    val themeModeFlow: Flow<ThemeMode> = settingsFlow.map { it.themeMode }

    val stepGoalFlow: Flow<Int> = settingsFlow.map { it.stepGoal }

    suspend fun getSnapshotOnce(): AppSettingsSnapshot = settingsFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setStepGoal(goal: Int) {
        dataStore.edit { it[KEY_STEP_GOAL] = goal.coerceIn(1_000, 100_000) }
    }

    suspend fun setActiveProfileSlotId(slotId: String) {
        val normalized = normalizeProfileId(slotId)
        dataStore.edit { it[KEY_ACTIVE_PROFILE_SLOT] = normalized }
    }

    suspend fun setAiProvider(provider: AiProvider) {
        dataStore.edit { it[KEY_AI_PROVIDER] = provider.name }
    }

    suspend fun setGeminiModel(model: String) {
        dataStore.edit { it[KEY_GEMINI_MODEL] = model.trim().ifEmpty { DEFAULT_GEMINI_MODEL } }
    }

    suspend fun setDeepseekModel(model: String) {
        dataStore.edit { it[KEY_DEEPSEEK_MODEL] = model.trim().ifEmpty { DEFAULT_DEEPSEEK_MODEL } }
    }

    suspend fun setUnitSystem(unitSystem: UnitSystem) {
        dataStore.edit { it[KEY_UNIT_SYSTEM] = unitSystem.name }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_APP_LOCK_ENABLED] = enabled }
    }

    suspend fun setNudgeSettings(settings: PhysiqueNudgeSettings) {
        dataStore.edit {
            it[KEY_NUDGE_EVENING_STEPS] = settings.eveningStepNudge
            it[KEY_NUDGE_DINNER_PROTEIN] = settings.dinnerProteinAlert
            it[KEY_NUDGE_HYDRATION_PACE] = settings.hydrationPaceCheck
        }
    }

    suspend fun upsertSavedProfileSlot(slot: SavedProfileSlot) {
        val normalizedSlot = slot.copy(slotId = normalizeProfileId(slot.slotId))
        dataStore.edit { prefs ->
            val current = decodeSavedProfiles(prefs[KEY_SAVED_PROFILES_JSON]).toMutableList()
            val idx = current.indexOfFirst { it.slotId == normalizedSlot.slotId }
            if (idx >= 0) current[idx] = normalizedSlot else current.add(normalizedSlot)
            prefs[KEY_SAVED_PROFILES_JSON] = encodeSavedProfiles(current)
        }
    }

    suspend fun getGeminiApiKey(): String {
        val stored = encryptedApiKeyStore.getApiKey(EncryptedApiKeyStore.KEY_GEMINI_API)
        if (stored.isNotBlank()) return stored
        return if (encryptedApiKeyStore.hasStoredKey(EncryptedApiKeyStore.KEY_GEMINI_API)) {
            ""
        } else {
            BuildConfig.GEMINI_API_KEY.trim()
        }
    }

    suspend fun saveGeminiApiKey(apiKey: String) {
        encryptedApiKeyStore.saveApiKey(EncryptedApiKeyStore.KEY_GEMINI_API, apiKey)
    }

    suspend fun getDeepseekApiKey(): String {
        val stored = encryptedApiKeyStore.getApiKey(EncryptedApiKeyStore.KEY_DEEPSEEK_API)
        if (stored.isNotBlank()) return stored
        return if (encryptedApiKeyStore.hasStoredKey(EncryptedApiKeyStore.KEY_DEEPSEEK_API)) {
            ""
        } else {
            BuildConfig.DEEPSEEK_API_KEY.trim()
        }
    }

    suspend fun saveDeepseekApiKey(apiKey: String) {
        encryptedApiKeyStore.saveApiKey(EncryptedApiKeyStore.KEY_DEEPSEEK_API, apiKey)
    }

    suspend fun readStepSensorState(): Triple<Long, Int, Int> {
        val prefs = dataStore.data.first()
        return Triple(
            prefs[KEY_STEP_SENSOR_DAY] ?: Long.MIN_VALUE,
            prefs[KEY_STEP_SENSOR_BASELINE] ?: -1,
            prefs[KEY_MANUAL_STEP_OFFSET] ?: 0
        )
    }

    suspend fun writeStepSensorState(sensorDay: Long, baseline: Int, manualOffset: Int) {
        dataStore.edit {
            it[KEY_STEP_SENSOR_DAY] = sensorDay
            it[KEY_STEP_SENSOR_BASELINE] = baseline
            it[KEY_MANUAL_STEP_OFFSET] = manualOffset
        }
    }

    /**
     * One-time idempotent migration from legacy SharedPreferences (`bodyapp_prefs`)
     * into DataStore Preferences + EncryptedApiKeyStore.
     */
    suspend fun migrateLegacyPrefsIfNeeded(): Boolean = withContext(Dispatchers.IO) {
        val alreadyMigrated = dataStore.data.first()[KEY_LEGACY_MIGRATED] == true
        if (alreadyMigrated) return@withContext false

        val legacy = appContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
        if (legacy.all.isEmpty()) {
            dataStore.edit { it[KEY_LEGACY_MIGRATED] = true }
            return@withContext false
        }

        // Migrate plaintext DeepSeek key into Android Keystore-encrypted store & scrub plaintext
        val legacyDeepseekKey = legacy.getString("deepseek_api_key", null)?.trim().orEmpty()
        if (legacyDeepseekKey.isNotEmpty() && !encryptedApiKeyStore.hasStoredKey(EncryptedApiKeyStore.KEY_DEEPSEEK_API)) {
            encryptedApiKeyStore.saveApiKey(EncryptedApiKeyStore.KEY_DEEPSEEK_API, legacyDeepseekKey)
            legacy.edit().remove("deepseek_api_key").apply()
        }

        val legacyTheme = legacy.getString("theme_mode", ThemeMode.LIGHT.name) ?: ThemeMode.LIGHT.name
        val legacyStepGoal = legacy.getInt("step_goal", StepCalorieCalculator.DEFAULT_STEP_GOAL)
            .coerceIn(1_000, 100_000)
        val legacySlot = normalizeProfileId(
            legacy.getString("active_profile_slot_id", DEFAULT_PROFILE_ID).orEmpty()
        )
        val legacyModelRaw = legacy.getString("deepseek_model", DEFAULT_DEEPSEEK_MODEL).orEmpty()
        val cleanDeepseekModel = legacyModelRaw.trim().ifBlank { DEFAULT_DEEPSEEK_MODEL }

        val nudgeObj = legacy.getString("nudge_settings_json", null)
            ?.let { runCatching { JSONObject(it) }.getOrNull() }
        val legacyProfilesJson = legacy.getString("saved_profiles_json", null)
        val migratedProfiles = decodeSavedProfiles(legacyProfilesJson).map { slot ->
            slot.copy(
                slotId = normalizeProfileId(slot.slotId),
                activePlanName = if (slot.activePlanName.equals("Women's Treadmill & Kettlebell Mat", ignoreCase = true)) {
                    WOMENS_PLAN_NAME
                } else {
                    slot.activePlanName
                }
            )
        }

        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = legacyTheme
            prefs[KEY_STEP_GOAL] = legacyStepGoal
            prefs[KEY_ACTIVE_PROFILE_SLOT] = legacySlot
            prefs[KEY_AI_PROVIDER] = AiProvider.HYBRID.name
            prefs[KEY_GEMINI_MODEL] = DEFAULT_GEMINI_MODEL
            prefs[KEY_DEEPSEEK_MODEL] = cleanDeepseekModel
            prefs[KEY_NUDGE_EVENING_STEPS] = nudgeObj?.optBoolean("eveningStepNudge", true) ?: true
            prefs[KEY_NUDGE_DINNER_PROTEIN] = nudgeObj?.optBoolean("dinnerProteinAlert", true) ?: true
            prefs[KEY_NUDGE_HYDRATION_PACE] = nudgeObj?.optBoolean("hydrationPaceCheck", false) ?: false
            prefs[KEY_SAVED_PROFILES_JSON] = encodeSavedProfiles(migratedProfiles)
            if (legacy.contains("step_sensor_day")) {
                prefs[KEY_STEP_SENSOR_DAY] = legacy.getLong("step_sensor_day", Long.MIN_VALUE)
                prefs[KEY_STEP_SENSOR_BASELINE] = legacy.getInt("step_sensor_baseline", -1)
                prefs[KEY_MANUAL_STEP_OFFSET] = legacy.getInt("manual_step_offset", 0)
            }
            prefs[KEY_LEGACY_MIGRATED] = true
        }
        true
    }

    private fun mapPreferencesToSnapshot(prefs: Preferences): AppSettingsSnapshot {
        val theme = runCatching {
            ThemeMode.valueOf(prefs[KEY_THEME_MODE] ?: ThemeMode.LIGHT.name)
        }.getOrDefault(ThemeMode.LIGHT)

        val aiProvider = runCatching {
            AiProvider.valueOf(prefs[KEY_AI_PROVIDER] ?: AiProvider.HYBRID.name)
        }.getOrDefault(AiProvider.HYBRID)

        val unitSystem = runCatching {
            UnitSystem.valueOf(prefs[KEY_UNIT_SYSTEM] ?: UnitSystem.METRIC.name)
        }.getOrDefault(UnitSystem.METRIC)

        return AppSettingsSnapshot(
            themeMode = theme,
            stepGoal = (prefs[KEY_STEP_GOAL] ?: StepCalorieCalculator.DEFAULT_STEP_GOAL).coerceIn(1_000, 100_000),
            activeProfileSlotId = normalizeProfileId(prefs[KEY_ACTIVE_PROFILE_SLOT] ?: DEFAULT_PROFILE_ID),
            aiProvider = aiProvider,
            geminiModel = prefs[KEY_GEMINI_MODEL]?.takeIf { it.isNotBlank() } ?: DEFAULT_GEMINI_MODEL,
            deepseekModel = prefs[KEY_DEEPSEEK_MODEL]?.takeIf { it.isNotBlank() } ?: DEFAULT_DEEPSEEK_MODEL,
            nudgeSettings = PhysiqueNudgeSettings(
                eveningStepNudge = prefs[KEY_NUDGE_EVENING_STEPS] ?: true,
                dinnerProteinAlert = prefs[KEY_NUDGE_DINNER_PROTEIN] ?: true,
                hydrationPaceCheck = prefs[KEY_NUDGE_HYDRATION_PACE] ?: false
            ),
            unitSystem = unitSystem,
            savedProfiles = decodeSavedProfiles(prefs[KEY_SAVED_PROFILES_JSON]),
            appLockEnabled = prefs[KEY_APP_LOCK_ENABLED] ?: false
        )
    }

    private fun decodeSavedProfiles(raw: String?): List<SavedProfileSlot> {
        if (raw.isNullOrBlank()) return defaultSavedProfiles()
        val parsed = runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<SavedProfileSlot>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val slotId = o.optString("slotId").ifBlank { continue }
                val theme = runCatching {
                    ThemeMode.valueOf(o.optString("themeMode", ThemeMode.DARK.name))
                }.getOrDefault(ThemeMode.DARK)
                list.add(
                    SavedProfileSlot(
                        slotId = normalizeProfileId(slotId),
                        displayName = o.optString("displayName", "Profile"),
                        themeMode = theme,
                        sex = o.optString("sex", "MALE"),
                        age = o.optInt("age", 26),
                        heightCm = o.optDouble("heightCm", 175.0),
                        currentWeightKg = o.optDouble("currentWeightKg", 75.0),
                        goalWeightKg = o.optDouble("goalWeightKg", 72.0),
                        activityLevel = o.optString("activityLevel", "MODERATE"),
                        fitnessGoal = o.optString("fitnessGoal", "LOSE_FAT"),
                        useAutoTargets = o.optBoolean("useAutoTargets", true),
                        manualCalories = o.optInt("manualCalories", 2200),
                        manualProteinG = o.optInt("manualProteinG", 150),
                        manualCarbsG = o.optInt("manualCarbsG", 220),
                        manualFatG = o.optInt("manualFatG", 70),
                        manualWaterMl = o.optInt("manualWaterMl", 2600),
                        weeklyWorkoutTarget = o.optInt("weeklyWorkoutTarget", 4),
                        unitSystem = o.optString("unitSystem", "METRIC"),
                        stepGoal = o.optInt("stepGoal", StepCalorieCalculator.DEFAULT_STEP_GOAL),
                        activePlanName = o.optString("activePlanName", "")
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
        return parsed.ifEmpty { defaultSavedProfiles() }
    }

    private fun encodeSavedProfiles(list: List<SavedProfileSlot>): String {
        val arr = JSONArray()
        list.forEach { slot ->
            arr.put(
                JSONObject()
                    .put("slotId", slot.slotId)
                    .put("displayName", slot.displayName)
                    .put("themeMode", slot.themeMode.name)
                    .put("sex", slot.sex)
                    .put("age", slot.age)
                    .put("heightCm", slot.heightCm)
                    .put("currentWeightKg", slot.currentWeightKg)
                    .put("goalWeightKg", slot.goalWeightKg)
                    .put("activityLevel", slot.activityLevel)
                    .put("fitnessGoal", slot.fitnessGoal)
                    .put("useAutoTargets", slot.useAutoTargets)
                    .put("manualCalories", slot.manualCalories)
                    .put("manualProteinG", slot.manualProteinG)
                    .put("manualCarbsG", slot.manualCarbsG)
                    .put("manualFatG", slot.manualFatG)
                    .put("manualWaterMl", slot.manualWaterMl)
                    .put("weeklyWorkoutTarget", slot.weeklyWorkoutTarget)
                    .put("unitSystem", slot.unitSystem)
                    .put("stepGoal", slot.stepGoal)
                    .put("activePlanName", slot.activePlanName)
            )
        }
        return arr.toString()
    }

    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
        const val DEFAULT_DEEPSEEK_MODEL = "deepseek-chat"
        const val WOMENS_PLAN_NAME = "Women's Treadmill, Kettlebell & Mat"
        private const val LEGACY_PREFS_NAME = "bodyapp_prefs"

        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_STEP_GOAL = intPreferencesKey("step_goal")
        private val KEY_ACTIVE_PROFILE_SLOT = stringPreferencesKey("active_profile_slot_id")
        private val KEY_AI_PROVIDER = stringPreferencesKey("ai_provider")
        private val KEY_GEMINI_MODEL = stringPreferencesKey("gemini_model")
        private val KEY_DEEPSEEK_MODEL = stringPreferencesKey("deepseek_model")
        private val KEY_UNIT_SYSTEM = stringPreferencesKey("unit_system")
        private val KEY_NUDGE_EVENING_STEPS = booleanPreferencesKey("nudge_evening_steps")
        private val KEY_NUDGE_DINNER_PROTEIN = booleanPreferencesKey("nudge_dinner_protein")
        private val KEY_NUDGE_HYDRATION_PACE = booleanPreferencesKey("nudge_hydration_pace")
        private val KEY_SAVED_PROFILES_JSON = stringPreferencesKey("saved_profiles_json")
        private val KEY_STEP_SENSOR_DAY = longPreferencesKey("step_sensor_day")
        private val KEY_STEP_SENSOR_BASELINE = intPreferencesKey("step_sensor_baseline")
        private val KEY_MANUAL_STEP_OFFSET = intPreferencesKey("manual_step_offset")
        private val KEY_LEGACY_MIGRATED = booleanPreferencesKey("legacy_prefs_migrated_v1")
        private val KEY_APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")

        fun normalizeProfileId(raw: String): String = when (raw.trim().lowercase()) {
            "", "primary", "you" -> DEFAULT_PROFILE_ID
            "partner" -> PARTNER_PROFILE_ID
            else -> raw.trim()
        }

        fun defaultSavedProfiles(): List<SavedProfileSlot> = listOf(
            SavedProfileSlot(
                slotId = DEFAULT_PROFILE_ID,
                displayName = "You",
                themeMode = ThemeMode.DARK,
                sex = "MALE",
                age = 26,
                heightCm = 175.0,
                currentWeightKg = 75.0,
                goalWeightKg = 72.0,
                activityLevel = "MODERATE",
                fitnessGoal = "LOSE_FAT",
                useAutoTargets = true,
                manualCalories = 2200,
                manualProteinG = 150,
                manualCarbsG = 220,
                manualFatG = 70,
                manualWaterMl = 2600,
                weeklyWorkoutTarget = 4,
                unitSystem = "METRIC",
                stepGoal = StepCalorieCalculator.DEFAULT_STEP_GOAL,
                activePlanName = ""
            ),
            SavedProfileSlot(
                slotId = PARTNER_PROFILE_ID,
                displayName = "Partner",
                themeMode = ThemeMode.PINK,
                sex = "FEMALE",
                age = 25,
                heightCm = 162.0,
                currentWeightKg = 56.0,
                goalWeightKg = 53.0,
                activityLevel = "MODERATE",
                fitnessGoal = "LOSE_FAT",
                useAutoTargets = true,
                manualCalories = 1650,
                manualProteinG = 115,
                manualCarbsG = 170,
                manualFatG = 55,
                manualWaterMl = 2200,
                weeklyWorkoutTarget = 4,
                unitSystem = "METRIC",
                stepGoal = 8_000,
                activePlanName = WOMENS_PLAN_NAME
            )
        )
    }
}
