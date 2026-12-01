package com.improvement.bodyapp.data.prefs

import android.content.Context
import com.improvement.bodyapp.BuildConfig
import com.improvement.bodyapp.data.ai.FoodPhotoAnalyzer
import com.improvement.bodyapp.domain.BodyMeasurementEntry
import com.improvement.bodyapp.domain.PhysiqueNudgeSettings
import com.improvement.bodyapp.domain.ProgressPhotoEntry
import com.improvement.bodyapp.domain.ProgressPhotoPose
import com.improvement.bodyapp.domain.RecoveryCheckIn
import com.improvement.bodyapp.domain.SavedProfileSlot
import com.improvement.bodyapp.domain.StepCalorieCalculator
import com.improvement.bodyapp.domain.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class AppPreferences(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _deepseekApiKey = MutableStateFlow(readInitialApiKey())
    val deepseekApiKey: StateFlow<String> = _deepseekApiKey.asStateFlow()

    private val _deepseekModel = MutableStateFlow(
        prefs.getString(KEY_DEEPSEEK_MODEL, FoodPhotoAnalyzer.DEFAULT_MODEL)
            ?.takeIf { it.isNotBlank() }
            ?: FoodPhotoAnalyzer.DEFAULT_MODEL
    )
    val deepseekModel: StateFlow<String> = _deepseekModel.asStateFlow()

    private val _themeMode = MutableStateFlow(readInitialThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _dailyStepsByDay = MutableStateFlow(readDailyStepsMap())
    val dailyStepsByDay: StateFlow<Map<Long, Int>> = _dailyStepsByDay.asStateFlow()

    private val _stepGoal = MutableStateFlow(
        prefs.getInt(KEY_STEP_GOAL, StepCalorieCalculator.DEFAULT_STEP_GOAL)
            .coerceAtLeast(1_000)
    )
    val stepGoal: StateFlow<Int> = _stepGoal.asStateFlow()

    private val _measurements = MutableStateFlow(readMeasurements())
    val measurements: StateFlow<List<BodyMeasurementEntry>> = _measurements.asStateFlow()

    private val _progressPhotos = MutableStateFlow(readProgressPhotos())
    val progressPhotos: StateFlow<List<ProgressPhotoEntry>> = _progressPhotos.asStateFlow()

    private val _recoveryByDay = MutableStateFlow(readRecoveryByDay())
    val recoveryByDay: StateFlow<Map<Long, RecoveryCheckIn>> = _recoveryByDay.asStateFlow()

    private val _nudgeSettings = MutableStateFlow(readNudgeSettings())
    val nudgeSettings: StateFlow<PhysiqueNudgeSettings> = _nudgeSettings.asStateFlow()

    private val _activeProfileSlotId = MutableStateFlow(
        prefs.getString(KEY_ACTIVE_PROFILE_SLOT, DEFAULT_PRIMARY_SLOT_ID)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_PRIMARY_SLOT_ID
    )
    val activeProfileSlotId: StateFlow<String> = _activeProfileSlotId.asStateFlow()

    private val _savedProfiles = MutableStateFlow(readSavedProfiles())
    val savedProfiles: StateFlow<List<SavedProfileSlot>> = _savedProfiles.asStateFlow()

    fun saveDeepseekSettings(apiKey: String, model: String) {
        val cleanKey = apiKey.trim()
        val cleanModel = model.trim().ifEmpty { FoodPhotoAnalyzer.DEFAULT_MODEL }
        prefs.edit()
            .putString(KEY_DEEPSEEK_API_KEY, cleanKey)
            .putString(KEY_DEEPSEEK_MODEL, cleanModel)
            .apply()
        _deepseekApiKey.value = cleanKey
        _deepseekModel.value = cleanModel
    }

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit()
            .putString(KEY_THEME_MODE, mode.name)
            .apply()
        _themeMode.value = mode
    }

    fun saveStepGoal(goal: Int) {
        val safeGoal = goal.coerceIn(1_000, 100_000)
        prefs.edit().putInt(KEY_STEP_GOAL, safeGoal).apply()
        _stepGoal.value = safeGoal
    }

    @Synchronized
    fun saveMeasurement(entry: BodyMeasurementEntry) {
        val next = (_measurements.value.filterNot { it.id == entry.id } + entry)
            .sortedWith(compareByDescending<BodyMeasurementEntry> { it.dateEpochDay }.thenByDescending { it.id })
            .take(80)
        prefs.edit().putString(KEY_MEASUREMENTS_JSON, encodeMeasurements(next)).apply()
        _measurements.value = next
    }

    @Synchronized
    fun deleteMeasurement(id: String) {
        val next = _measurements.value.filterNot { it.id == id }
        prefs.edit().putString(KEY_MEASUREMENTS_JSON, encodeMeasurements(next)).apply()
        _measurements.value = next
    }

    @Synchronized
    fun addProgressPhoto(entry: ProgressPhotoEntry) {
        val next = (_progressPhotos.value.filterNot { it.id == entry.id } + entry)
            .sortedBy { it.dateEpochDay }
            .takeLast(60)
        prefs.edit().putString(KEY_PROGRESS_PHOTOS_JSON, encodeProgressPhotos(next)).apply()
        _progressPhotos.value = next
    }

    @Synchronized
    fun deleteProgressPhoto(id: String): ProgressPhotoEntry? {
        val removed = _progressPhotos.value.firstOrNull { it.id == id }
        val next = _progressPhotos.value.filterNot { it.id == id }
        prefs.edit().putString(KEY_PROGRESS_PHOTOS_JSON, encodeProgressPhotos(next)).apply()
        _progressPhotos.value = next
        return removed
    }

    @Synchronized
    fun saveRecoveryCheckIn(checkIn: RecoveryCheckIn) {
        val next = (_recoveryByDay.value + (checkIn.dateEpochDay to checkIn))
            .entries
            .sortedByDescending { it.key }
            .take(MAX_STEP_DAYS_STORED)
            .associate { it.key to it.value }
        prefs.edit().putString(KEY_RECOVERY_JSON, encodeRecoveryByDay(next)).apply()
        _recoveryByDay.value = next
    }

    fun saveNudgeSettings(settings: PhysiqueNudgeSettings) {
        val obj = JSONObject()
            .put("eveningStepNudge", settings.eveningStepNudge)
            .put("dinnerProteinAlert", settings.dinnerProteinAlert)
            .put("hydrationPaceCheck", settings.hydrationPaceCheck)
        prefs.edit().putString(KEY_NUDGE_SETTINGS_JSON, obj.toString()).apply()
        _nudgeSettings.value = settings
    }

    @Synchronized
    fun upsertProfileSlot(slot: SavedProfileSlot) {
        val current = _savedProfiles.value.toMutableList()
        val index = current.indexOfFirst { it.slotId == slot.slotId }
        if (index >= 0) {
            current[index] = slot
        } else {
            current.add(slot)
        }
        val immutable = current.toList()
        prefs.edit().putString(KEY_SAVED_PROFILES_JSON, encodeSavedProfiles(immutable)).apply()
        _savedProfiles.value = immutable
    }

    fun setActiveProfileSlotId(slotId: String) {
        prefs.edit().putString(KEY_ACTIVE_PROFILE_SLOT, slotId).apply()
        _activeProfileSlotId.value = slotId
    }

    fun exportPreferencesJson(): JSONObject {
        return JSONObject()
            .put("themeMode", _themeMode.value.name)
            .put("stepGoal", _stepGoal.value)
            .put("dailyStepsByDay", JSONObject(encodeDailyStepsMap(_dailyStepsByDay.value)))
            .put("measurements", JSONArray(encodeMeasurements(_measurements.value)))
            .put("recoveryByDay", JSONArray(encodeRecoveryByDay(_recoveryByDay.value)))
            .put(
                "nudgeSettings",
                JSONObject()
                    .put("eveningStepNudge", _nudgeSettings.value.eveningStepNudge)
                    .put("dinnerProteinAlert", _nudgeSettings.value.dinnerProteinAlert)
                    .put("hydrationPaceCheck", _nudgeSettings.value.hydrationPaceCheck)
            )
            .put("activeProfileSlotId", _activeProfileSlotId.value)
            .put("savedProfiles", JSONArray(encodeSavedProfiles(_savedProfiles.value)))
    }

    @Synchronized
    fun restorePreferencesJson(obj: JSONObject) {
        obj.optString("themeMode").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { ThemeMode.valueOf(raw) }.getOrNull()?.let { saveThemeMode(it) }
        }
        obj.optInt("stepGoal", 0).takeIf { it >= 1_000 }?.let { saveStepGoal(it) }
        obj.optJSONObject("dailyStepsByDay")?.let { stepsObj ->
            val map = linkedMapOf<Long, Int>()
            val keys = stepsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val day = key.toLongOrNull() ?: continue
                map[day] = stepsObj.optInt(key, 0).coerceAtLeast(0)
            }
            val trimmed = trimStepsMap(map)
            prefs.edit().putString(KEY_DAILY_STEPS_JSON, encodeDailyStepsMap(trimmed)).apply()
            _dailyStepsByDay.value = trimmed
        }
        obj.optJSONArray("measurements")?.let { arr ->
            val list = parseMeasurementsArray(arr)
            prefs.edit().putString(KEY_MEASUREMENTS_JSON, encodeMeasurements(list)).apply()
            _measurements.value = list
        }
        obj.optJSONArray("recoveryByDay")?.let { arr ->
            val map = parseRecoveryArray(arr)
            prefs.edit().putString(KEY_RECOVERY_JSON, encodeRecoveryByDay(map)).apply()
            _recoveryByDay.value = map
        }
        obj.optJSONObject("nudgeSettings")?.let { nudgeObj ->
            saveNudgeSettings(
                PhysiqueNudgeSettings(
                    eveningStepNudge = nudgeObj.optBoolean("eveningStepNudge", true),
                    dinnerProteinAlert = nudgeObj.optBoolean("dinnerProteinAlert", true),
                    hydrationPaceCheck = nudgeObj.optBoolean("hydrationPaceCheck", false)
                )
            )
        }
        obj.optJSONArray("savedProfiles")?.let { arr ->
            val profiles = parseSavedProfilesArray(arr)
            if (profiles.isNotEmpty()) {
                prefs.edit().putString(KEY_SAVED_PROFILES_JSON, encodeSavedProfiles(profiles)).apply()
                _savedProfiles.value = profiles
            }
        }
        obj.optString("activeProfileSlotId").takeIf { it.isNotBlank() }?.let {
            setActiveProfileSlotId(it)
        }
    }

    @Synchronized
    fun recordHardwareStepTotal(epochDay: Long, sensorTotal: Int) {
        val safeTotal = sensorTotal.coerceAtLeast(0)
        val savedDay = prefs.getLong(KEY_STEP_SENSOR_DAY, Long.MIN_VALUE)
        var baseline = prefs.getInt(KEY_STEP_SENSOR_BASELINE, -1)
        val manualDay = prefs.getLong(KEY_MANUAL_STEP_DAY, Long.MIN_VALUE)
        var manualOffset = if (manualDay == epochDay) prefs.getInt(KEY_MANUAL_STEP_OFFSET, 0) else 0

        val currentStored = _dailyStepsByDay.value[epochDay] ?: 0
        if (savedDay != epochDay || baseline < 0 || safeTotal < baseline) {
            // Preserve existing day steps (e.g. manual steps or pre-reboot steps) on new baseline
            if (currentStored > 0 && (savedDay != epochDay || safeTotal < baseline)) {
                manualOffset = currentStored
            }
            baseline = safeTotal
        }

        val combined = ((safeTotal - baseline).coerceAtLeast(0) + manualOffset).coerceAtLeast(0)
        val nextMap = trimStepsMap(_dailyStepsByDay.value + (epochDay to combined))
        prefs.edit()
            .putLong(KEY_STEP_SENSOR_DAY, epochDay)
            .putInt(KEY_STEP_SENSOR_BASELINE, baseline)
            .putLong(KEY_MANUAL_STEP_DAY, epochDay)
            .putInt(KEY_MANUAL_STEP_OFFSET, manualOffset)
            .putString(KEY_DAILY_STEPS_JSON, encodeDailyStepsMap(nextMap))
            .apply()
        _dailyStepsByDay.value = nextMap
    }

    @Synchronized
    fun addManualSteps(epochDay: Long, delta: Int) {
        val current = _dailyStepsByDay.value[epochDay] ?: 0
        val updated = (current + delta).coerceAtLeast(0)
        setStepsForDay(epochDay, updated)
    }

    @Synchronized
    fun setStepsForDay(epochDay: Long, exactSteps: Int) {
        val safeExact = exactSteps.coerceIn(0, 200_000)
        val savedDay = prefs.getLong(KEY_STEP_SENSOR_DAY, Long.MIN_VALUE)
        val baseline = prefs.getInt(KEY_STEP_SENSOR_BASELINE, -1)
        val currentStored = _dailyStepsByDay.value[epochDay] ?: 0
        val prevManualDay = prefs.getLong(KEY_MANUAL_STEP_DAY, Long.MIN_VALUE)
        val prevOffset = if (prevManualDay == epochDay) prefs.getInt(KEY_MANUAL_STEP_OFFSET, 0) else 0

        // Estimate current sensor delta for today so future sensor events stay aligned
        val sensorDeltaToday = if (savedDay == epochDay && baseline >= 0) {
            (currentStored - prevOffset).coerceAtLeast(0)
        } else {
            0
        }
        val newOffset = (safeExact - sensorDeltaToday)
        val nextMap = trimStepsMap(_dailyStepsByDay.value + (epochDay to safeExact))
        prefs.edit()
            .putLong(KEY_MANUAL_STEP_DAY, epochDay)
            .putInt(KEY_MANUAL_STEP_OFFSET, newOffset)
            .putString(KEY_DAILY_STEPS_JSON, encodeDailyStepsMap(nextMap))
            .apply()
        _dailyStepsByDay.value = nextMap
    }

    private fun readInitialApiKey(): String {
        return if (prefs.contains(KEY_DEEPSEEK_API_KEY)) {
            prefs.getString(KEY_DEEPSEEK_API_KEY, "")?.trim().orEmpty()
        } else {
            BuildConfig.DEEPSEEK_API_KEY.trim()
        }
    }

    private fun readInitialThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.LIGHT.name)
        return runCatching { ThemeMode.valueOf(raw ?: ThemeMode.LIGHT.name) }
            .getOrDefault(ThemeMode.LIGHT)
    }

    private fun readDailyStepsMap(): Map<Long, Int> {
        val raw = prefs.getString(KEY_DAILY_STEPS_JSON, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = linkedMapOf<Long, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val day = key.toLongOrNull() ?: continue
                result[day] = obj.optInt(key, 0).coerceAtLeast(0)
            }
            result.toMap()
        }.getOrDefault(emptyMap())
    }

    private fun trimStepsMap(source: Map<Long, Int>): Map<Long, Int> {
        if (source.size <= MAX_STEP_DAYS_STORED) return source
        return source.entries
            .sortedByDescending { it.key }
            .take(MAX_STEP_DAYS_STORED)
            .associate { it.key to it.value }
    }

    private fun encodeDailyStepsMap(map: Map<Long, Int>): String {
        val obj = JSONObject()
        map.forEach { (day, steps) ->
            obj.put(day.toString(), steps)
        }
        return obj.toString()
    }

    private fun readMeasurements(): List<BodyMeasurementEntry> {
        val raw = prefs.getString(KEY_MEASUREMENTS_JSON, null) ?: return emptyList()
        return runCatching { parseMeasurementsArray(JSONArray(raw)) }.getOrDefault(emptyList())
    }

    private fun parseMeasurementsArray(arr: JSONArray): List<BodyMeasurementEntry> {
        val list = mutableListOf<BodyMeasurementEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").ifBlank { continue }
            list.add(
                BodyMeasurementEntry(
                    id = id,
                    dateEpochDay = o.optLong("dateEpochDay", 0L),
                    waistCm = o.optDoubleOrNull("waistCm"),
                    chestCm = o.optDoubleOrNull("chestCm"),
                    armsCm = o.optDoubleOrNull("armsCm"),
                    thighsCm = o.optDoubleOrNull("thighsCm"),
                    hipsCm = o.optDoubleOrNull("hipsCm"),
                    neckCm = o.optDoubleOrNull("neckCm")
                )
            )
        }
        return list.sortedByDescending { it.dateEpochDay }
    }

    private fun encodeMeasurements(list: List<BodyMeasurementEntry>): String {
        val arr = JSONArray()
        list.forEach { item ->
            val obj = JSONObject()
                .put("id", item.id)
                .put("dateEpochDay", item.dateEpochDay)
            item.waistCm?.let { obj.put("waistCm", it) }
            item.chestCm?.let { obj.put("chestCm", it) }
            item.armsCm?.let { obj.put("armsCm", it) }
            item.thighsCm?.let { obj.put("thighsCm", it) }
            item.hipsCm?.let { obj.put("hipsCm", it) }
            item.neckCm?.let { obj.put("neckCm", it) }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun readProgressPhotos(): List<ProgressPhotoEntry> {
        val raw = prefs.getString(KEY_PROGRESS_PHOTOS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<ProgressPhotoEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                val path = o.optString("photoPath").ifBlank { continue }
                val pose = runCatching {
                    ProgressPhotoPose.valueOf(o.optString("pose", ProgressPhotoPose.FRONT.name))
                }.getOrDefault(ProgressPhotoPose.FRONT)
                list.add(
                    ProgressPhotoEntry(
                        id = id,
                        dateEpochDay = o.optLong("dateEpochDay", 0L),
                        pose = pose,
                        photoPath = path,
                        weightKg = o.optDouble("weightKg", 0.0)
                    )
                )
            }
            list.sortedBy { it.dateEpochDay }
        }.getOrDefault(emptyList())
    }

    private fun encodeProgressPhotos(list: List<ProgressPhotoEntry>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("dateEpochDay", item.dateEpochDay)
                    .put("pose", item.pose.name)
                    .put("photoPath", item.photoPath)
                    .put("weightKg", item.weightKg)
            )
        }
        return arr.toString()
    }

    private fun readRecoveryByDay(): Map<Long, RecoveryCheckIn> {
        val raw = prefs.getString(KEY_RECOVERY_JSON, null) ?: return emptyMap()
        return runCatching { parseRecoveryArray(JSONArray(raw)) }.getOrDefault(emptyMap())
    }

    private fun parseRecoveryArray(arr: JSONArray): Map<Long, RecoveryCheckIn> {
        val map = linkedMapOf<Long, RecoveryCheckIn>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val day = o.optLong("dateEpochDay", Long.MIN_VALUE)
            if (day == Long.MIN_VALUE) continue
            map[day] = RecoveryCheckIn(
                dateEpochDay = day,
                sleepHours = o.optDouble("sleepHours", 7.0).coerceIn(2.0, 14.0),
                energyScore = o.optInt("energyScore", 4).coerceIn(1, 5),
                sorenessLevel = o.optInt("sorenessLevel", 1).coerceIn(1, 3)
            )
        }
        return map
    }

    private fun encodeRecoveryByDay(map: Map<Long, RecoveryCheckIn>): String {
        val arr = JSONArray()
        map.values.sortedByDescending { it.dateEpochDay }.forEach { item ->
            arr.put(
                JSONObject()
                    .put("dateEpochDay", item.dateEpochDay)
                    .put("sleepHours", item.sleepHours)
                    .put("energyScore", item.energyScore)
                    .put("sorenessLevel", item.sorenessLevel)
            )
        }
        return arr.toString()
    }

    private fun readNudgeSettings(): PhysiqueNudgeSettings {
        val raw = prefs.getString(KEY_NUDGE_SETTINGS_JSON, null) ?: return PhysiqueNudgeSettings()
        return runCatching {
            val obj = JSONObject(raw)
            PhysiqueNudgeSettings(
                eveningStepNudge = obj.optBoolean("eveningStepNudge", true),
                dinnerProteinAlert = obj.optBoolean("dinnerProteinAlert", true),
                hydrationPaceCheck = obj.optBoolean("hydrationPaceCheck", false)
            )
        }.getOrDefault(PhysiqueNudgeSettings())
    }

    private fun defaultSavedProfiles(): List<SavedProfileSlot> {
        return listOf(
            SavedProfileSlot(
                slotId = DEFAULT_PRIMARY_SLOT_ID,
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
                slotId = DEFAULT_PARTNER_SLOT_ID,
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
                stepGoal = 8000,
                activePlanName = "Women's Treadmill, Kettlebell & Mat"
            )
        )
    }

    private fun readSavedProfiles(): List<SavedProfileSlot> {
        val raw = prefs.getString(KEY_SAVED_PROFILES_JSON, null)
        if (raw.isNullOrBlank()) return defaultSavedProfiles()
        val parsed = runCatching { parseSavedProfilesArray(JSONArray(raw)) }.getOrDefault(emptyList())
        return parsed.ifEmpty { defaultSavedProfiles() }
    }

    private fun parseSavedProfilesArray(arr: JSONArray): List<SavedProfileSlot> {
        val list = mutableListOf<SavedProfileSlot>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val slotId = o.optString("slotId").ifBlank { continue }
            val theme = runCatching {
                ThemeMode.valueOf(o.optString("themeMode", ThemeMode.DARK.name))
            }.getOrDefault(ThemeMode.DARK)
            list.add(
                SavedProfileSlot(
                    slotId = slotId,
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
        return list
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

    private fun JSONObject.optDoubleOrNull(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val value = optDouble(key, Double.NaN)
        return if (value.isFinite() && value > 0.0) value else null
    }

    companion object {
        private const val PREFS_NAME = "bodyapp_prefs"
        private const val KEY_DEEPSEEK_API_KEY = "deepseek_api_key"
        private const val KEY_DEEPSEEK_MODEL = "deepseek_model"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DAILY_STEPS_JSON = "daily_steps_json"
        private const val KEY_STEP_SENSOR_DAY = "step_sensor_day"
        private const val KEY_STEP_SENSOR_BASELINE = "step_sensor_baseline"
        private const val KEY_MANUAL_STEP_DAY = "manual_step_day"
        private const val KEY_MANUAL_STEP_OFFSET = "manual_step_offset"
        private const val KEY_STEP_GOAL = "step_goal"
        private const val KEY_MEASUREMENTS_JSON = "measurements_json"
        private const val KEY_PROGRESS_PHOTOS_JSON = "progress_photos_json"
        private const val KEY_RECOVERY_JSON = "recovery_by_day_json"
        private const val KEY_NUDGE_SETTINGS_JSON = "nudge_settings_json"
        private const val KEY_ACTIVE_PROFILE_SLOT = "active_profile_slot_id"
        private const val KEY_SAVED_PROFILES_JSON = "saved_profiles_json"
        private const val DEFAULT_PRIMARY_SLOT_ID = "primary"
        private const val DEFAULT_PARTNER_SLOT_ID = "partner"
        private const val MAX_STEP_DAYS_STORED = 60
    }
}
