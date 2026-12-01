package com.improvement.bodyapp.core.network

import android.util.Base64
import com.improvement.bodyapp.core.datastore.AppSettingsDataStore
import com.improvement.bodyapp.core.model.AiProvider
import com.improvement.bodyapp.data.ai.FoodAnalysisParser
import com.improvement.bodyapp.data.media.MealPhotoStorage
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.FoodAnalysisResult
import com.improvement.bodyapp.domain.FoodItemEstimate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class GeminiInlineData(
    @SerialName("mime_type") val mimeType: String,
    val data: String
)

@Serializable
private data class GeminiPart(
    val text: String? = null,
    @SerialName("inline_data") val inlineData: GeminiInlineData? = null
)

@Serializable
private data class GeminiContent(
    val role: String = "user",
    val parts: List<GeminiPart>
)

@Serializable
private data class GeminiGenerationConfig(
    val temperature: Double = 0.2,
    @SerialName("response_mime_type") val responseMimeType: String = "application/json",
    @SerialName("max_output_tokens") val maxOutputTokens: Int? = null
)

@Serializable
private data class GeminiGenerateRequest(
    val contents: List<GeminiContent>,
    @SerialName("generation_config") val generationConfig: GeminiGenerationConfig
)

@Serializable
private data class DeepSeekVisionImageUrl(
    val url: String
)

@Serializable
private data class DeepSeekVisionPart(
    val type: String,
    val text: String? = null,
    @SerialName("image_url") val imageUrl: DeepSeekVisionImageUrl? = null
)

@Serializable
private data class DeepSeekVisionMessage(
    val role: String,
    val content: List<DeepSeekVisionPart>
)

@Serializable
private data class DeepSeekVisionResponseFormat(
    val type: String = "json_object"
)

@Serializable
private data class DeepSeekVisionRequest(
    val model: String,
    val messages: List<DeepSeekVisionMessage>,
    @SerialName("response_format") val responseFormat: DeepSeekVisionResponseFormat = DeepSeekVisionResponseFormat(),
    val temperature: Double = 0.2
)

