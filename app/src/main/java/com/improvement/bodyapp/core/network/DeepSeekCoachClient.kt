package com.improvement.bodyapp.core.network

import com.improvement.bodyapp.core.datastore.AppSettingsDataStore
import com.improvement.bodyapp.core.model.AiProvider
import com.improvement.bodyapp.data.ai.FoodAnalysisParser
import com.improvement.bodyapp.data.ai.WorkoutCoachParser
import com.improvement.bodyapp.data.local.UserProfileEntity
import com.improvement.bodyapp.domain.AnalysisSource
import com.improvement.bodyapp.domain.UnitSystem
import com.improvement.bodyapp.domain.WorkoutCoachInsight
import com.improvement.bodyapp.domain.WorkoutDayWithExercises
import com.improvement.bodyapp.domain.WorkoutPlanWithDays
import com.improvement.bodyapp.domain.WorkoutSessionWithSets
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
import kotlin.math.roundToInt

@Serializable
private data class DeepSeekMessage(
    val role: String,
    val content: String
)

@Serializable
private data class DeepSeekResponseFormat(
    val type: String = "json_object"
)

@Serializable
private data class DeepSeekChatRequest(
    val model: String,
    val messages: List<DeepSeekMessage>,
    @SerialName("response_format") val responseFormat: DeepSeekResponseFormat? = null,
    val temperature: Double = 0.3,
    @SerialName("max_tokens") val maxTokens: Int = 500
)

