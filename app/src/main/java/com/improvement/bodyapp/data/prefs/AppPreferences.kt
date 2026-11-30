package com.improvement.bodyapp.data.prefs

import android.content.Context
import com.improvement.bodyapp.BuildConfig
import com.improvement.bodyapp.data.ai.FoodPhotoAnalyzer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _geminiApiKey = MutableStateFlow(readInitialApiKey())
    val geminiApiKey: StateFlow<String> = _geminiApiKey.asStateFlow()

    private val _geminiModel = MutableStateFlow(
        prefs.getString(KEY_GEMINI_MODEL, FoodPhotoAnalyzer.DEFAULT_MODEL)
            ?.takeIf { it.isNotBlank() }
            ?: FoodPhotoAnalyzer.DEFAULT_MODEL
    )
    val geminiModel: StateFlow<String> = _geminiModel.asStateFlow()

    fun saveGeminiSettings(apiKey: String, model: String) {
        val cleanKey = apiKey.trim()
        val cleanModel = model.trim().ifEmpty { FoodPhotoAnalyzer.DEFAULT_MODEL }
        prefs.edit()
            .putString(KEY_GEMINI_API_KEY, cleanKey)
            .putString(KEY_GEMINI_MODEL, cleanModel)
            .apply()
        _geminiApiKey.value = cleanKey
        _geminiModel.value = cleanModel
    }

    private fun readInitialApiKey(): String {
        return if (prefs.contains(KEY_GEMINI_API_KEY)) {
            prefs.getString(KEY_GEMINI_API_KEY, "")?.trim().orEmpty()
        } else {
            BuildConfig.GEMINI_API_KEY.trim()
        }
    }

    companion object {
        private const val PREFS_NAME = "bodyapp_prefs"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_GEMINI_MODEL = "gemini_model"
    }
}
