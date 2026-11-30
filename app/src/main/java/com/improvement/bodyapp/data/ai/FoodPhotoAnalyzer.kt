package com.improvement.bodyapp.data.ai

import android.util.Base64
import com.improvement.bodyapp.data.media.MealPhotoStorage
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.FoodAnalysisResult
import com.improvement.bodyapp.domain.FoodItemEstimate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class FoodPhotoAnalyzer(private val photoStorage: MealPhotoStorage) {

    suspend fun analyzeFoodPhoto(
        photoPath: String,
        apiKey: String,
        preferredModel: String = DEFAULT_MODEL
    ): FoodAnalysisResult {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return demoAnalysisResult()
        }

        val jpegBytes = photoStorage.readAsJpegBytes(photoPath)
            ?: return FoodAnalysisResult(
                title = "",
                calories = 0,
                proteinG = 0.0,
                carbsG = 0.0,
                fatG = 0.0,
                items = emptyList(),
                confidenceNote = "",
                source = AnalysisSource.MANUAL,
                errorMessage = "Could not read photo from storage. Please enter nutrition manually."
            )

        val base64Image = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val modelsToTry = buildModelTryList(preferredModel)
        var lastHttpCode = 0
        var lastErrorBody = ""

        for (model in modelsToTry) {
            val requestJson = buildVisionRequestJson(model, base64Image)
            val response = executePost(trimmedKey, requestJson)
            when {
                response.isNetworkError -> {
                    return manualFallbackResult(
                        "No internet connection or request timed out. You can still enter macros manually."
                    )
                }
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
                    lastErrorBody = response.body
                    continue
                }
                response.code == 401 || response.code == 403 -> {
                    return manualFallbackResult(
                        "DeepSeek API key was rejected (HTTP ${response.code}). Check your key in Body → Settings or enter macros manually."
                    )
                }
                response.code == 402 -> {
                    return manualFallbackResult(
                        "DeepSeek account has insufficient balance (HTTP 402). Top up credits at platform.deepseek.com or enter macros manually."
                    )
                }
                response.code == 429 -> {
                    return manualFallbackResult(
                        "DeepSeek API rate limit reached (HTTP 429). Wait a moment or enter macros manually."
                    )
                }
                else -> {
                    lastHttpCode = response.code
                    lastErrorBody = response.body
                    break
                }
            }
        }

        val detail = if (lastHttpCode != 0) "HTTP $lastHttpCode" else lastErrorBody.take(120)
        return manualFallbackResult(
            "DeepSeek photo analysis unavailable ($detail). You can edit and save macros manually."
        )
    }

    suspend fun testApiKey(
        apiKey: String,
        preferredModel: String = DEFAULT_MODEL
    ): Result<String> {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a DeepSeek API key first."))
        }

        val modelsToTry = buildModelTryList(preferredModel)
        var lastCode = 0
        for (model in modelsToTry) {
            val payload = """
                {
                  "model": "$model",
                  "messages": [
                    {
                      "role": "user",
                      "content": "Reply with OK"
                    }
                  ],
                  "max_tokens": 8
                }
            """.trimIndent()
            val response = executePost(trimmedKey, payload)
            when {
                response.isNetworkError -> {
                    return Result.failure(IOException("Network error: ${response.networkMessage ?: "check internet"}"))
                }
                response.code in 200..299 -> {
                    return Result.success("Connected! $model is ready.")
                }
                response.code == 404 -> {
                    lastCode = 404
                    continue
                }
                response.code == 401 || response.code == 403 -> {
                    return Result.failure(IllegalStateException("Invalid or unauthorized API key (HTTP ${response.code})."))
                }
                response.code == 402 -> {
                    return Result.failure(IllegalStateException("Insufficient DeepSeek balance (HTTP 402). Top up at platform.deepseek.com."))
                }
                response.code == 429 -> {
                    return Result.failure(IllegalStateException("Rate limit reached (HTTP 429). Key is valid but quota is busy."))
                }
                else -> {
                    return Result.failure(IllegalStateException("DeepSeek returned HTTP ${response.code}."))
                }
            }
        }
        return Result.failure(IllegalStateException("Model not found (HTTP $lastCode). Try another model."))
    }

    private fun buildModelTryList(preferredModel: String): List<String> {
        val preferred = preferredModel.trim().ifEmpty { DEFAULT_MODEL }
        return (listOf(preferred) + FALLBACK_MODELS).distinct()
    }

    private fun buildVisionRequestJson(model: String, base64Image: String): String {
        val prompt = """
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
            .replace("\n", "\\n")
            .replace("\"", "\\\"")

        return """
            {
              "model": "$model",
              "messages": [
                {
                  "role": "user",
                  "content": [
                    {
                      "type": "text",
                      "text": "$prompt"
                    },
                    {
                      "type": "image_url",
                      "image_url": {
                        "url": "data:image/jpeg;base64,$base64Image"
                      }
                    }
                  ]
                }
              ],
              "response_format": {
                "type": "json_object"
              },
              "temperature": 0.2
            }
        """.trimIndent()
    }

    private suspend fun executePost(
        apiKey: String,
        body: String
    ): HttpResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(DEEPSEEK_ENDPOINT)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
            connection.outputStream.use { os ->
                os.write(body.toByteArray(Charsets.UTF_8))
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResult(code = code, body = text)
        } catch (e: IOException) {
            HttpResult(code = 0, body = "", isNetworkError = true, networkMessage = e.message)
        } finally {
            connection?.disconnect()
        }
    }

    private fun demoAnalysisResult(): FoodAnalysisResult {
        return FoodAnalysisResult(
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
            confidenceNote = "Demo estimate — add your DeepSeek API key in Body → Settings (platform.deepseek.com) for real AI photo analysis.",
            source = AnalysisSource.DEMO,
            errorMessage = null
        )
    }

    private fun manualFallbackResult(message: String): FoodAnalysisResult {
        return FoodAnalysisResult(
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
    }

    private data class HttpResult(
        val code: Int,
        val body: String,
        val isNetworkError: Boolean = false,
        val networkMessage: String? = null
    )

    companion object {
        private const val DEEPSEEK_ENDPOINT = "https://api.deepseek.com/chat/completions"
        const val DEFAULT_MODEL = "deepseek-flash"
        val FALLBACK_MODELS = listOf("deepseek-flash", "deepseek-v4-flash-vision-exp")
        val SUPPORTED_MODELS = listOf("deepseek-flash", "deepseek-v4-flash-vision-exp")
    }
}