@Singleton
class DeepSeekCoachClient @Inject constructor(
    private val httpClient: OkHttpClient,
    private val json: Json,
    private val settingsDataStore: AppSettingsDataStore,
    private val geminiClient: GeminiVisionClient
) {
    suspend fun generateInsight(
        sessions: List<WorkoutSessionWithSets>,
        todaysScheduledDay: WorkoutDayWithExercises?,
        activePlan: WorkoutPlanWithDays?,
        profile: UserProfileEntity,
        todaySteps: Int,
        stepCalories: Int,
        unitSystem: UnitSystem
    ): WorkoutCoachInsight = withContext(Dispatchers.IO) {
        val settings = settingsDataStore.getSnapshotOnce()
        val prompt = buildCoachPrompt(
            sessions = sessions,
            todaysScheduledDay = todaysScheduledDay,
            activePlan = activePlan,
            profile = profile,
            todaySteps = todaySteps,
            stepCalories = stepCalories,
            unitSystem = unitSystem
        )

        val deepseekKey = settingsDataStore.getDeepseekApiKey().trim()
        val geminiKey = settingsDataStore.getGeminiApiKey().trim()

        // Route directly to Gemini when provider is GEMINI, or in HYBRID when DeepSeek key is absent
        if (settings.aiProvider == AiProvider.GEMINI ||
            (settings.aiProvider == AiProvider.HYBRID && deepseekKey.isEmpty() && geminiKey.isNotEmpty())
        ) {
            if (geminiKey.isEmpty()) {
                return@withContext localFallback(
                    sessions, todaysScheduledDay, activePlan, todaySteps, stepCalories, unitSystem,
                    "Smart Local Coach active — add an AI API key in Settings for remote coaching."
                )
            }
            val geminiRes = geminiClient.generateTextJson(prompt, geminiKey, settings.geminiModel)
            val parsed = geminiRes.getOrNull()?.let { WorkoutCoachParser.parse(it, AnalysisSource.GEMINI) }
            if (parsed != null) return@withContext parsed
            return@withContext localFallback(
                sessions, todaysScheduledDay, activePlan, todaySteps, stepCalories, unitSystem,
                "Gemini Coach unavailable — showing Smart Local Coach progression."
            )
        }

        if (deepseekKey.isEmpty()) {
            return@withContext localFallback(
                sessions, todaysScheduledDay, activePlan, todaySteps, stepCalories, unitSystem,
                "Smart Local Coach active — add a DeepSeek or Gemini API key in Settings for AI coaching."
            )
        }

        val sanitizedPreferred = sanitizeModel(settings.deepseekModel)
        val modelsToTry = listOf(sanitizedPreferred, DEFAULT_MODEL).distinct()

        var lastHttpCode = 0
        for (model in modelsToTry) {
            val payloadJson = json.encodeToString(
                DeepSeekChatRequest(
                    model = model,
                    messages = listOf(DeepSeekMessage(role = "user", content = prompt)),
                    responseFormat = DeepSeekResponseFormat("json_object"),
                    temperature = 0.3,
                    maxTokens = 500
                )
            )
            val response = executePost(deepseekKey, payloadJson)
            when {
                response.isNetworkError -> return@withContext localFallback(
                    sessions, todaysScheduledDay, activePlan, todaySteps, stepCalories, unitSystem,
                    "Offline mode — showing Smart Local Coach progression."
                )
                response.code in 200..299 -> {
                    val content = FoodAnalysisParser.extractOpenAiChoiceContent(response.body)
                    val parsed = content?.let { WorkoutCoachParser.parse(it, AnalysisSource.DEEPSEEK) }
                    if (parsed != null) return@withContext parsed
                    return@withContext localFallback(
                        sessions, todaysScheduledDay, activePlan, todaySteps, stepCalories, unitSystem,
                        "AI response formatted unusually — using Smart Local Coach."
                    )
                }
                response.code == 404 -> {
                    lastHttpCode = 404
                    continue
                }
                else -> return@withContext localFallback(
                    sessions, todaysScheduledDay, activePlan, todaySteps, stepCalories, unitSystem,
                    "DeepSeek returned HTTP ${response.code} — showing Smart Local Coach."
                )
            }
        }

        localFallback(
            sessions, todaysScheduledDay, activePlan, todaySteps, stepCalories, unitSystem,
            "AI service unavailable (HTTP $lastHttpCode) — showing Smart Local Coach."
        )
    }

    suspend fun testApiKey(
        apiKey: String,
        preferredModel: String = DEFAULT_MODEL
    ): Result<String> = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a DeepSeek API key first."))
        }
        val model = sanitizeModel(preferredModel)
        val payloadJson = json.encodeToString(
            DeepSeekChatRequest(
                model = model,
                messages = listOf(DeepSeekMessage(role = "user", content = "Reply with OK")),
                responseFormat = null,
                temperature = 0.0,
                maxTokens = 8
            )
        )
        val response = executePost(trimmedKey, payloadJson)
        when {
            response.isNetworkError -> Result.failure(
                IOException("Network error: ${response.networkMessage ?: "check internet"}")
            )
            response.code in 200..299 -> Result.success("Connected! DeepSeek $model is ready.")
            response.code == 401 || response.code == 403 -> Result.failure(
                IllegalStateException("Invalid or unauthorized DeepSeek API key (HTTP ${response.code}).")
            )
            response.code == 402 -> Result.failure(
                IllegalStateException("Insufficient DeepSeek balance (HTTP 402). Top up at platform.deepseek.com.")
            )
            response.code == 429 -> Result.failure(
                IllegalStateException("Rate limit reached (HTTP 429). Key is valid but quota is busy.")
            )
            else -> Result.failure(IllegalStateException("DeepSeek returned HTTP ${response.code}."))
        }
    }

    private fun executePost(apiKey: String, payloadJson: String): GeminiVisionClient.HttpResponseResult {
        val request = Request.Builder()
            .url(DEEPSEEK_ENDPOINT)
            .addHeader("Authorization", "Bearer $apiKey")
            .post(payloadJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()
        return try {
            httpClient.newCall(request).execute().use { res ->
                GeminiVisionClient.HttpResponseResult(
                    code = res.code,
                    body = res.body?.string().orEmpty()
                )
            }
        } catch (e: IOException) {
            GeminiVisionClient.HttpResponseResult(
                code = 0,
                body = "",
                isNetworkError = true,
                networkMessage = e.message
            )
        }
    }

    private fun sanitizeModel(raw: String): String {
        val trimmed = raw.trim()
        return if (
            trimmed.isEmpty() ||
            trimmed.equals("deepseek-flash", ignoreCase = true) ||
            trimmed.contains("vision-exp", ignoreCase = true)
        ) {
            DEFAULT_MODEL
        } else {
            trimmed
        }
    }

    private fun localFallback(
        sessions: List<WorkoutSessionWithSets>,
        todaysScheduledDay: WorkoutDayWithExercises?,
        activePlan: WorkoutPlanWithDays?,
        todaySteps: Int,
        stepCalories: Int,
        unitSystem: UnitSystem,
        errorNote: String
    ): WorkoutCoachInsight = WorkoutCoachParser.buildLocalCoachInsight(
        sessions = sessions,
        todaysScheduledDay = todaysScheduledDay,
        activePlan = activePlan,
        todaySteps = todaySteps,
        stepCalories = stepCalories,
        unitSystem = unitSystem,
        errorNote = errorNote
    )

    private fun buildCoachPrompt(
        sessions: List<WorkoutSessionWithSets>,
        todaysScheduledDay: WorkoutDayWithExercises?,
        activePlan: WorkoutPlanWithDays?,
        profile: UserProfileEntity,
        todaySteps: Int,
        stepCalories: Int,
        unitSystem: UnitSystem
    ): String {
        val unit = if (unitSystem == UnitSystem.METRIC) "kg" else "lbs"
        val recentLines = sessions
            .sortedByDescending { it.session.completedAtMillis }
            .take(8)
            .joinToString("\n") { rel ->
                val exSummary = rel.sets
                    .filter { it.isCompleted }
                    .groupBy { it.exerciseName }
                    .entries
                    .joinToString("; ") { (name, sets) ->
                        val top = sets.maxByOrNull { it.weightKg * it.reps } ?: sets.first()
                        val w = if (unitSystem == UnitSystem.METRIC) top.weightKg else top.weightKg * 2.20462
                        "$name: ${sets.size} sets, top ${((w * 10.0).roundToInt() / 10.0)}$unit x ${top.reps}"
                    }
                val durationMin = ((rel.session.completedAtMillis - rel.session.startedAtMillis) / 60_000L).coerceAtLeast(1L)
                "- ${rel.session.title} (${durationMin}m, ${rel.session.totalVolumeKg.roundToInt()}kg vol): ${exSummary.ifBlank { "no sets" }}"
            }.ifBlank { "None logged yet." }

        val todayPlanLines = todaysScheduledDay?.exercises?.joinToString("\n") { ex ->
            "- ${ex.name} (${ex.targetSets}x${ex.targetReps}, rest ${ex.restSeconds}s)"
        }.orEmpty().ifBlank { "Rest day / no scheduled workout today." }

        return """
            You are a concise, encouraging strength and fitness coach inside an Android workout app.
            Analyze the athlete's recent workout history and today's plan, then give progressive-overload recommendations (e.g., "+2.5 kg", "+1-2 reps", or hold weight / improve tempo).

            ATHLETE CONTEXT:
            - Goal: ${profile.fitnessGoal}, Sex: ${profile.sex}, Unit: $unit
            - Active Split: ${activePlan?.plan?.name ?: "None"}
            - Today's Steps: $todaySteps (~$stepCalories kcal walking burn)

            RECENT WORKOUTS:
            $recentLines

            TODAY'S SCHEDULED ROUTINE (${todaysScheduledDay?.day?.title ?: "Rest Day"}):
            $todayPlanLines

            Return ONLY valid JSON with this exact shape:
            {
              "headline": "short 5-8 word punchy progress headline",
              "summary": "2 concise sentences summarizing workout progress and walking activity",
              "progress_highlights": ["short pill 1", "short pill 2"],
              "suggestions": [
                {
                  "exercise_name": "exact exercise name",
                  "action_badge": "+2.5 kg",
                  "detail": "1 short actionable sentence explaining rep/weight adjustment"
                }
              ]
            }
        """.trimIndent()
    }

    companion object {
        private const val DEEPSEEK_ENDPOINT = "https://api.deepseek.com/chat/completions"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        const val DEFAULT_MODEL = "deepseek-chat"
        val SUPPORTED_MODELS = listOf("deepseek-chat", "deepseek-reasoner")
    }
}