@Singleton
class GeminiVisionClient @Inject constructor(
    private val httpClient: OkHttpClient,
    private val json: Json,
    private val photoStorage: MealPhotoStorage,
    private val settingsDataStore: AppSettingsDataStore
) {
    suspend fun analyzeFoodPhoto(
        photoPath: String,
        overrideApiKey: String? = null,
        overrideModel: String? = null
    ): FoodAnalysisResult = withContext(Dispatchers.IO) {
        if (overrideApiKey != null) {
            val key = overrideApiKey.trim()
            if (key.isEmpty()) return@withContext demoAnalysisResult()
            return@withContext analyzeWithGeminiVision(
                apiKey = key,
                photoPath = photoPath,
                overrideModel = overrideModel
            )
        }

        val settings = settingsDataStore.getSnapshotOnce()
        val geminiKey = settingsDataStore.getGeminiApiKey().trim()
        val deepseekKey = settingsDataStore.getDeepseekApiKey().trim()

        when (settings.aiProvider) {
            AiProvider.DEEPSEEK -> {
                if (deepseekKey.isNotEmpty()) {
                    analyzeWithDeepSeekVision(
                        apiKey = deepseekKey,
                        photoPath = photoPath,
                        preferredModel = overrideModel ?: settings.deepseekModel
                    )
                } else {
                    demoAnalysisResult()
                }
            }
            AiProvider.GEMINI -> {
                if (geminiKey.isNotEmpty()) {
                    analyzeWithGeminiVision(
                        apiKey = geminiKey,
                        photoPath = photoPath,
                        overrideModel = overrideModel ?: settings.geminiModel
                    )
                } else {
                    demoAnalysisResult()
                }
            }
            AiProvider.HYBRID -> {
                when {
                    geminiKey.isNotEmpty() -> analyzeWithGeminiVision(
                        apiKey = geminiKey,
                        photoPath = photoPath,
                        overrideModel = overrideModel ?: settings.geminiModel
                    )
                    deepseekKey.isNotEmpty() -> analyzeWithDeepSeekVision(
                        apiKey = deepseekKey,
                        photoPath = photoPath,
                        preferredModel = overrideModel ?: settings.deepseekModel
                    )
                    else -> demoAnalysisResult()
                }
            }
        }
    }

    private suspend fun analyzeWithGeminiVision(
        apiKey: String,
        photoPath: String,
        overrideModel: String?
    ): FoodAnalysisResult {
        val jpegBytes = photoStorage.readAsJpegBytes(photoPath)
            ?: return manualFallbackResult(
                "Could not read photo from storage. Please enter nutrition manually."
            )

        val base64Image = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val preferredModel = (overrideModel ?: settingsDataStore.getSnapshotOnce().geminiModel)
            .trim()
            .ifEmpty { AppSettingsDataStore.DEFAULT_GEMINI_MODEL }
        val modelsToTry = (listOf(preferredModel) + FALLBACK_MODELS).distinct()

        val requestPayload = GeminiGenerateRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(text = FOOD_VISION_PROMPT),
                        GeminiPart(
                            inlineData = GeminiInlineData(
                                mimeType = "image/jpeg",
                                data = base64Image
                            )
                        )
                    )
                )
            ),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.2,
                responseMimeType = "application/json"
            )
        )
        val payloadJson = json.encodeToString(requestPayload)

        var lastHttpCode = 0
        for (model in modelsToTry) {
            val response = executeGenerateContent(apiKey, model, payloadJson)
            when {
                response.isNetworkError -> return manualFallbackResult(
                    "No internet connection or request timed out. You can still enter macros manually."
                )
                response.code in 200..299 -> {
                    val candidateText = FoodAnalysisParser.extractFirstCandidateText(response.body)
                    if (candidateText.isNullOrBlank()) {
                        return manualFallbackResult(
                            "Gemini returned an empty response. Please enter nutrition values manually."
                        )
                    }
                    return FoodAnalysisParser.parse(candidateText, AnalysisSource.GEMINI)
                }
                response.code == 404 -> {
                    lastHttpCode = 404
                    continue
                }
                response.code == 401 || response.code == 403 -> return manualFallbackResult(
                    "Gemini API key was rejected (HTTP ${response.code}). Check Settings or enter macros manually."
                )
                response.code == 429 -> return manualFallbackResult(
                    "Gemini rate limit reached (HTTP 429). Wait a moment or enter macros manually."
                )
                else -> {
                    lastHttpCode = response.code
                    break
                }
            }
        }

        val detail = if (lastHttpCode != 0) "HTTP $lastHttpCode" else "unknown error"
        return manualFallbackResult(
            "Gemini photo analysis unavailable ($detail). You can edit and save macros manually."
        )
    }

    private suspend fun analyzeWithDeepSeekVision(
        apiKey: String,
        photoPath: String,
        preferredModel: String
    ): FoodAnalysisResult {
        val jpegBytes = photoStorage.readAsJpegBytes(photoPath)
            ?: return manualFallbackResult(
                "Could not read photo from storage. Please enter nutrition manually."
            )

        val base64Image = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val trimmed = preferredModel.trim()
        val firstVisionModel = if (trimmed.contains("flash", ignoreCase = true) || trimmed.contains("vision", ignoreCase = true)) {
            trimmed
        } else {
            DEEPSEEK_VISION_DEFAULT_MODEL
        }
        val modelsToTry = (listOf(firstVisionModel) + DEEPSEEK_VISION_FALLBACK_MODELS).distinct()

        var lastHttpCode = 0
        for (model in modelsToTry) {
            val payloadJson = json.encodeToString(
                DeepSeekVisionRequest(
                    model = model,
                    messages = listOf(
                        DeepSeekVisionMessage(
                            role = "user",
                            content = listOf(
                                DeepSeekVisionPart(type = "text", text = FOOD_VISION_PROMPT),
                                DeepSeekVisionPart(
                                    type = "image_url",
                                    imageUrl = DeepSeekVisionImageUrl(
                                        url = "data:image/jpeg;base64,$base64Image"
                                    )
                                )
                            )
                        )
                    ),
                    temperature = 0.2
                )
            )
            val response = executeDeepSeekVisionPost(apiKey, payloadJson)
            when {
                response.isNetworkError -> return manualFallbackResult(
                    "No internet connection or request timed out. You can still enter macros manually."
                )
                response.code in 200..299 -> {
                    val content = FoodAnalysisParser.extractOpenAiChoiceContent(response.body)
                    if (content.isNullOrBlank()) {
                        return manualFallbackResult(
                            "DeepSeek returned an empty response. Please enter nutrition values manually."
                        )
                    }
                    return FoodAnalysisParser.parse(content, AnalysisSource.DEEPSEEK)
                }
                response.code == 404 -> {
                    lastHttpCode = 404
                    continue
                }
                response.code == 401 || response.code == 403 -> return manualFallbackResult(
                    "DeepSeek API key was rejected (HTTP ${response.code}). Check Settings or enter macros manually."
                )
                response.code == 402 -> return manualFallbackResult(
                    "DeepSeek account has insufficient balance (HTTP 402). Check your account or enter macros manually."
                )
                response.code == 429 -> return manualFallbackResult(
                    "DeepSeek rate limit reached (HTTP 429). Wait a moment or enter macros manually."
                )
                else -> {
                    lastHttpCode = response.code
                    break
                }
            }
        }

        val detail = if (lastHttpCode != 0) "HTTP $lastHttpCode" else "unknown error"
        return manualFallbackResult(
            "DeepSeek photo analysis unavailable ($detail). You can edit and save macros manually."
        )
    }

    private fun executeDeepSeekVisionPost(
        apiKey: String,
        payloadJson: String
    ): HttpResponseResult {
        val request = Request.Builder()
            .url(DEEPSEEK_ENDPOINT)
            .addHeader("Authorization", "Bearer $apiKey")
            .post(payloadJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()
        return try {
            httpClient.newCall(request).execute().use { res ->
                HttpResponseResult(
                    code = res.code,
                    body = res.body?.string().orEmpty()
                )
            }
        } catch (e: IOException) {
            HttpResponseResult(code = 0, body = "", isNetworkError = true, networkMessage = e.message)
        }
    }

    suspend fun generateTextJson(
        prompt: String,
        overrideApiKey: String? = null,
        overrideModel: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = (overrideApiKey ?: settingsDataStore.getGeminiApiKey()).trim()
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Gemini API key is not configured."))
        }
        val preferredModel = (overrideModel ?: settingsDataStore.getSnapshotOnce().geminiModel)
            .trim()
            .ifEmpty { AppSettingsDataStore.DEFAULT_GEMINI_MODEL }
        val modelsToTry = (listOf(preferredModel) + FALLBACK_MODELS).distinct()

        val payloadJson = json.encodeToString(
            GeminiGenerateRequest(
                contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
                generationConfig = GeminiGenerationConfig(
                    temperature = 0.3,
                    responseMimeType = "application/json",
                    maxOutputTokens = 700
                )
            )
        )

        var lastCode = 0
        for (model in modelsToTry) {
            val response = executeGenerateContent(apiKey, model, payloadJson)
            when {
                response.isNetworkError -> return@withContext Result.failure(
                    IOException(response.networkMessage ?: "Network error")
                )
                response.code in 200..299 -> {
                    val text = FoodAnalysisParser.extractFirstCandidateText(response.body)
                    if (!text.isNullOrBlank()) return@withContext Result.success(text)
                    return@withContext Result.failure(IllegalStateException("Empty Gemini response"))
                }
                response.code == 404 -> {
                    lastCode = 404
                    continue
                }
                else -> return@withContext Result.failure(
                    IllegalStateException("Gemini returned HTTP ${response.code}")
                )
            }
        }
        Result.failure(IllegalStateException("Gemini model not found (HTTP $lastCode)"))
    }

    suspend fun testApiKey(
        apiKey: String,
        preferredModel: String = AppSettingsDataStore.DEFAULT_GEMINI_MODEL
    ): Result<String> = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a Gemini API key first."))
        }
        val model = preferredModel.trim().ifEmpty { AppSettingsDataStore.DEFAULT_GEMINI_MODEL }
        val payloadJson = json.encodeToString(
            GeminiGenerateRequest(
                contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = "Reply with {\"ok\":true}")))),
                generationConfig = GeminiGenerationConfig(
                    temperature = 0.0,
                    responseMimeType = "application/json",
                    maxOutputTokens = 16
                )
            )
        )
        val response = executeGenerateContent(trimmedKey, model, payloadJson)
        when {
            response.isNetworkError -> Result.failure(
                IOException("Network error: ${response.networkMessage ?: "check internet"}")
            )
            response.code in 200..299 -> Result.success("Connected! Gemini $model is ready.")
            response.code == 401 || response.code == 403 -> Result.failure(
                IllegalStateException("Invalid or unauthorized Gemini API key (HTTP ${response.code}).")
            )
            response.code == 429 -> Result.failure(
                IllegalStateException("Gemini quota busy (HTTP 429). Key is valid.")
            )
            else -> Result.failure(
                IllegalStateException("Gemini returned HTTP ${response.code}.")
            )
        }
    }

    private fun executeGenerateContent(
        apiKey: String,
        model: String,
        payloadJson: String
    ): HttpResponseResult {
        val safeModel = model.replace(Regex("[^a-zA-Z0-9._-]"), "")
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(payloadJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()
        return try {
            httpClient.newCall(request).execute().use { res ->
                HttpResponseResult(
                    code = res.code,
                    body = res.body?.string().orEmpty()
                )
            }
        } catch (e: IOException) {
            HttpResponseResult(code = 0, body = "", isNetworkError = true, networkMessage = e.message)
        }
    }

    private fun demoAnalysisResult(): FoodAnalysisResult = FoodAnalysisResult(
        title = "Grilled Chicken & Rice Bowl (Demo)",
        calories = 540,
        proteinG = 42.0,
        carbsG = 52.0,
        fatG = 16.0,
        items = listOf(
            FoodItemEstimate("Grilled Chicken Breast", "150 g", 248, 36.0, 0.0, 5.4),
            FoodItemEstimate("Steamed Jasmine Rice", "1 cup", 205, 4.2, 44.5, 0.4),
            FoodItemEstimate("Avocado & Greens", "1/2 cup", 87, 1.8, 7.5, 10.2)
        ),
        confidenceNote = "Demo estimate — add a DeepSeek (deepseek-flash) or Gemini API key in Settings for real AI photo analysis.",
        source = AnalysisSource.DEMO,
        errorMessage = null
    )

    private fun manualFallbackResult(message: String): FoodAnalysisResult = FoodAnalysisResult(
        title = "",
        calories = 0,
        proteinG = 0.0,
        carbsG = 0.0,
        fatG = 0.0,
        items = emptyList(),
        confidenceNote = message,
        source = AnalysisSource.MANUAL,
        errorMessage = message
    )

    internal data class HttpResponseResult(
        val code: Int,
        val body: String,
        val isNetworkError: Boolean = false,
        val networkMessage: String? = null
    )

    companion object {
        private const val DEEPSEEK_ENDPOINT = "https://api.deepseek.com/chat/completions"
        private const val DEEPSEEK_VISION_DEFAULT_MODEL = "deepseek-flash"
        private val DEEPSEEK_VISION_FALLBACK_MODELS = listOf("deepseek-flash", "deepseek-v4-flash-vision-exp")
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        val SUPPORTED_MODELS = listOf("gemini-2.5-flash", "gemini-2.0-flash")
        private val FALLBACK_MODELS = listOf("gemini-2.5-flash", "gemini-2.0-flash")

        private val FOOD_VISION_PROMPT = """
            Analyze the food in this photo and estimate calories and macronutrients for the visible portions.
            Return ONLY valid JSON with this exact shape:
            {
              "title": "short meal name",
              "calories": 550,
              "protein_g": 40.0,
              "carbs_g": 50.0,
              "fat_g": 18.0,
              "items": [
                {
                  "name": "item name",
                  "portion": "estimated portion",
                  "calories": 300,
                  "protein_g": 30.0,
                  "carbs_g": 10.0,
                  "fat_g": 12.0
                }
              ],
              "confidence_note": "brief note about portion assumptions"
            }
        """.trimIndent()
    }
}
