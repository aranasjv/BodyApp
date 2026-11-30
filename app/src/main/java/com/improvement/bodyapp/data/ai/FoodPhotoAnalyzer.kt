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
import java.net.URLEncoder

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
        val requestJson = buildVisionRequestJson(base64Image)

        val modelsToTry = buildModelTryList(preferredModel)
        var lastHttpCode = 0
        var lastErrorBody = ""

        for (model in modelsToTry) {
            val response = executePost(model, trimmedKey, requestJson)
            when {
                response.isNetworkError -> {
                    return manualFallbackResult(
                        "No internet connection or request timed out. You can still enter macros manually."
                    )
                }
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
                    lastErrorBody = response.body
                    continue
                }
                response.code == 401 || response.code == 403 -> {
                    return manualFallbackResult(
                        "Gemini API key was rejected (HTTP ${response.code}). Check your key in Body → Settings or enter macros manually."
                    )
                }
                response.code == 429 -> {
                    return manualFallbackResult(
                        "Gemini API rate limit reached (HTTP 429). Wait a moment or enter macros manually."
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
            "Gemini photo analysis unavailable ($detail). You can edit and save macros manually."
        )
    }

    suspend fun testApiKey(
        apiKey: String,
        preferredModel: String = DEFAULT_MODEL
    ): Result<String> {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a Gemini API key first."))
        }
        val payload = """
            {
              "contents": [{
                "parts": [{"text": "Reply with OK"}]
              }]
            }
        """.trimIndent()

        val modelsToTry = buildModelTryList(preferredModel)
        var lastCode = 0
        for (model in modelsToTry) {
            val response = executePost(model, trimmedKey, payload)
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
                response.code == 429 -> {
                    return Result.failure(IllegalStateException("Rate limit reached (HTTP 429). Key is valid but quota is busy."))
                }
                else -> {
                    return Result.failure(IllegalStateException("Gemini returned HTTP ${response.code}."))
                }
            }
        }
        return Result.failure(IllegalStateException("Model not found (HTTP $lastCode). Try another model."))
    }

    private fun buildModelTryList(preferredModel: String): List<String> {
        val preferred = preferredModel.trim().ifEmpty { DEFAULT_MODEL }
        return (listOf(preferred) + FALLBACK_MODELS).distinct()
    }

    private fun buildVisionRequestJson(base64Image: String): String {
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
              "contents": [{
                "parts": [
                  {"text": "$prompt"},
                  {
                    "inline_data": {
                      "mime_type": "image/jpeg",
                      "data": "$base64Image"
                    }
                  }
                ]
              }],
              "generationConfig": {
                "responseMimeType": "application/json",
                "temperature": 0.2
              }
            }
        """.trimIndent()
    }

    private suspend fun executePost(
        model: String,
        apiKey: String,
        body: String
    ): HttpResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$encodedKey")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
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
            confidenceNote = "Demo estimate — add your free Gemini API key in Body → Settings for real AI photo analysis.",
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
        const val DEFAULT_MODEL = "gemini-2.5-flash"
        val FALLBACK_MODELS = listOf("gemini-2.5-flash", "gemini-3.8-flash", "gemini-3.5-flash-lite")
        val SUPPORTED_MODELS = listOf("gemini-2.5-flash", "gemini-3.8-flash", "gemini-3.5-flash-lite")
    }
}
