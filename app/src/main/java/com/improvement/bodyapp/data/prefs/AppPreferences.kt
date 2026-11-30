package com.improvement.bodyapp.data.prefs

import android.content.Context
import com.improvement.bodyapp.BuildConfig
import com.improvement.bodyapp.data.ai.FoodPhotoAnalyzer
import com.improvement.bodyapp.domain.StepCalorieCalculator
import com.improvement.bodyapp.domain.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
        private const val MAX_STEP_DAYS_STORED = 60
    }
}
